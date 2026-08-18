package deviation.config;

/**
 * WeeklyLearningConfig：周学习效率链的边界与系数配置
 *
 * 覆盖范围：
 * - finalEfficiency 的合法上下界（base × effect × perturbation 之后 clamp）
 * - 周末 DEEP_STUDY 对所选科目的即时学科成长系数
 *
 * 禁止在 GameEngine / GrowthEngine / Resolver 中散落魔法数字。
 */
public final class WeeklyLearningConfig {

    /** 周学习效率（finalEfficiency）下界 */
    public static final double MIN_LEARNING_EFFICIENCY = 0.3;

    /** 周学习效率（finalEfficiency）上界 */
    public static final double MAX_LEARNING_EFFICIENCY = 1.5;

    /**
     * 周末 DEEP_STUDY 的即时学科成长系数：
     * 当玩家选择"数学 DEEP_STUDY"时，仅对本科施加一次性的 mastery/proficiency 成长。
     * 语义选择：即时学科成长（而非"立即 + 下周同科 Effect"双重收益）。
     */
    public static final double WEEKEND_DEEP_STUDY_COEFFICIENT = 0.25;

    private WeeklyLearningConfig() {}
}