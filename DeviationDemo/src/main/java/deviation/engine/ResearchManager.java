package deviation.engine;

import deviation.model.ResearchNodeData;
import deviation.model.ResearchStatus;
import deviation.model.UnifiedNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 研发管理器 — 降级为 Scheduler（调度器）
 *
 * 职责（仅允许）：
 * - task 生命周期管理（startResearch / stopResearch / cancelActiveTasks）
 * - week tick 推进（onWeekPassed）
 * - active task 调度
 * - pressure recalculation
 * - event dispatch（非 runtime mutation）
 * 
 * 禁止：
 * - activateNodeEffects（由 EffectRuntimeDeltaSubscriber 处理）
 * - activateUnlockedFeatures（由 FeatureRuntimeDeltaSubscriber 处理）
 * - 直接写 BonusRegistry（由 BonusRegistryDeltaSubscriber 处理）
 * 
 * 所有节点状态变化通过 pipeline.execute() 传播。
 */
public class ResearchManager implements RuntimeStateProvider {

    private final ResearchState state;
    private final Map<String, UnifiedNode> nodeRegistry;       // nodeId → UnifiedNode
    private final Map<String, ResearchNodeData> researchData;  // nodeId → ResearchNodeData
    private final ResearchEffectRuntime effectRuntime;         // 效果运行时
    private final FeatureRuntimeState featureRuntime;          // 功能运行时
    private final FeatureGate featureGate;                     // 功能门控层
    private final SystemPressureState pressureState;           // 系统压力状态
    private final ResearchRuntimeModifier modifier;            // 运行时修改器（聚合 effectRuntime + pressure）
    private final UnlockRuleEngine unlockEngine;               // 统一规则判断引擎
    private final EventBus eventBus;                           // 事件分发中心
    private int baseMaxSlots;                                  // 基础槽位数（初始 1）
    private float lastPressure;                                // 上次压力值（用于检测变化）

    // --- Pipeline 注入（唯一 runtime mutation 通道） ---
    private NodeRuntimePipeline pipeline;

    public ResearchManager() {
        this.state = new ResearchState();
        this.nodeRegistry = new HashMap<>();
        this.researchData = new HashMap<>();
        this.effectRuntime = new ResearchEffectRuntime();
        this.featureRuntime = new FeatureRuntimeState();
        this.featureGate = new FeatureGate(featureRuntime);
        this.pressureState = new SystemPressureState();
        this.modifier = new ResearchRuntimeModifier(effectRuntime, pressureState);
        this.unlockEngine = new UnlockRuleEngine(this);  // 传入自身作为 RuntimeStateProvider
        this.eventBus = new EventBus();
        this.baseMaxSlots = 1;
        this.lastPressure = 0.0f;
    }

    /** 注入 Pipeline（由 GameEngine 初始化时调用） */
    public void setRuntimePipeline(NodeRuntimePipeline pipeline) {
        this.pipeline = pipeline;
    }

    // ==================== 节点注册 ====================

    public void registerNode(UnifiedNode node, ResearchNodeData data) {
        nodeRegistry.put(node.getId(), node);
        researchData.put(node.getId(), data);
    }

    public void registerNode(UnifiedNode node) {
        registerNode(node, null);
    }

    // ==================== 状态查询 ====================

    public ResearchStatus getResearchStatus(String nodeId) {
        // 通过 RuntimeState 查询完成状态（唯一世界真值）
        if (pipeline != null) {
            ObservationNodeRuntimeState rs = pipeline.getRuntimeState(nodeId);
            if (rs != null && rs.isCompleted()) return ResearchStatus.COMPLETED;
        }
        if (state.isResearching(nodeId)) return ResearchStatus.RESEARCHING;
        if (!canResearch(nodeId)) return ResearchStatus.LOCKED;
        return ResearchStatus.AVAILABLE;
    }

    /** 获取节点研发进度 [0.0 ~ 1.0]，已完成返回 1.0，未开始返回 0.0 */
    public double getTaskProgress(String nodeId) {
        // 通过 RuntimeState 查询完成状态（唯一世界真值）
        if (pipeline != null) {
            ObservationNodeRuntimeState rs = pipeline.getRuntimeState(nodeId);
            if (rs != null && rs.isCompleted()) return 1.0;
        }
        return state.getProgress(nodeId);
    }

