package deviation.engine;

/**
 * 叙事运行时状态（NarrativeState）
 * 
 * 职责：使叙事从"输出描述层"变为"参与计算的运行时变量"
 * 
 * 三个维度：
 * 1. currentNarrativeType - 当前叙事类型（感知异常/社会观察/解释重构）
 * 2. narrativeIntensity   - 叙事强度 (0.0~1.0)
 * 3. narrativeStability   - 叙事稳定度 (0.0~1.0)
 * 
 * 影响范围：
 * - EventPool: 叙事类型偏移事件权重
 * - CognitiveFocusManager: 叙事强度影响 tag 匹配权重，稳定度影响 focus 漂移
 * - RuleEngine: 叙事类型影响语义冲突允许度
 */
public class NarrativeState {

    /** 叙事类型枚举 */
    public enum NarrativeType {
        PERCEPTION_ABNOMALY,   // 感知异常
        SOCIAL_OBSERVATION,    // 社会观察
        INTERPRETATION_RECONSTRUCT // 解释重构
    }

    private static NarrativeType currentNarrativeType = null;
    private static double narrativeIntensity = 0.0;    // 0.0 ~ 1.0
    private static double narrativeStability = 1.0;    // 0.0 ~ 1.0（1.0=最稳定）

    /**
     * 根据节点更新叙事状态（由 CognitivePipeline 调用）
     */
    public static void updateFromNode(String nodeId) {
        NodeRelationEngine.CognitivePath path = NodeRelationEngine.getNodePath(nodeId);
        if (path == null) {
            return;
        }

        // 映射认知路径到叙事类型
        NarrativeType newType;
        switch (path.name) {
            case "感知异常":
                newType = NarrativeType.PERCEPTION_ABNOMALY;
                break;
            case "社会观察":
                newType = NarrativeType.SOCIAL_OBSERVATION;
                break;
            case "解释重构":
                newType = NarrativeType.INTERPRETATION_RECONSTRUCT;
                break;
            default:
                return;
        }

        // 计算路径进度（决定强度）
        int completedCount = 0;
        int totalCount = path.nodeIds.size();
        for (String n : path.nodeIds) {
            if (ObservationBonusRegistry.isUnlocked(n)) {
                completedCount++;
            }
        }

        // 强度 = 进度比例
        double newIntensity = (double) completedCount / totalCount;

        // 如果类型相同，稳定度上升；如果类型改变，稳定度下降
        if (currentNarrativeType == newType) {
            narrativeStability = Math.min(1.0, narrativeStability + 0.1);
        } else if (currentNarrativeType != null) {
            narrativeStability = Math.max(0.3, narrativeStability - 0.2);
        }

        currentNarrativeType = newType;
        narrativeIntensity = newIntensity;

        System.out.println("[NarrativeState] type=" + currentNarrativeType 
            + ", intensity=" + String.format("%.2f", narrativeIntensity) 
            + ", stability=" + String.format("%.2f", narrativeStability));
    }

    // ==================== 查询接口（被各模块读取） ====================

    public static NarrativeType getCurrentNarrativeType() {
        return currentNarrativeType;
    }

    public static double getNarrativeIntensity() {
        return narrativeIntensity;
    }

    public static double getNarrativeStability() {
        return narrativeStability;
    }

    public static boolean isActive() {
        return currentNarrativeType != null;
    }

    /**
     * 获取叙事类型对事件权重的偏移值
     * 感知异常 → STRUCTURAL 事件概率 +15%
     * 社会观察 → IMPORTANT 事件概率 +10%
     * 解释重构 → hiddenEvent 概率 +20%
     */
    public static double getEventWeightModifier(String eventType) {
        if (currentNarrativeType == null) return 0.0;

        switch (currentNarrativeType) {
            case PERCEPTION_ABNOMALY:
                if ("STRUCTURAL".equals(eventType)) return 0.15 * narrativeIntensity;
                break;
            case SOCIAL_OBSERVATION:
                if ("IMPORTANT".equals(eventType)) return 0.10 * narrativeIntensity;
                break;
            case INTERPRETATION_RECONSTRUCT:
                if ("HIDDEN".equals(eventType)) return 0.20 * narrativeIntensity;
                break;
        }
        return 0.0;
    }

    /**
     * 获取叙事对 tag match 权重的增益
     * 叙事强度越高，tag 匹配权重加成越大
     */
    public static double getTagMatchBonus() {
        return narrativeIntensity * 0.10; // 最多 +0.10
    }

    /**
     * 获取叙事对 focus 漂移的影响
     * 稳定度越低，越容易漂移（返回漂移概率增量）
     */
    public static double getFocusDriftChance() {
        if (currentNarrativeType == null) return 0.0;
        return (1.0 - narrativeStability) * 0.30; // 最高 30% 漂移概率
    }

    /**
     * 获取叙事对语义冲突允许度的偏移
     * 解释重构状态 → 放宽
     * 感知异常状态 → 收紧
     */
    public static double getSemanticConflictModifier() {
        if (currentNarrativeType == null) return 0.0;

        switch (currentNarrativeType) {
            case INTERPRETATION_RECONSTRUCT:
                return narrativeIntensity * 0.20; // 放宽 20%
            case PERCEPTION_ABNOMALY:
                return -narrativeIntensity * 0.10; // 收紧 10%
            case SOCIAL_OBSERVATION:
                return narrativeIntensity * 0.05; // 轻微放宽
            default:
                return 0.0;
        }
    }

    public static void reset() {
        currentNarrativeType = null;
        narrativeIntensity = 0.0;
        narrativeStability = 1.0;
    }
}
