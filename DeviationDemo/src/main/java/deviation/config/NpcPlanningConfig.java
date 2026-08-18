package deviation.config;

/**
 * NPC 学业规划配置：集中管理 AI 规划使用的参数。
 *
 * 只放本批 NPC AI 新增参数，不复制 GrowthEngine / AcademicAbilityResolver 的现有配置。
 * 权重合法性（main/keep/weak 权重和）由 Strategy 已归一化保证，此处不再重复定义计划权重。
 */
public final class NpcPlanningConfig {

    // ========== 学科优先级评分权重（选择 main/keep/weak 用，只读决策） ==========
    /** 薄弱学科在优先级评分中的地位 */
    public static final double WEAK_SUBJECT_PRIORITY_WEIGHT = 0.5;
    /** 当前优势学科保持的权重 */
    public static final double STRONG_SUBJECT_KEEP_WEIGHT = 0.35;
    /** 遗忘严重学科优先级权重 */
    public static final double FORGETTING_PRIORITY_WEIGHT = 0.30;
    /** 趋势/状态斜率权重（stability 型 main 候选用） */
    public static final double TREND_WEIGHT = 0.20;

    // ========== 疲劳 / 状态 ==========
    /** 疲劳高于该阈值视为高疲劳，AI 降低激进学习、提高恢复倾向 */
    public static final double HIGH_FATIGUE_THRESHOLD = 60.0;
    /** 高疲劳时的激进学习削减（用于倾向选择恢复型策略，不扣正式分） */
    public static final double HIGH_FATIGUE_STUDY_REDUCTION = 0.20;

    // ========== 考试临近 ==========
    /** 距离下次考试小于等于该周数视为考前窗口 */
    public static final int EXAM_NEAR_WEEKS = 2;
    /** 考前弱科优先级提升（只影响再分配，不突然全员同科） */
    public static final double EXAM_PREP_WEAK_PRIORITY = 0.80;

    // ========== 权重合法性参考 ==========
    /** 计划 main 权重允许区间（由 Strategy 提供，此处为校验参考） */
    public static final double MIN_MAIN_WEIGHT = 0.20;
    public static final double MAX_MAIN_WEIGHT = 0.70;

    /** 明显弱科判定：averageIndex - weakestIndex 的差距阈值 */
    public static final double WEAK_GAP_THRESHOLD = 8.0;

    private NpcPlanningConfig() {
        // 防实例化
    }
}