    /** 统一判断：通过 UnlockRuleEngine 判断节点是否可研究 */
    public boolean canResearch(String nodeId) {
        // 通过 RuntimeState 查询完成状态（唯一世界真值）
        if (pipeline != null) {
            ObservationNodeRuntimeState rs = pipeline.getRuntimeState(nodeId);
            if (rs != null && rs.isCompleted()) return false;
        }
        if (state.isResearching(nodeId)) return false;
        if (!nodeRegistry.containsKey(nodeId)) return false;

        ResearchNodeData data = researchData.get(nodeId);
        UnlockRuleSet rules = (data != null) ? data.getUnlockRules() : null;
        return unlockEngine.isUnlocked(rules);
    }

    // ==================== 研发操作 ====================

    /** 取消当前所有正在进行的研发任务（释放槽位） */
    public boolean cancelActiveTasks() {
        boolean cancelled = false;
        for (String nodeId : state.getActiveNodeIds()) {
            state.removeTask(nodeId);
            eventBus.emit(GameEvent.of(GameEventType.RESEARCH_CANCELLED)
                    .source(nodeId)
                    .payload("reason", "replaced")
                    .build());
            System.out.println("[ResearchManager] cancelled research: " + nodeId);
            cancelled = true;
        }
        updateSystemPressure();
        return cancelled;
    }

    /** 切换研发目标：取消旧任务，开始新研究 */
    public boolean switchResearch(String nodeId) {
        if (!canResearch(nodeId)) return false;
        if (!state.getActiveNodeIds().isEmpty()) {
            cancelActiveTasks();
        }
        return startResearch(nodeId);
    }

    public boolean startResearch(String nodeId) {
        if (!canResearch(nodeId)) return false;
        if (getAvailableSlots() <= 0) return false;

        ResearchNodeData data = researchData.get(nodeId);
        if (data == null) return false;

        int researchWeeks = data.getResearchTime();
        ResearchTask task = new ResearchTask(nodeId, researchWeeks);
        task.markInitialized();

        state.addTask(nodeId, task);

        eventBus.emit(GameEvent.of(GameEventType.RESEARCH_STARTED)
                .source(nodeId)
                .payload("researchTime", data.getResearchTime())
                .payload("complexity", data.getComplexity())
                .build());

        updateSystemPressure();
        return true;
    }

    /**
     * 过周推进 — 在 GameEngine.processWeek() 中调用
     * 每个 active task 的 remainingWeeks -= 1，剩余 0 时通过 Pipeline 传播完成
     */
    public void onWeekPassed() {
        Map<String, ResearchTask> tasks = state.getAllTasks();
        if (tasks.isEmpty()) return;

        pressureState.decay(0.02f);
        updateSystemPressure();

        List<String> nodeIds = new java.util.ArrayList<>(tasks.keySet());
        for (String nodeId : nodeIds) {
            ResearchTask task = tasks.get(nodeId);
            if (task == null) continue;

            task.onWeekPassed();

            if (task.isComplete()) {
                // 通过 Pipeline 传播节点完成（禁止直接写 runtime）
                completeResearch(nodeId);
            }
        }
    }

    /** 节点完成 — 仅修改 Scheduler 状态 + 通过 Pipeline 传播 */
    private void completeResearch(String nodeId) {
        // Scheduler 状态：从 activeTasks 移除
        state.removeTask(nodeId);
        unlockEngine.markNodeCompleted(nodeId);

        // 获取节点数据，作为 payload 传递给 Pipeline
        ResearchNodeData data = researchData.get(nodeId);
        List<Map.Entry<String, Double>> modifiers = null;
        List<String> features = null;
        if (data != null) {
            if (data.getModifiers() != null) {
                modifiers = new ArrayList<>(data.getModifiers().entrySet());
            }
            if (data.getUnlockedFeatures() != null && !data.getUnlockedFeatures().isEmpty()) {
                features = new ArrayList<>(data.getUnlockedFeatures());
            }
        }

        // 通过 Pipeline 传播 NODE_COMPLETED（唯一 runtime mutation source）
        // Pipeline 会修改 RuntimeState.complected（唯一世界真值）
        if (pipeline != null) {
            RuntimeUpdateRequest.Builder reqBuilder = RuntimeUpdateRequest
                    .builder(RuntimeUpdateRequest.RequestType.NODE_COMPLETED)
                    .nodeId(nodeId)
                    .source("ResearchManager");
            if (modifiers != null) {
                reqBuilder.payload("modifiers", modifiers);
            }
            if (features != null) {
                reqBuilder.payload("features", features);
            }
            pipeline.execute(reqBuilder.build());
        }

        // Emit RESEARCH_COMPLETED（仅事件分发，非 runtime mutation）
        eventBus.emit(GameEvent.of(GameEventType.RESEARCH_COMPLETED)
                .source(nodeId)
                .payload("speed", modifier.getEffectiveSpeedMultiplier())
                .payload("slots", getMaxSlots())
                .build());

        // 检查是否有新节点被解锁
        checkAndEmitNodeUnlocked();

        System.out.println("[ResearchManager] completed research: " + nodeId
                + " (final speed=" + modifier.getEffectiveSpeedMultiplier()
                + ", slots=" + getMaxSlots() + ")");
    }

