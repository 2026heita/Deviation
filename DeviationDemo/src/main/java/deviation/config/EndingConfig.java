package deviation.config;

/**
 * EndingConfig：结束评价阈值（统一为 0~1 分数比例，禁用绝对分数线）。
 *
 * 转换说明：
 *   旧版 EndingEngine 基于 900 分制（历史满分）使用绝对阈值：
 *     STABLE_UP       totalScore >= 550  → 550/900 = 0.6111
 *     COST_VICTORY    totalScore >= 500  → 500/900 = 0.5556
 *     LOW_RECOVERY    totalScore >= 480  → 480/900 = 0.5333
 *     POTENTIAL_UNFULFILLED totalScore < 420 → 420/900 = 0.4667
 *   本批将上述绝对阈值换算为比例，再应用到当前动态 maxTotal（ExamScoreRules.getMaxTotal()），
 *   保持旧评价的相对严格程度，只修分制与生命周期。
 */
public final class EndingConfig {

    /** 优秀线（STABLE_UP）：scoreRatio >= EXCELLENT_RATIO 视为高分 */
    public static final double EXCELLENT_RATIO = 550.0 / 900.0;

    /** 良好线（LOW_RECOVERY）：scoreRatio >= GOOD_RATIO */
    public static final double GOOD_RATIO = 480.0 / 900.0;

    /** 代价线（COST_VICTORY）：scoreRatio >= COST_RATIO */
    public static final double COST_RATIO = 500.0 / 900.0;

    /** 风险线（POTENTIAL_UNFULFILLED）：scoreRatio < RISK_RATIO 视为低分 */
    public static final double RISK_RATIO = 420.0 / 900.0;

    private EndingConfig() {}
}