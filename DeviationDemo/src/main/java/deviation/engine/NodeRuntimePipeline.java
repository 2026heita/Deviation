package deviation.engine;

import java.util.*;

/**
 * 统一运行时更新管道（Runtime Update Pipeline）
 * 
 * 职责：
 * 1. 接收 RuntimeUpdateRequest（来自 Scheduler）
 * 2. 修改 RuntimeState（唯一真值源）
 * 3. 产生 NodeRuntimeDelta（描述节点状态变化）
 * 4. 产生 LifecycleEvent（描述系统生命周期变化）
 * 5. 按显式顺序同步分发 Delta/Event 给 Subscriber
 * 6. 记录 Delta History（支持 replay / rollback）
 * 
 * 禁止：
 * - 直接调用下游 Runtime
 * - 回调回写 Scheduler
 * - 任何 UI 操作
 * - 修改 LifecycleEvent / Delta 历史
 * 
 * 单向传播：
 * Scheduler → Pipeline → RuntimeState → Delta/Event → Subscriber（有序同步）
 * 
 * Subscriber 注册顺序即分发顺序（显式化）：
 * 1. RuntimeStateSubscriber
 * 2. FeatureSubscriber
 * 3. EffectSubscriber
 * 4. BonusSubscriber
 * 5. NarrativeSubscriber
 * 6. UIRefreshSubscriber
 */
public class NodeRuntimePipeline {

    // ==================== 管道依赖 ====================

    private final Map<String, ObservationNodeRuntimeState> runtimeStates;

    // ==================== Delta Subscriber（有序同步分发） ====================

    public interface DeltaSubscriber {
        void onDelta(NodeRuntimeDelta delta);
    }

    /** 有序 Subscriber 列表（ArrayList 保证插入顺序） */
    private final List<DeltaSubscriber> deltaSubscribers = new ArrayList<>();

    /** 注册 Subscriber（注册顺序 = 分发顺序） */
    public void registerDeltaSubscriber(DeltaSubscriber subscriber) {
        deltaSubscribers.add(subscriber);
    }

    // ==================== Lifecycle Event Listener（有序同步分发） ====================

    private final List<LifecycleEventListener> lifecycleListeners = new ArrayList<>();

    public void registerLifecycleListener(LifecycleEventListener listener) {
        lifecycleListeners.add(listener);
    }

    // ==================== Mutation Trace Log ====================

    private static final boolean ENABLE_TRACE_LOG = true;

    private void logMutation(String source, String type, String nodeId) {
        if (ENABLE_TRACE_LOG) {
            System.out.println("[MUTATION] source=" + source + " type=" + type + " node=" + nodeId);
        }
    }

    private void logDelta(String runtime, String action) {
        if (ENABLE_TRACE_LOG) {
            System.out.println("[DELTA] runtime=" + runtime + " action=" + action);
        }
    }

    // ==================== Delta History（Replay System 前置条件） ====================

    private final List<NodeRuntimeDelta> deltaHistory = new ArrayList<>();
    private final List<LifecycleEvent> lifecycleHistory = new ArrayList<>();

    /** 获取 Delta 历史（用于 replay / rollback / branch simulation） */
    public List<NodeRuntimeDelta> getDeltaHistory() {
        return Collections.unmodifiableList(deltaHistory);
    }

    /** 获取 Lifecycle 历史 */
    public List<LifecycleEvent> getLifecycleHistory() {
        return Collections.unmodifiableList(lifecycleHistory);
    }

    /** 清空历史（FULL_REBUILD 后调用） */
    public void clearHistory() {
        deltaHistory.clear();
        lifecycleHistory.clear();
    }

    // ==================== FULL_REBUILD 回调 ====================

    @FunctionalInterface
    public interface ClearAllCallback {
        void clearAll();
    }

    private ClearAllCallback clearAllCallback;

    // ==================== 构造器 ====================

    public NodeRuntimePipeline(Map<String, ObservationNodeRuntimeState> runtimeStates) {
        this.runtimeStates = Objects.requireNonNull(runtimeStates, "runtimeStates is null");
    }

    /** 注册节点 RuntimeState（必须在系统启动阶段调用） */
    public void registerRuntimeState(String nodeId, ObservationNodeRuntimeState state) {
        runtimeStates.put(nodeId, state);
    }

    public void setClearAllCallback(ClearAllCallback callback) {
        this.clearAllCallback = callback;
    }

    // ==================== 管道执行（唯一入口） ====================

