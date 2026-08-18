package deviation.engine;

import deviation.config.ObservationNodeDatabase;
import deviation.config.ObservationNodeDefinition;
import deviation.model.DefaultNodeAction;
import deviation.model.GrowthNode;
import deviation.model.NodeConverter;
import deviation.model.ResearchNodeData;
import deviation.model.UnifiedNode;
import deviation.util.SafeReturn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ObservationTreeEngine {

    private Map<String, GrowthNode> nodes;
    private boolean initialized = false;

    public ObservationTreeEngine() {
        this.nodes = new HashMap<>();
        try {
            initNodes();
            initialized = true;
        } catch (Exception e) {
            System.err.println("[ObservationEngine] 初始化失败，触发fallback: " + e.getMessage());
            fallbackInit();
        }
    }

    private void initNodes() {
        // 从单一数据源读取节点结构（仅保留 UI 渲染所需的最小 GrowthNode）
        Map<String, ObservationNodeDefinition> definitions = ObservationNodeDatabase.getAllDefinitions();
        for (ObservationNodeDefinition def : definitions.values()) {
            // GrowthNode 仅用于树形展示和 progress 状态管理
            Map<String, Double> modifiers = new HashMap<>(); // GrowthNode 不存储 modifiers
            List<String> features = def.getUnlockedFeatures();
            List<String> prereqs = extractPrerequisiteNodeIds(def);
            int layer = parseTierToLayer(def.getTierName());
            addNode(def.getNodeId(), def.getTitle(), def.getTitle(),
                    def.getDescription(), def.getEffectDescription(),
                    def.getRequiredProgress(), modifiers, features, prereqs, layer);
        }
        System.out.println("[ObservationInit] 节点数量=" + nodes.size());
    }

    /** 从 ObservationNodeDefinition 提取前置节点 ID 列表 */
    private List<String> extractPrerequisiteNodeIds(ObservationNodeDefinition def) {
        List<String> prereqs = new ArrayList<>();
        if (def.getUnlockRules() != null) {
            for (deviation.engine.UnlockCondition cond : def.getUnlockRules().getConditions()) {
                if (cond.getType() == UnlockRuleType.NODE_COMPLETED) {
                    prereqs.add(cond.getTargetId());
                }
            }
        }
        return prereqs;
    }

    /** 阶位名称转 layer 索引 */
    private int parseTierToLayer(String tierName) {
        if (tierName == null) return 0;
        if (tierName.contains("第一")) return 0;
        if (tierName.contains("第二")) return 1;
        if (tierName.contains("第三")) return 2;
        return 0;
    }
    
    /**
     * Fallback初始化 - 保证至少返回6个默认节点
     */
    private void fallbackInit() {
        System.out.println("[EngineWarning] ObservationTreeEngine 未初始化，触发fallback");
        nodes = new HashMap<>();
        
        // 最小可用节点（至少6个）
        addNode("OBS_FALLBACK_1", "观察节点1", "观察节点1", "默认节点", "默认效果", 
                1, new HashMap<>(), Arrays.asList("growth_journal_basic"), new ArrayList<>(), 0);
        addNode("OBS_FALLBACK_2", "观察节点2", "观察节点2", "默认节点", "默认效果",
                2, new HashMap<>(), Arrays.asList("structure_anomaly_detect"), Arrays.asList("OBS_FALLBACK_1"), 0);
        addNode("OBS_FALLBACK_3", "观察节点3", "观察节点3", "默认节点", "默认效果",
                3, new HashMap<>(), new ArrayList<>(), Arrays.asList("OBS_FALLBACK_1"), 0);
        addNode("OBS_FALLBACK_4", "观察节点4", "观察节点4", "默认节点", "默认效果",
                4, new HashMap<>(), new ArrayList<>(), Arrays.asList("OBS_FALLBACK_2", "OBS_FALLBACK_3"), 1);
        addNode("OBS_FALLBACK_5", "观察节点5", "观察节点5", "默认节点", "默认效果",
                5, new HashMap<>(), new ArrayList<>(), Arrays.asList("OBS_FALLBACK_4"), 1);
        addNode("OBS_FALLBACK_6", "观察节点6", "观察节点6", "默认节点", "默认效果",
                6, new HashMap<>(), new ArrayList<>(), Arrays.asList("OBS_FALLBACK_5"), 2);
        initialized = true;
    }
    
    private void addNode(String id, String title, String displayName, String description, 
                         String effectDescription, int progressRequired,
                         Map<String, Double> modifiers, List<String> features,
                         List<String> prerequisiteNodes, int layer) {
        GrowthNode node = new GrowthNode(id, title, displayName, description, effectDescription, 
                                         progressRequired, modifiers, features, prerequisiteNodes, layer);
        nodes.put(id, node);
        System.out.println("[ObservationAdd] 加入节点: " + id + ", 当前总数: " + nodes.size());
    }
    
    public int getTotalLayers() {
        return 3; // 观察系0-2共3层
    }
    
    public double getTotalModifier(String key) {
        double total = 0.0;
        for (GrowthNode node : SafeReturn.safeMap(nodes).values()) {
            total += node.getModifier(key);
        }
        return total;
    }

    public GrowthNode getNode(String id) { 
        if (!initialized) {
            System.out.println("[EngineWarning] ObservationTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        return nodes != null ? nodes.get(id) : null; 
    }

    public boolean progressNode(String id) {
        if (!initialized) {
            System.out.println("[EngineWarning] ObservationTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        GrowthNode node = nodes != null ? nodes.get(id) : null;
        if (node == null) return false;
        node.addProgress();
        return true;
    }

    // ===== Snapshot：research runtime export/import（直接还原，不触发 unlock/complete/事件） =====

    /** 导出每个节点的 progressWeeks（authoritative research runtime）。 */
    public Map<String, Integer> exportResearchProgress() {
        Map<String, Integer> out = new HashMap<>();
        for (Map.Entry<String, GrowthNode> e : SafeReturn.safeMap(nodes).entrySet()) {
            out.put(e.getKey(), e.getValue().getProgressWeeks());
        }
        return out;
    }

    /** 导入节点进度。未知 nodeId 明确失败（避免静默丢失 / NPE）。 */
    public void importResearchProgress(Map<String, Integer> progress) {
        if (progress == null) return;
        for (Map.Entry<String, Integer> e : progress.entrySet()) {
            GrowthNode node = getNode(e.getKey());
            if (node == null) {
                throw new IllegalArgumentException(
                    "Snapshot contains unknown observation research node: " + e.getKey());
            }
            node.restoreProgress(e.getValue());
        }
    }

    public Map<String, GrowthNode> getAllNodes() { 
        if (!initialized) {
            System.out.println("[EngineWarning] ObservationTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        
        // 【1】节点来源定位 - ObservationTreeEngine返回节点时打印
        java.util.List<String> nodeNames = new java.util.ArrayList<>(SafeReturn.safeMap(nodes).keySet());
        System.out.println("[TreeSource] 当前树类型=observation，来源类=ObservationTreeEngine，来源方法=getAllNodes，节点数量=" + (nodes != null ? nodes.size() : 0) + "，节点名称=" + nodeNames);
        
        return SafeReturn.safeMap(nodes); 
    }

    public boolean isNodeUnlocked(String id) {
        if (!initialized) {
            System.out.println("[EngineWarning] ObservationTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        GrowthNode node = nodes != null ? nodes.get(id) : null;
        if (node == null) return false;
        return node.isUnlocked(SafeReturn.safeMap(nodes));
    }
    
    public List<String> getAvailableNodeIds() {
        if (!initialized) {
            System.out.println("[EngineWarning] ObservationTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        List<String> avail = new ArrayList<>();
        for (GrowthNode node : SafeReturn.safeMap(nodes).values()) {
            if (!node.isCompleted() && node.isUnlocked(SafeReturn.safeMap(nodes))) {
                avail.add(node.getId());
            }
        }
        return SafeReturn.safeList(avail);
    }

    /**
     * 获取统一格式的节点列表（用于新的UI系统）
     */
    public List<UnifiedNode> getAllUnifiedNodes() {
        if (!initialized) {
            System.out.println("[EngineWarning] ObservationTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        
        List<UnifiedNode> unifiedNodes = NodeConverter.fromGrowthNodeMap(nodes, "observation");
        
        // 给每个观察树节点添加默认行为
        for (UnifiedNode node : unifiedNodes) {
            node.setAction(new DefaultNodeAction());
        }
        
        // 打印来源日志
        java.util.List<String> nodeNames = new java.util.ArrayList<>();
        for (UnifiedNode node : unifiedNodes) {
            nodeNames.add(node.getId());
        }
        System.out.println("[TreeSource] 当前树类型=observation，来源类=ObservationTreeEngine，来源方法=getAllUnifiedNodes，节点数量=" + unifiedNodes.size() + "，节点名称=" + nodeNames);
        
        return unifiedNodes;
    }

    /**
     * 节点定义注册（纯数据层，不持有 pipeline 引用）
     * 职责：向 ResearchManager 注册 UnifiedNode + ResearchNodeData。
     * 仅由 PipelineBootstrap 调用。
     */
    public void registerDefinitions(ResearchManager manager) {
        if (!initialized) {
            System.out.println("[ResearchRegister] ObservationTreeEngine 未初始化，无法注册定义");
            return;
        }
        for (GrowthNode gn : SafeReturn.safeMap(nodes).values()) {
            UnifiedNode un = NodeConverter.fromGrowthNode(gn, "observation");
            un.setAction(new DefaultNodeAction());

            ObservationNodeDefinition def = ObservationNodeDatabase.getDefinition(gn.getId());
            ResearchNodeData rData = (def != null) ? def.toResearchNodeData() : null;
            if (rData == null) {
                System.out.println("[ResearchRegister] WARNING: no definition for " + gn.getId()
                        + ", using fallback (researchTime=60, complexity=0.2)");
                rData = new ResearchNodeData(60, 0.2f,
                        null, gn.getUnlockedFeatures(), gn.getModifiers());
            }

            manager.registerNode(un, rData);
            System.out.println("[ResearchRegister] definition: " + gn.getId()
                    + " (time=" + rData.getResearchTime() + ", complexity=" + rData.getComplexity() + ")");
        }
        System.out.println("[ResearchRegister] total definitions: " + nodes.size());
    }

    /**
     * RuntimeState 工厂注册（仅生成，不注册到 pipeline 内部）
     * 由 PipelineBootstrap 传入 pipeline，由 pipeline.registerRuntimeState() 完成注册。
     * 仅由 PipelineBootstrap 调用。
     */
    public void registerRuntimeStates(NodeRuntimePipeline pipeline) {
        if (!initialized) {
            System.out.println("[ResearchRegister] ObservationTreeEngine 未初始化，无法注册 RuntimeState");
            return;
        }
        for (GrowthNode gn : SafeReturn.safeMap(nodes).values()) {
            pipeline.registerRuntimeState(gn.getId(), new ObservationNodeRuntimeState(gn.getId()));
        }
        System.out.println("[ResearchRegister] total runtime states: " + nodes.size());
    }
}