    /** 更新系统压力并触发压力事件 */
    private void updateSystemPressure() {
        int activeTasks = state.getActiveCount();
        int maxSlots = state.getMaxResearchSlots();

        float totalComplexity = 0.0f;
        for (String nodeId : state.getAllTasks().keySet()) {
            ResearchNodeData data = researchData.get(nodeId);
            if (data != null) {
                totalComplexity += data.getComplexity();
            }
        }

        int modifierCount = effectRuntime.getActiveModifiers().size();
        pressureState.update(activeTasks, maxSlots, totalComplexity, modifierCount);

        float currentPressure = pressureState.getGlobalPressure();

        if (pressureState.isCritical() && lastPressure < SystemPressureState.getPressureCriticalThreshold()) {
            eventBus.emit(GameEvent.of(GameEventType.PRESSURE_CRITICAL)
                    .source("system")
                    .payload("pressure", currentPressure)
                    .build());
        } else if (currentPressure > lastPressure && currentPressure > SystemPressureState.getPressureWarningThreshold()) {
            eventBus.emit(GameEvent.of(GameEventType.PRESSURE_INCREASED)
                    .source("system")
                    .payload("pressure", currentPressure)
                    .payload("slotPressure", pressureState.getSlotPressure())
                    .payload("instability", pressureState.getInstability())
                    .build());
        } else if (pressureState.isStable() && lastPressure >= SystemPressureState.getPressureWarningThreshold()) {
            eventBus.emit(GameEvent.of(GameEventType.SYSTEM_STABILIZED)
                    .source("system")
                    .payload("pressure", currentPressure)
                    .build());
        }

        lastPressure = currentPressure;
    }

    /** 检查并发送 NODE_UNLOCKED 事件 */
    private void checkAndEmitNodeUnlocked() {
        for (String nodeId : nodeRegistry.keySet()) {
            if (canResearch(nodeId)) {
                eventBus.emit(GameEvent.of(GameEventType.NODE_UNLOCKED)
                        .source(nodeId)
                        .build());
            }
        }
    }

    public void stopResearch(String nodeId) {
        if (state.isResearching(nodeId)) {
            state.removeTask(nodeId);
            System.out.println("[ResearchManager] stopped research: " + nodeId);
        }
    }

    // ==================== 查询接口 ====================

    public float getResearchProgress(String nodeId) { return state.getProgress(nodeId); }
    public boolean isResearching(String nodeId) { return state.isResearching(nodeId); }
    public ResearchState getState() { return state; }
    public int getActiveCount() { return state.getActiveCount(); }

    public int getMaxSlots() { return state.getMaxResearchSlots(); }
    public int getAvailableSlots() { return state.getAvailableSlots(); }

    public ResearchNodeData getResearchData(String nodeId) { return researchData.get(nodeId); }

    public float getFinalResearchSpeed() { return modifier.getEffectiveSpeedMultiplier(); }
    public int getSlotCount() { return getMaxSlots(); }
    public List<ActiveModifier> getActiveEffects() { return effectRuntime.getActiveModifiers(); }

    public ResearchRuntimeModifier getModifier() { return modifier; }
    public ResearchEffectRuntime getEffectRuntime() { return effectRuntime; }
    public UnlockRuleEngine getUnlockEngine() { return unlockEngine; }
    public EventBus getEventBus() { return eventBus; }
    public SystemPressureState getPressureState() { return pressureState; }
    public FeatureRuntimeState getFeatureRuntime() { return featureRuntime; }
    public FeatureGate getFeatureGate() { return featureGate; }
    public Map<String, ResearchTask> getActiveTasks() { return state.getAllTasks(); }

    // ==================== RuntimeStateProvider 实现 ====================

    @Override
    public boolean isNodeCompleted(String nodeId) {
        // 通过 RuntimeState 查询（唯一世界真值）
        if (pipeline != null) {
            ObservationNodeRuntimeState rs = pipeline.getRuntimeState(nodeId);
            return rs != null && rs.isCompleted();
        }
        return false;
    }