    /**
     * 执行运行时更新请求。
     * 1. 修改 RuntimeState
     * 2. 产生 Delta 或 LifecycleEvent
     * 3. 记录 Mutation Log
     * 4. 按注册顺序同步分发
     * 5. 追加到 Delta History
     */
    public NodeRuntimeDelta execute(RuntimeUpdateRequest request) {
        logMutation(request.getSource(), request.getType().name(), request.getNodeId());

        NodeRuntimeDelta delta = null;

        switch (request.getType()) {
            case NODE_UNLOCKED:
                delta = handleNodeUnlocked(request);
                break;
            case NODE_RESEARCH_STARTED:
                delta = handleNodeResearchStarted(request);
                break;
            case NODE_PROGRESS:
                delta = handleNodeProgress(request);
                break;
            case NODE_COMPLETED:
                delta = handleNodeCompleted(request);
                break;
            case NODE_STOPPED:
                delta = handleNodeStopped(request);
                break;
            case NODE_ROLLBACK:
                delta = handleNodeRollback(request);
                break;
            case FULL_REBUILD:
                delta = handleFullRebuild(request);
                break;
            default:
                System.err.println("[Pipeline] unknown request type: " + request.getType());
                break;
        }

        if (delta != null) {
            // 追加到 Delta History
            deltaHistory.add(delta);

            // 同步分发（按注册顺序）
            for (DeltaSubscriber sub : deltaSubscribers) {
                sub.onDelta(delta);
            }
        }

        return delta;
    }

    // ==================== 各阶段处理 ====================

    /** 节点解锁 */
    private NodeRuntimeDelta handleNodeUnlocked(RuntimeUpdateRequest request) {
        String nodeId = request.getNodeId();
        ObservationNodeRuntimeState state = runtimeStates.get(nodeId);
        Map<String, Object> oldState = captureState(state);

        if (state != null) {
            state.setUnlocked(true);
        }

        Map<String, Object> newState = captureState(state);
        Set<String> changed = new LinkedHashSet<>();
        changed.add("unlocked");

        return NodeRuntimeDelta.builder(NodeRuntimeDelta.DeltaType.NODE_UNLOCKED)
                .nodeId(nodeId)
                .oldState(oldState)
                .newState(newState)
                .changedFields(changed)
                .source(request.getSource())
                .build();
    }

    /** 节点开始研发 */
    private NodeRuntimeDelta handleNodeResearchStarted(RuntimeUpdateRequest request) {
        String nodeId = request.getNodeId();
        ObservationNodeRuntimeState state = runtimeStates.get(nodeId);
        Map<String, Object> oldState = captureState(state);

        if (state != null) {
            state.setResearching(true);
        }

        Map<String, Object> newState = captureState(state);
        Set<String> changed = new LinkedHashSet<>();
        changed.add("researching");

        return NodeRuntimeDelta.builder(NodeRuntimeDelta.DeltaType.NODE_RESEARCH_STARTED)
                .nodeId(nodeId)
                .oldState(oldState)
                .newState(newState)
                .changedFields(changed)
                .source(request.getSource())
                .build();
    }

    /** 节点研发进度推进（仅改 RuntimeState，不改 UI/animation/tooltip） */
    private NodeRuntimeDelta handleNodeProgress(RuntimeUpdateRequest request) {
        String nodeId = request.getNodeId();
        ObservationNodeRuntimeState state = runtimeStates.get(nodeId);

        int oldProgress = state != null ? state.getCurrentProgress() : 0;

        if (state != null) {
            state.addProgress();
        }

        int newProgress = state != null ? state.getCurrentProgress() : 0;
        Set<String> changed = new LinkedHashSet<>();
        changed.add("progress");

        Map<String, Object> oldState = new LinkedHashMap<>();
        oldState.put("progress", oldProgress);
        Map<String, Object> newState = new LinkedHashMap<>();
        newState.put("progress", newProgress);

        return NodeRuntimeDelta.builder(NodeRuntimeDelta.DeltaType.NODE_PROGRESS)
                .nodeId(nodeId)
                .oldState(oldState)
                .newState(newState)
                .changedFields(changed)
                .source(request.getSource())
                .build();
    }

    /** 节点完成（核心路径） */
    private NodeRuntimeDelta handleNodeCompleted(RuntimeUpdateRequest request) {
        String nodeId = request.getNodeId();
        ObservationNodeRuntimeState state = runtimeStates.get(nodeId);
        Map<String, Object> oldState = captureState(state);

        if (state != null) {
            state.setResearching(false);
            state.setCompleted(true);
        }

        Set<String> changed = new LinkedHashSet<>();
        changed.add("researching");
        changed.add("completed");

        Object modifiers = request.getPayload("modifiers", List.class);
        Object features = request.getPayload("features", List.class);
        if (modifiers != null) changed.add("modifiers");
        if (features != null) changed.add("features");

        Map<String, Object> newState = captureState(state);

        return NodeRuntimeDelta.builder(NodeRuntimeDelta.DeltaType.NODE_COMPLETED)
                .nodeId(nodeId)
                .oldState(oldState)
                .newState(newState)
                .changedFields(changed)
                .source(request.getSource())
                .context("modifiers", modifiers)
                .context("features", features)
                .build();
    }

