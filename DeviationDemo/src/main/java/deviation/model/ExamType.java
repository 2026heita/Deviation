package deviation.model;

public enum ExamType {
    NONE(null, 0, 1.0),
    BASELINE("基础测评", 4, 1.0),
    QUIZ("小测", 4, 1.05),
    MONTHLY("月考", 6, 1.0),
    MIDTERM("期中考试", 8, 0.95);

    private final String name;
    private final int noiseRange;
    /** 得分倍率（方案A语义）：multiplier 越低代表考试越难（分数越被压低）。1.00=标准，0.95=更难，1.05=更易。 */
    private final double difficultyMultiplier;

    ExamType(String name, int noiseRange, double difficultyMultiplier) {
        this.name = name;
        this.noiseRange = noiseRange;
        this.difficultyMultiplier = difficultyMultiplier;
    }

    public String getName() { return name; }
    public int getNoiseRange() { return noiseRange; }
    /** 得分倍率（方案A）：multiplier 越低 = 考试越难（分数越被压低）。见 {@link #difficultyMultiplier}。 */
    public double getDifficultyMultiplier() { return difficultyMultiplier; }
}
