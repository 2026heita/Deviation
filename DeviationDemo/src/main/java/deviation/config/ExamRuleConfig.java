package deviation.config;

/**
 * ExamRuleConfig：考试规则纯配置（不含任何 if/switch/UI 逻辑）
 */
public final class ExamRuleConfig {

    private final int noiseRange;
    private final double difficultyMultiplier;

    public ExamRuleConfig(int noiseRange, double difficultyMultiplier) {
        this.noiseRange = noiseRange;
        this.difficultyMultiplier = difficultyMultiplier;
    }

    public int getNoiseRange() { return noiseRange; }
    public double getDifficultyMultiplier() { return difficultyMultiplier; }
}
