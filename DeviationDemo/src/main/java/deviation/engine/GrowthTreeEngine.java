
package deviation.engine;

import deviation.model.GrowthNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GrowthTreeEngine {

    private Map<String, GrowthNode> nodes;
    
    // 所有可追踪的Modifier Key（为了效果叠加清晰）
    public static final List<String> ALL_MODIFIER_KEYS = Arrays.asList(
        "behavior_recognition_accuracy",
        "consistency_growth_efficiency",
        "npc_behavior_recognition_rate",
        "risk_alert_advance_count",
        "exam_prediction_error",
        "mood_fluctuation_reduction",
        "key_rival_recognition_rate",
        "confidence_decline_speed",
        "collapse_alert_advance_weeks",
        "fatigue_loss_probability",
        "bad_decision_probability",
        "week_strategy_profit",
        "rival_trend_accuracy",
        "rank_fluctuation_tolerance",
        "week_strategy_success_rate",
        "mood_anomaly_recognition",
        "risk_alert_accuracy",
        "mood_loss_reduction",
        "week_decision_efficiency",
        "rank_prediction_error",
        "collapse_avoidance_rate",
        "mood_consumption",
        "bad_judgement_penalty",
        "extreme_decision_probability"
    );

    public GrowthTreeEngine() {
        this.nodes = new HashMap<>();
        initNodes();
    }

    private void initNodes() {
        // ============== L0 起始层 ==============
        // 灰尘
        addNode("ECHO_DUST", "灰尘", "灰尘",
                "解锁每周成长日志（基础版）、解锁学习行为记录（刷题/摆烂/复盘等）",
                1,
                Map.of("behavior_recognition_accuracy", 0.15,
                       "consistency_growth_efficiency", 0.05),
                Arrays.asList("weekly_growth_log", "behavior_recording"),
                new ArrayList<>(), 0);
        
        // 人群之后
        addNode("ECHO_CROWD", "人群之后", "人群之后",
                "解锁班级基础动态视图、可看到NPC总分变化箭头（↑ ↓ →）",
                2,
                Map.of("npc_behavior_recognition_rate", 0.10,
                       "risk_alert_advance_count", 1.0),
                Arrays.asList("class_dynamic_view", "score_trend_arrow"),
                new ArrayList<>(), 0);

        // ============== L1 趋势层 ==============
        // 涟漪
        addNode("ECHO_RIPPLE", "涟漪", "涟漪",
                "成绩由单次分数扩展为趋势记录、解锁个人成绩折线图",
                1,
                Map.of("exam_prediction_error", -0.08,
                       "mood_fluctuation_reduction", 0.05),
                Arrays.asList("trend_recording", "personal_score_chart"),
                Arrays.asList("ECHO_DUST"), 1);
        
        // 侧影
        addNode("ECHO_SIDE_PROFILE", "侧影", "侧影",
                "解锁班级上升者提示、每周自动标记1名高风险竞争者",
                3,
                Map.of("key_rival_recognition_rate", 0.20,
                       "confidence_decline_speed", -0.05),
                Arrays.asList("rising_star_alert", "high_risk_rival_marking"),
                Arrays.asList("ECHO_CROWD"), 1);
        
        // 留白处
        addNode("ECHO_BLANK_SPACE", "留白处", "留白处",
                "解锁异常周提示（状态异常、学习断层等）",
                2,
                Map.of("collapse_alert_advance_weeks", 1.0,
                       "fatigue_loss_probability", -0.06),
                Arrays.asList("anomaly_week_alert"),
                Arrays.asList("ECHO_DUST"), 1);

        // ============== L2 因果层 ==============
        // 逆流
        addNode("ECHO_BACKFLOW", "逆流", "逆流",
                "考试后解锁行为回溯、可查看本次成绩主要影响因子",
                4,
                Map.of("bad_decision_probability", -0.12,
                       "week_strategy_profit", 0.08),
                Arrays.asList("behavior_backtrace", "performance_factors"),
                Arrays.asList("ECHO_RIPPLE", "ECHO_BLANK_SPACE"), 2);
        
        // 偏移
        addNode("ECHO_SHIFT", "偏移", "偏移",
                "解锁NPC成长轨迹预测",
                2,
                Map.of("rival_trend_accuracy", 0.18,
                       "rank_fluctuation_tolerance", 0.05),
                Arrays.asList("npc_growth_prediction"),
                Arrays.asList("ECHO_SIDE_PROFILE"), 2);

        // ============== L3 结构层 ==============
        // 群像失真
        addNode("ECHO_DISTORTION", "群像失真", "群像失真",
                "解锁班级生态结构视图、NPC分层显示（爆发 / 稳定 / 崩溃）",
                5,
                Map.of("week_strategy_success_rate", 0.10,
                       "mood_anomaly_recognition", 0.15),
                Arrays.asList("class_ecology_view", "npc_stratification"),
                Arrays.asList("ECHO_BACKFLOW", "ECHO_SHIFT"), 3);
        
        // 暗变量
        addNode("ECHO_DARK_VARIABLE", "暗变量", "暗变量",
                "解锁隐藏影响标签（压力、家庭、波动等）",
                3,
                Map.of("risk_alert_accuracy", 0.25,
                       "mood_loss_reduction", 0.08),
                Arrays.asList("hidden_factor_tags"),
                Arrays.asList("ECHO_SHIFT", "ECHO_BLANK_SPACE"), 3);

        // ============== L4 顶层 ==============
        // 回声结构
        addNode("ECHO_STRUCTURE", "回声结构", "回声结构",
                "解锁完整行为因果链、可预估班级未来趋势（代价：情绪消耗+5%）",
                6,
                Map.of("week_decision_efficiency", 0.15,
                       "rank_prediction_error", -0.20,
                       "collapse_avoidance_rate", 0.12,
                       "mood_consumption", 0.05),
                Arrays.asList("full_causal_chain", "class_future_prediction"),
                Arrays.asList("ECHO_DISTORTION", "ECHO_DARK_VARIABLE"), 4);
        
        // 静止假设
        addNode("ECHO_STATIC_HYPOTHESIS", "静止假设", "静止假设",
                "解锁预测置信区间、所有预测附带可信度提示",
                4,
                Map.of("bad_judgement_penalty", -0.15,
                       "extreme_decision_probability", -0.10),
                Arrays.asList("confidence_interval", "prediction_reliability"),
                Arrays.asList("ECHO_DISTORTION"), 4);
    }

    private void addNode(String id, String name, String displayName, String desc,
                         int requiredWeeks, Map<String, Double> modifiers,
                         List<String> features, List<String> prereqs, int layer) {
        nodes.put(id, new GrowthNode(id, name, displayName, desc, "", requiredWeeks,
                                      modifiers, features, prereqs, layer));
    }

    public GrowthNode getNode(String id) { return nodes.get(id); }

    // ====== 关键：效果叠加系统 ======
    // 获取某一Modifier的总叠加效果（所有已完成/进行中的节点都参与）
    public double getTotalModifier(String key) {
        double total = 0.0;
        for (GrowthNode node : nodes.values()) {
            total += node.getModifier(key);
        }
        return total;
    }
    
    // 获取所有已解锁的可视特征（用于UI）
    public List<String> getUnlockedFeatures() {
        List<String> features = new ArrayList<>();
        for (GrowthNode node : nodes.values()) {
            if (node.isCompleted() || node.getProgressWeeks() > 0) {
                features.addAll(node.getUnlockedFeatures());
            }
        }
        return features;
    }
    
    // 检查某个功能是否已解锁
    public boolean isFeatureUnlocked(String feature) {
        return getUnlockedFeatures().contains(feature);
    }

    public boolean progressNode(String id) {
        GrowthNode node = nodes.get(id);
        if (node == null) return false;
        node.addProgress();
        return true;
    }

    public Map<String, GrowthNode> getAllNodes() { return nodes; }

    public boolean isNodeUnlocked(String id) {
        GrowthNode node = nodes.get(id);
        if (node == null) return false;
        return node.isUnlocked(nodes);
    }

    public List<String> getAvailableNodeIds() {
        List<String> avail = new ArrayList<>();
        for (GrowthNode node : nodes.values()) {
            if (!node.isCompleted() && node.isUnlocked(nodes)) {
                avail.add(node.getId());
            }
        }
        return avail;
    }

    public List<GrowthNode> getNodesByLayer(int layer) {
        List<GrowthNode> result = new ArrayList<>();
        for (GrowthNode node : nodes.values()) {
            if (node.getLayer() == layer) result.add(node);
        }
        return result;
    }
    
    // 获取树的总层数（为了UI）
    public int getTotalLayers() {
        return 5; // 0-4 共5层
    }

    public String getNodeStatus(String id) {
        GrowthNode node = nodes.get(id);
        if (node == null) return "未知节点";
        return String.format("%s [%d/%d] %s",
                node.getName(), node.getProgressWeeks(), node.getRequiredWeeks(),
                node.isCompleted() ? "✓" : "");
    }
}

