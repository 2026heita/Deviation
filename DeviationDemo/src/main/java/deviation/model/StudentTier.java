package deviation.model;

/**
 * StudentTier：学生群体层级（社会结构分布）
 * 
 * 每个层级定义三个参数：
 * - meanShift：均值偏移（影响总分基准）
 * - noiseScale：波动强度（TOP低波动，LOW高波动，SPECIAL非对称）
 * - correlationScale：相关性放大系数（SPECIAL 可放大/反转偏科效应）
 */
public enum StudentTier {
    TOP("学霸", +8.0, 0.5, 0.8),
    MID_HIGH("稳定中上", +3.0, 0.75, 1.0),
    MID("普通主体", 0.0, 1.0, 1.0),
    LOW("弱势群体", -5.0, 1.3, 0.9),
    SPECIAL("偏科异常", 0.0, 1.1, 1.5);

    private final String label;
    private final double meanShift;
    private final double noiseScale;
    private final double correlationScale;

    StudentTier(String label, double meanShift, double noiseScale, double correlationScale) {
        this.label = label;
        this.meanShift = meanShift;
        this.noiseScale = noiseScale;
        this.correlationScale = correlationScale;
    }

    public String getLabel() { return label; }
    public double getMeanShift() { return meanShift; }
    public double getNoiseScale() { return noiseScale; }
    public double getCorrelationScale() { return correlationScale; }

    /** 从 NpcProfile 映射到 StudentTier */
    public static StudentTier fromProfile(NpcProfile profile) {
        if (profile == null) return MID;
        switch (profile) {
            case STABLE_TOP:
            case EXTREME_PERFORMER:
                return TOP;
            case ENGLISH_STABLE:
            case HIDDEN_WORKER:
            case STEADY_MANAGER:
                return MID_HIGH;
            case HISTORY_LATE_BLOOMER:
            case LATE_RISER:
            case HIGH_PRESSURE_SPRINTER:
            case INFO_HUNTER:
            case FAMILY_PRESSURE:
                return MID;
            case SLACKER_SWING:
                return LOW;
            case MATH_MONSTER:
            case PHYSICS_TALENT:
                return SPECIAL;
            default:
                return MID;
        }
    }

    /** 玩家默认层级 */
    public static StudentTier forPlayer() {
        return MID;
    }
}