    /** 节点停止研发 */
    private NodeRuntimeDelta handleNodeStopped(RuntimeUpdateRequest request) {
        String nodeId = request.getNodeId();
        ObservationNodeRuntimeState state = runtimeStates.get(nodeId);
        Map<String, Object> oldState = captureState(state);

        if (state != null) {
            state.setResearching(false);
        }

        Map<String, Object> newState = captureState(state);
        Set<String> changed = new LinkedHashSet<>();
        changed.add("researching");

        return NodeRuntimeDelta.builder(NodeRuntimeDelta.DeltaType.NODE_STOPPED)
                .nodeId(nodeId)
                .oldState(oldState)
                .newState(newState)
                .changedFields(changed)
                .source(request.getSource())
                .build();
    }

    /** 节点回滚 */
    private NodeRuntimeDelta handleNodeRollback(RuntimeUpdateRequest request) {
        String nodeId = request.getNodeId();
        ObservationNodeRuntimeState state = runtimeStates.get(nodeId);
        Map<String, Object> oldState = captureState(state);

        if (state != null) {
            state.reset();
        }

        Map<String, Object> newState = captureState(state);
        Set<String> changed = new LinkedHashSet<>();
        changed.add("reset");

        return NodeRuntimeDelta.builder(NodeRuntimeDelta.DeltaType.NODE_ROLLBACK)
                .nodeId(nodeId)
                .oldState(oldState)
                .newState(newState)
                .changedFields(changed)
                .source(request.getSource())
                .build();
    }

    /** 全量重建 — 严格 5 阶段 + LifecycleEvent 分离 */
    private NodeRuntimeDelta handleFullRebuild(RuntimeUpdateRequest request) {
        // === Stage 1: clear all runtime + emit lifecycle event ===
        logMutation("FULL_REBUILD", "STAGE_1_CLEAR_ALL", null);
        LifecycleEvent startEvent = LifecycleEvent.builder(LifecycleEvent.EventType.FULL_REBUILD_STARTED)
                .source(request.getSource())
                .build();
        broadcastLifecycleEvent(startEvent);

        // === Stage 2: restore RuntimeState snapshot only (no side effects) ===
        logMutation("FULL_REBUILD", "STAGE_2_RESTORE_STATE", null);
        if (clearAllCallback != null) {
            clearAllCallback.clearAll();
        }
        for (ObservationNodeRuntimeState state : runtimeStates.values()) {
            state.reset();
        }

        // === Stage 3: emit rebuild replay delta (各系统消费) ===
        logMutation("FULL_REBUILD", "STAGE_3_EMIT_REBUILD_DELTA", null);
        NodeRuntimeDelta rebuildDelta = NodeRuntimeDelta.builder(NodeRuntimeDelta.DeltaType.FULL_REBUILD)
                .source(request.getSource())
                .context("message", "full rebuild — subscriber runtimes should now replay their state")
                .context("stateCount", runtimeStates.size())
                .build();

        // 同步分发
        for (DeltaSubscriber sub : deltaSubscribers) {
            sub.onDelta(rebuildDelta);
        }
        deltaHistory.add(rebuildDelta);

        // === Stage 4: scheduler/task restore (由 Scheduler 自行处理) ===
        logMutation("FULL_REBUILD", "STAGE_4_SCHEDULER_RESTORE", null);

        // === Stage 5: ui rebuild (由 UI Subscriber 消费 delta 后自行处理) ===
        logMutation("FULL_REBUILD", "STAGE_5_UI_REBUILD", null);

        // === Stage 6: emit lifecycle completed ===
        LifecycleEvent finishEvent = LifecycleEvent.builder(LifecycleEvent.EventType.FULL_REBUILD_FINISHED)
                .source(request.getSource())
                .context("stateCount", runtimeStates.size())
                .build();
        broadcastLifecycleEvent(finishEvent);

        // 清空 Delta History（重建后历史失效）
        clearHistory();

        System.out.println("[Pipeline] FULL_REBUILD: 5 stages complete (" + runtimeStates.size() + " states)");
        return rebuildDelta;
    }

    /** 广播 LifecycleEvent（同步分发） */
    private void broadcastLifecycleEvent(LifecycleEvent event) {
        lifecycleHistory.add(event);
        for (LifecycleEventListener listener : lifecycleListeners) {
            listener.onLifecycleEvent(event);
        }
    }

    // ==================== 辅助方法 ====================

    private Map<String, Object> captureState(ObservationNodeRuntimeState state) {
        if (state == null) return Collections.emptyMap();
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("progress", state.getCurrentProgress());
        snapshot.put("unlocked", state.isUnlocked());
        snapshot.put("researching", state.isResearching());
        snapshot.put("completed", state.isCompleted());
        return snapshot;
    }

    public ObservationNodeRuntimeState getRuntimeState(String nodeId) {
        return runtimeStates.get(nodeId);
    }

    public Map<String, ObservationNodeRuntimeState> getAllRuntimeStates() {
        return Collections.unmodifiableMap(runtimeStates);
    }
}