    @Override
    public boolean isNodeResearching(String nodeId) { return state.isResearching(nodeId); }

    @Override
    public int getCompletedNodeCount() {
        // 通过 RuntimeState 查询（唯一世界真值）
        if (pipeline != null) {
            int count = 0;
            for (ObservationNodeRuntimeState rs : pipeline.getAllRuntimeStates().values()) {
                if (rs.isCompleted()) count++;
            }
            return count;
        }
        return 0;
    }
    @Override public int getActiveResearchSlots() { return state.getActiveCount(); }
    @Override public int getMaxResearchSlots() { return state.getMaxResearchSlots(); }
    @Override public float getResearchSpeed() { return modifier.getEffectiveSpeedMultiplier(); }

    // ==================== 持久化层 ====================

    /** 导出当前运行时状态为可持久化数据 */
    public ResearchSaveData exportSaveData() {
        ResearchSaveData data = new ResearchSaveData();
        data.setMaxResearchSlots(state.getMaxResearchSlots());

        // 通过 RuntimeState 获取已完成节点（唯一世界真值）
        List<String> completedNodes = new ArrayList<>();
        if (pipeline != null) {
            for (Map.Entry<String, ObservationNodeRuntimeState> entry : pipeline.getAllRuntimeStates().entrySet()) {
                if (entry.getValue().isCompleted()) {
                    completedNodes.add(entry.getKey());
                }
            }
        }
        data.setCompletedNodes(completedNodes);

        List<ResearchTaskSnapshot> snapshots = new ArrayList<>();
        for (ResearchTask task : state.getAllTasks().values()) {
            snapshots.add(ResearchTaskSnapshot.from(task));
        }
        data.setActiveTasks(snapshots);

        System.out.println("[ResearchManager] export save: completed=" + data.getCompletedNodes().size()
                + ", active=" + data.getActiveTasks().size()
                + ", slots=" + data.getMaxResearchSlots());
        return data;
    }

    /**
     * 从持久化数据恢复运行时状态。
     * 通过 Pipeline FULL_REBUILD 清空所有 runtime，然后重新传播每个已完成节点。
     */
    public void importSaveData(ResearchSaveData data) {
        // Step 1: FULL_REBUILD 清空所有 runtime
        if (pipeline != null) {
            pipeline.execute(RuntimeUpdateRequest.builder(RuntimeUpdateRequest.RequestType.FULL_REBUILD)
                    .source("ResearchManager.importSaveData")
                    .build());
        }

        // Step 2: 清空 Scheduler 内部状态
        state.clear();

        // Step 3: 恢复基础槽位
        state.setMaxResearchSlots(data.getMaxResearchSlots());

        // Step 4: 对每个已完成节点，通过 Pipeline 传播 NODE_COMPLETED（重建 effect/feature/bonus）
        for (String nodeId : data.getCompletedNodes()) {
            unlockEngine.markNodeCompleted(nodeId);

            ResearchNodeData nodeData = researchData.get(nodeId);
            List<Map.Entry<String, Double>> modifiers = null;
            List<String> features = null;
            if (nodeData != null) {
                if (nodeData.getModifiers() != null) {
                    modifiers = new ArrayList<>(nodeData.getModifiers().entrySet());
                }
                if (nodeData.getUnlockedFeatures() != null && !nodeData.getUnlockedFeatures().isEmpty()) {
                    features = new ArrayList<>(nodeData.getUnlockedFeatures());
                }
            }

            if (pipeline != null) {
                RuntimeUpdateRequest.Builder reqBuilder = RuntimeUpdateRequest
                        .builder(RuntimeUpdateRequest.RequestType.NODE_COMPLETED)
                        .nodeId(nodeId)
                        .source("ResearchManager.importSaveData");
                if (modifiers != null) {
                    reqBuilder.payload("modifiers", modifiers);
                }
                if (features != null) {
                    reqBuilder.payload("features", features);
                }
                pipeline.execute(reqBuilder.build());
            }
        }

        // Step 5: 恢复正在进行的任务
        for (ResearchTaskSnapshot snapshot : data.getActiveTasks()) {
            ResearchTask task = snapshot.toTask();
            state.addTask(snapshot.getNodeId(), task);
        }

        System.out.println("[ResearchManager] import save: completed=" + data.getCompletedNodes().size()
                + ", active=" + data.getActiveTasks().size()
                + ", slots=" + state.getMaxResearchSlots()
                + ", timeScale=" + data.getTimeScale());
    }
}
