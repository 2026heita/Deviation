package deviation.engine;

import deviation.model.DefaultNodeAction;
import deviation.model.GrowthNode;
import deviation.model.NodeConverter;
import deviation.model.UnifiedNode;
import deviation.util.SafeReturn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MethodTreeEngine {

    private Map<String, GrowthNode> nodes;
    private boolean initialized = false;

    public MethodTreeEngine() {
        this.nodes = new HashMap<>();
        try {
            initNodes();
            initialized = true;
        } catch (Exception e) {
            System.err.println("[MethodEngine] 初始化失败，触发fallback: " + e.getMessage());
            fallbackInit();
        }
    }

    private void initNodes() {
        // =========================================
        // 【临时验证】旧节点已注释，用于验证是否是Engine残留
        // 12个方法树节点已全部注释，等待重新设计
        // =========================================
        
        /*
        // L0 起始层
        addNode("M_FIRST_PAGE", "第一页", "第一页", "你第一次不再只是翻开书。", 1, 
                new HashMap<String, Double>() {{ put("learningEfficiency", 0.05); put("wasteLearningChance", -0.08); }},
                Arrays.asList("mode_subdivision"), 
                Arrays.asList(), 0);
        addNode("M_FRAGMENT", "碎片", "碎片", "完整的东西，往往从切开开始。", 2, 
                new HashMap<String, Double>() {{ put("subjectGrowth", 0.08); put("forgettingRate", -0.05); }},
                Arrays.asList("subject_modules"), 
                Arrays.asList(), 0);
        addNode("M_OLD_TRACE", "旧痕", "旧痕", "错误如果不被留下，它会回来。", 2, 
                new HashMap<String, Double>() {{ put("sameErrorRepeat", -0.12); put("proficiencyGrowth", 0.05); }},
                Arrays.asList("wrong_note"), 
                Arrays.asList(), 0);

        // L1 执行层
        addNode("M_SECTION", "切面", "切面", "你开始知道哪里该用力。", 2, 
                new HashMap<String, Double>() {{ put("focusSubjectEfficiency", 0.15); put("baseSubjectDropChance", -0.08); }},
                Arrays.asList("weekly_priority"), 
                Arrays.asList("M_FRAGMENT"), 1);
        addNode("M_REWRITE", "复写", "复写", "真正的进步，往往像重复。", 3, 
                new HashMap<String, Double>() {{ put("wrongConversion", 0.20); put("examStability", 0.05); }},
                Arrays.asList("wrong_retrain"), 
                Arrays.asList("M_OLD_TRACE"), 1);

        // L2 策略层
        addNode("M_FORK", "岔路", "岔路", "时间从来不够，所以必须舍弃。", 4, 
                new HashMap<String, Double>() {{ put("riskSubjectBurst", 0.18); put("fatigueGrowth", 0.06); }},
                Arrays.asList("third_slot"), 
                Arrays.asList("M_SECTION", "M_REWRITE"), 2);
        addNode("M_INERTIA", "惯性", "惯性", "重复开始自己推动自己。", 2, 
                new HashMap<String, Double>() {{ put("consecutiveBonus", 0.10); put("consistencyGrowth", 0.12); }},
                Arrays.asList("consecutive_bonus"), 
                Arrays.asList("M_REWRITE"), 2);
        addNode("M_SKIP_NEAR", "舍近", "舍近", "有时眼前的问题，不值得解决。", 3, 
                new HashMap<String, Double>() {{ put("timeUtilization", 0.15); put("shortTermBaseDrop", -0.03); }},
                Arrays.asList("give_up_low_yield"), 
                Arrays.asList("M_SECTION"), 2);

        // L3 重构层
        addNode("M_BEYOND_MODEL", "模型之外", "模型之外", "题目第一次不再是题目。", 5, 
                new HashMap<String, Double>() {{ put("newProblemAdapt", 0.20); put("onSpotPerf", 0.08); }},
                Arrays.asList("pattern_abstraction"), 
                Arrays.asList("M_FORK", "M_INERTIA"), 3);
        addNode("M_REHEAT", "回炉", "回炉", "旧错误被重新送回火里。", 4, 
                new HashMap<String, Double>() {{ put("longTermForgetting", -0.18); put("masteryGrowth", 0.10); }},
                Arrays.asList("historical_retrain"), 
                Arrays.asList("M_INERTIA", "M_SKIP_NEAR"), 3);

        // L4 顶层
        addNode("M_METHOD_WEIGHTLESS", "方法失重", "方法失重", "你终于不再依赖某一种方法。", 6, 
                new HashMap<String, Double>() {{ put("strategyFaultTolerance", 0.20); put("onSpotFluctuation", -0.10); put("learningEfficiency", 0.10); }},
                Arrays.asList("mid_week_switch"), 
                Arrays.asList("M_BEYOND_MODEL", "M_REHEAT"), 4);
        addNode("M_NO_GUIDANCE", "无人指导", "无人指导", "你开始建立自己的标准。", 5, 
                new HashMap<String, Double>() {{ put("customStrategyReward", 0.18); put("wrongStrategyPenalty", 0.08); }},
                Arrays.asList("custom_weight"), 
                Arrays.asList("M_BEYOND_MODEL"), 4);
        */
        
        // 【临时】暂时不初始化任何节点，验证UI是否真的无残留
        // 等待重新设计方法树内容
    }
    
    /**
     * Fallback初始化 - 保证至少返回空安全结构
     */
    private void fallbackInit() {
        System.out.println("[EngineWarning] MethodTreeEngine 未初始化，触发fallback");
        nodes = new HashMap<>();
        
        // 最小可用结构（至少空安全）
        addNode("M_FALLBACK_1", "方法节点1", "方法节点1", "默认节点", 1, 
                new HashMap<>(), Arrays.asList(), Arrays.asList(), 0);
        addNode("M_FALLBACK_2", "方法节点2", "方法节点2", "默认节点", 1, 
                new HashMap<>(), Arrays.asList(), Arrays.asList(), 0);
        
        initialized = true;
        System.out.println("[MethodFallback] fallback节点数量=" + nodes.size());
    }

    private void addNode(String id, String name, String displayName, String desc, int required,
                      Map<String, Double> modifiers, List<String> features, List<String> prereqs, int layer) {
        nodes.put(id, new GrowthNode(id, name, displayName, desc, "", required, modifiers, features, prereqs, layer));
    }
    
    public int getTotalLayers() {
        return 5; // 方法系0-4共5层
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
            System.out.println("[EngineWarning] MethodTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        return nodes != null ? nodes.get(id) : null; 
    }

    public boolean progressNode(String id) {
        if (!initialized) {
            System.out.println("[EngineWarning] MethodTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        GrowthNode node = nodes != null ? nodes.get(id) : null;
        if (node == null) return false;
        node.addProgress();
        return true;
    }

    // ===== Snapshot：research runtime export/import（直接还原，不触发 unlock/complete/事件） =====

    public Map<String, Integer> exportResearchProgress() {
        Map<String, Integer> out = new HashMap<>();
        for (Map.Entry<String, GrowthNode> e : SafeReturn.safeMap(nodes).entrySet()) {
            out.put(e.getKey(), e.getValue().getProgressWeeks());
        }
        return out;
    }

    public void importResearchProgress(Map<String, Integer> progress) {
        if (progress == null) return;
        for (Map.Entry<String, Integer> e : progress.entrySet()) {
            GrowthNode node = getNode(e.getKey());
            if (node == null) {
                throw new IllegalArgumentException(
                    "Snapshot contains unknown method research node: " + e.getKey());
            }
            node.restoreProgress(e.getValue());
        }
    }

    public Map<String, GrowthNode> getAllNodes() { 
        if (!initialized) {
            System.out.println("[EngineWarning] MethodTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        
        // 【1】节点来源定位 - MethodTreeEngine返回节点时打印
        java.util.List<String> nodeNames = new java.util.ArrayList<>(SafeReturn.safeMap(nodes).keySet());
        System.out.println("[TreeSource] 当前树类型=method，来源类=MethodTreeEngine，来源方法=getAllNodes，节点数量=" + (nodes != null ? nodes.size() : 0) + "，节点名称=" + nodeNames);
        
        return SafeReturn.safeMap(nodes); 
    }

    public boolean isNodeUnlocked(String id) {
        if (!initialized) {
            System.out.println("[EngineWarning] MethodTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        GrowthNode node = nodes != null ? nodes.get(id) : null;
        if (node == null) return false;
        return node.isUnlocked(SafeReturn.safeMap(nodes));
    }
    
    public List<String> getAvailableNodeIds() {
        if (!initialized) {
            System.out.println("[EngineWarning] MethodTreeEngine 未初始化，触发fallback");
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
            System.out.println("[EngineWarning] MethodTreeEngine 未初始化，触发fallback");
            fallbackInit();
        }
        
        List<UnifiedNode> unifiedNodes = NodeConverter.fromGrowthNodeMap(nodes, "method");
        
        // 给每个方法树节点添加默认行为
        for (UnifiedNode node : unifiedNodes) {
            node.setAction(new DefaultNodeAction());
        }
        
        // 打印来源日志
        java.util.List<String> nodeNames = new java.util.ArrayList<>();
        for (UnifiedNode node : unifiedNodes) {
            nodeNames.add(node.getId());
        }
        System.out.println("[TreeSource] 当前树类型=method，来源类=MethodTreeEngine，来源方法=getAllUnifiedNodes，节点数量=" + unifiedNodes.size() + "，节点名称=" + nodeNames);
        
        return unifiedNodes;
    }
}


