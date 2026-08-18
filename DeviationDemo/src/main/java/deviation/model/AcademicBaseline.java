package deviation.model;

/**
 * 学业基线快照（不可变）
 * 记录学生初始化时某科的原始学业状态
 * 用于计算 effectiveAbility 时的 progressDelta
 */
public final class AcademicBaseline {
    private final double mastery;
    private final double proficiency;
    private final double confidence;
    private final double forgetting;
    private final double trend;

    public AcademicBaseline(double mastery, double proficiency, double confidence,
                           double forgetting, double trend) {
        this.mastery = mastery;
        this.proficiency = proficiency;
        this.confidence = confidence;
        this.forgetting = forgetting;
        this.trend = trend;
    }

    public double getMastery() { return mastery; }
    public double getProficiency() { return proficiency; }
    public double getConfidence() { return confidence; }
    public double getForgetting() { return forgetting; }
    public double getTrend() { return trend; }

    @Override
    public String toString() {
        return String.format("Baseline[m=%.1f,p=%.1f,c=%.1f,f=%.1f,t=%.1f]",
            mastery, proficiency, confidence, forgetting, trend);
    }
}
