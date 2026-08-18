package deviation.test;

import deviation.config.EndingConfig;
import deviation.data.WeekCalendar;
import deviation.engine.CompetitionRankingService;
import deviation.engine.EndingEngine;
import deviation.engine.NpcEngine;
import deviation.model.*;
import deviation.util.ExamScoreRules;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 第三批 E 回归测试：Ending 结算 + SchoolRank + 结束阶段分数口径统一。
 *
 * 覆盖：正式 ending 准入、最终周来源、成绩只用正式 ExamResult、不一致被拒、
 *       满分动态、ratio 评价、classRank 真实排序、姓名不影响、非考试周不漂移、
 *       ending 用最新 rank、无 900 生产逻辑、G_GLPY 不再默认。
 */
public class EndingRankingRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== EndingRanking 回归测试 ===\n");

        int passed = 0;
        int failed = 0;

        String[] testNames = {
            "Test 1: 学期未完成不允许正式生成 Ending",
            "Test 2: 最终周来自 WeekCalendar.getTotalWeeks()",
            "Test 3: Ending 成绩只用最终正式 ExamResult（不重算 SubjectState）",
            "Test 4: totalScore / ExamResult 不一致被明确拒绝",
            "Test 5: 满分动态计算（core subject max sum）",
            "Test 6: 评价按 score/maxTotal 比例",
            "Test 7: classRank 真实排序（800/700/600 → 1/2/3）",
            "Test 8: 姓名不影响 rank",
            "Test 9: 非考试周 official score 不变则 rank 不漂移",
            "Test 10: Ending 使用最新 classRank/schoolRank",
            "Test 11: 无 900 分制生产逻辑（EndingConfig 全为 0~1 比例）",
            "Test 12: NPC plan 不再默认 G_GLPY",
        };

        for (int i = 0; i < testNames.length; i++) {
            int testNo = i + 1;
            try {
                invoke(testNo);
                System.out.println("✓ " + testNames[i] + " PASS");
                passed++;
            } catch (AssertionError e) {
                System.out.println("✗ " + testNames[i] + " FAIL: " + e.getMessage());
                e.printStackTrace();
                failed++;
            } catch (Exception e) {
                System.out.println("✗ " + testNames[i] + " ERROR: " + e.getMessage());
                e.printStackTrace();
                failed++;
            }
        }

        System.out.println("\n=== 测试结果 ===");
        System.out.println("通过: " + passed);
        System.out.println("失败: " + failed);
        System.out.println("总计: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void invoke(int testNo) {
        switch (testNo) {
            case 1: testNotEligibleRejectsEnding(); return;
            case 2: testFinalWeekFromCalendar(); return;
            case 3: testScoreFromOfficialExamResult(); return;
            case 4: testMismatchRejected(); return;
            case 5: testMaxTotalDynamic(); return;
            case 6: testRatioEvaluation(); return;
            case 7: testClassRankRealSort(); return;
            case 8: testNameDoesNotAffectRank(); return;
            case 9: testNoRankDriftOnStableScore(); return;
            case 10: testEndingUsesLatestRank(); return;
            case 11: testNo900Production(); return;
            case 12: testNoGLPYDefault(); return;
            default: throw new IllegalStateException("未知测试: " + testNo);
        }
    }

    /** Test 1: 学期未完成 → 不正式生成 Ending（拒绝） */
    private static void testNotEligibleRejectsEnding() {
        GameState gs = new GameState(); // currentWeek=1, termCompleted=false
        if (EndingEngine.isEligibleForEnding(gs)) {
            throw new AssertionError("学期未完成不应允许结算");
        }
        boolean thrown = false;
        try {
            EndingEngine.calculateEnding(gs);
        } catch (IllegalStateException e) {
            thrown = true;
        }
        if (!thrown) {
            throw new AssertionError("未完成学期调用 calculateEnding 应被拒绝");
        }
    }

    /** Test 2: 最终周 = WeekCalendar.getTotalWeeks() */
    private static void testFinalWeekFromCalendar() {
        int totalWeeks = WeekCalendar.getTotalWeeks();

        // 在 finalWeek 且 termCompleted 时准入
        GameState eligible = new GameState();
        StateMutationGuard.beginMutation();
        eligible.setCurrentWeek(totalWeeks);
        eligible.markTermCompleted();
        StateMutationGuard.endMutation();
        if (!EndingEngine.isEligibleForEnding(eligible)) {
            throw new AssertionError("在 getTotalWeeks() 周且 termCompleted 时应准入");
        }

        // 中间周（week=1）即使不完整也应拒绝（与 8/20 硬编码无关，随 getTotalWeeks 变化）
        GameState early = new GameState();
        if (EndingEngine.isEligibleForEnding(early)) {
            throw new AssertionError("中间周不应准入");
        }
        if (EndingEngine.isEligibleForEnding(eligible) && totalWeeks <= 0) {
            throw new AssertionError("总周数非法");
        }
    }

    /** Test 3: Ending 成绩只用最终正式 ExamResult，不重算 SubjectState */
    private static void testScoreFromOfficialExamResult() {
        Student player = new Student("P", true);
        ExamResult exam = examWithTotal(WeekCalendar.getTotalWeeks(), 810.0);
        player.setLatestExamResult(exam);

        // 人为把 SubjectState 总分改得不同，但 Ending 必须用 ExamResult 的 810
        double subjectSum = 0;
        for (Subject s : Subject.coreSubjects()) {
            SubjectState st = player.getSubjectState(s);
            st.setCurrentScore(40.0);
            subjectSum += 40.0;
        }
        player.setTotalScore(exam.getTotalScore()); // 口径一致

        // 校验一致，不抛
        EndingEngine.validateScoreConsistency(player);

        double ratio = EndingEngine.scoreRatio(player, ExamScoreRules.getMaxTotal());
        double expected = exam.getTotalScore() / ExamScoreRules.getMaxTotal();
        if (Math.abs(ratio - expected) > 1e-9) {
            throw new AssertionError("Ending 应使用正式 ExamResult total=" + exam.getTotalScore()
                + " 计算比例，实际=" + ratio);
        }
        // 不能重算 SubjectState 之和
        double notSubjectSum = subjectSum / ExamScoreRules.getMaxTotal();
        if (Math.abs(ratio - notSubjectSum) < 1e-6) {
            throw new AssertionError("Ending 不应依赖 SubjectState 之和");
        }
    }

    /** Test 4: totalScore != ExamResult → 明确拒绝 */
    private static void testMismatchRejected() {
        Student player = new Student("P", true);
        ExamResult exam = examWithTotal(WeekCalendar.getTotalWeeks(), 800.0);
        player.setLatestExamResult(exam);
        player.setTotalScore(850.0); // 不一致

        boolean thrown = false;
        try {
            EndingEngine.validateScoreConsistency(player);
        } catch (IllegalStateException e) {
            thrown = true;
        }
        if (!thrown) {
            throw new AssertionError("totalScore 与 ExamResult 不一致应被拒绝");
        }
    }

    /** Test 5: 满分动态计算 = core subject max sum（测试不以 1050 为来源） */
    private static void testMaxTotalDynamic() {
        double dynamic = ExamScoreRules.getMaxTotal();
        double fromEnum = 0;
        for (Subject s : Subject.coreSubjects()) {
            fromEnum += s.getMaxScore();
        }
        if (Math.abs(dynamic - fromEnum) > 1e-9) {
            throw new AssertionError("getMaxTotal 应与 core subject max 之和一致: " + dynamic + " vs " + fromEnum);
        }
        if (dynamic <= 0) {
            throw new AssertionError("maxTotal 应为正");
        }
    }

    /** Test 6: 评价按 score/maxTotal 比例（EndingConfig 阈值在 0~1） */
    private static void testRatioEvaluation() {
        double[] ratios = {EndingConfig.EXCELLENT_RATIO, EndingConfig.GOOD_RATIO,
                           EndingConfig.COST_RATIO, EndingConfig.RISK_RATIO};
        for (double r : ratios) {
            if (r <= 0 || r >= 1) {
                throw new AssertionError("EndingConfig ratio 应在 (0,1)，实际=" + r);
            }
        }

        // 高 ratio（totalScore == maxTotal → ratio=1）→ STABLE_UP 方向
        Student player = new Student("P", true);
        player.setTotalScore(ExamScoreRules.getMaxTotal());
        player.setClassRank(1);
        player.setFatigue(50);
        player.setEmotion(50);
        player.setConfidence(60);
        player.setSelfConsistency(60);
        EndingEngine ee = new EndingEngine();
        ee.setInitialRanks(6, 300);
        EndingEngine.EndingType type = ee.evaluateEnding(player, List.of(player));

        // 只要不落入高压/崩盘即可：证明走的是 ratio 而非 900 绝对分值路径（1.0*maxTotal 必然触发 STABLE_UP）
        if (type != EndingEngine.EndingType.STABLE_UP) {
            throw new AssertionError("满分比例学生应进入 STABLE_UP（按 ratio 判定），实际=" + type);
        }
    }

    /** Test 7: classRank 真实排序 */
    private static void testClassRankRealSort() {
        Student a = new Student("A", true); a.setTotalScore(800);
        Student b = new Student("B", true); b.setTotalScore(700);
        Student c = new Student("C", true); c.setTotalScore(600);
        CompetitionRankingService.updateAll(List.of(a, b, c));

        if (a.getClassRank() != 1 || b.getClassRank() != 2 || c.getClassRank() != 3) {
            throw new AssertionError("classRank 未按 totalScore 真实排序：A=" + a.getClassRank()
                + ", B=" + b.getClassRank() + ", C=" + c.getClassRank());
        }
        if (a.getSchoolRank() <= 0 || a.getSchoolRank() > 600) {
            throw new AssertionError("schoolRank(估算) 越界: " + a.getSchoolRank());
        }
    }

    /** Test 8: 姓名不影响 rank（无 hash/random jitter，稳定 tie-break） */
    private static void testNameDoesNotAffectRank() {
        Student x = new Student("张三", true); x.setTotalScore(700);
        Student y = new Student("李四", true); y.setTotalScore(700);
        CompetitionRankingService.updateAll(List.of(x, y));
        int xr1 = x.getClassRank();
        int yr1 = y.getClassRank();
        // 稳定：重复排序结果一致（无 random jitter / name hash）
        CompetitionRankingService.updateAll(List.of(x, y));
        if (x.getClassRank() != xr1 || y.getClassRank() != yr1) {
            throw new AssertionError("rank 应稳定可复现，与姓名无关");
        }
        if (xr1 == 0 || yr1 == 0 || xr1 == yr1) {
            throw new AssertionError("同分应按稳定 tie-break 区分（不依赖姓名），x=" + xr1 + ", y=" + yr1);
        }
    }

    /** Test 9: 非考试周 official score 不变 → rank 不因 weeklyDelta 漂移 */
    private static void testNoRankDriftOnStableScore() {
        Student a = new Student("A", true); a.setTotalScore(800);
        Student b = new Student("B", true); b.setTotalScore(700);
        CompetitionRankingService.updateAll(List.of(a, b));
        int aRank1 = a.getClassRank();
        int bRank1 = b.getClassRank();

        // 只改变 weeklyDelta / trend，不动 totalScore
        a.setWeeklyDelta(999.0);
        b.setWeeklyDelta(-999.0);
        CompetitionRankingService.updateAll(List.of(a, b));

        if (a.getClassRank() != aRank1 || b.getClassRank() != bRank1) {
            throw new AssertionError("official score 未变时 rank 不应因 weeklyDelta 漂移");
        }
    }

    /** Test 10: Ending 使用最新 classRank / schoolRank */
    private static void testEndingUsesLatestRank() {
        Student player = new Student("P", true); player.setTotalScore(700);
        Student other = new Student("O", true); other.setTotalScore(500);
        CompetitionRankingService.updateAll(List.of(player, other));

        EndingEngine ee = new EndingEngine();
        ee.setInitialRanks(6, 300);
        EndingEngine.EndingType type = ee.evaluateEnding(player, List.of(player, other));
        String report = ee.generateEndingReport(player, type);

        String wantClass = "最终班排：第" + player.getClassRank() + "名";
        String wantSchool = "最终校排（估算）：第" + player.getSchoolRank() + "名";
        if (!report.contains(wantClass) || !report.contains(wantSchool)) {
            throw new AssertionError("Ending report 应使用最新 rank，缺少：" + wantClass + " / " + wantSchool);
        }
        if (player.getClassRank() <= 0 || player.getSchoolRank() <= 0) {
            throw new AssertionError("最终 rank 非法：class=" + player.getClassRank() + ", school=" + player.getSchoolRank());
        }
    }

    /** Test 11: 无 900 分制生产逻辑（EndingConfig 全为 0~1 比例） */
    private static void testNo900Production() {
        if (EndingConfig.EXCELLENT_RATIO >= 1 || EndingConfig.GOOD_RATIO >= 1
            || EndingConfig.COST_RATIO >= 1 || EndingConfig.RISK_RATIO >= 1) {
            throw new AssertionError("Ending 阈值必须基于比例(<1)，不应是 900 绝对分值");
        }
        // ranking 估算也必须 0~1 映射，不含绝对分数
        int est1 = CompetitionRankingService.computeEstimatedSchoolRank(1, 10);
        int est10 = CompetitionRankingService.computeEstimatedSchoolRank(10, 10);
        if (est1 >= est10) {
            throw new AssertionError("班级第一名估算校排应优于最后一名：" + est1 + " vs " + est10);
        }
    }

    /** Test 12: NPC plan 不再默认 G_GLPY */
    private static void testNoGLPYDefault() {
        Student npc = new Student("npc", false, NpcProfile.HIDDEN_WORKER);
        WeeklyPlan plan = NpcEngine.generateNpcPlan(npc, 1);
        if (plan.getGrowthNodeId() != null) {
            throw new AssertionError("NPC plan 不应默认 G_GLPY，实际=" + plan.getGrowthNodeId());
        }
    }

    // ==================== 工具 ====================

    private static ExamResult examWithTotal(int week, double total) {
        Map<Subject, Double> scores = buildScoresForTotal(total);
        return new ExamResult(week, scores, total, "C");
    }

    private static Map<Subject, Double> buildScoresForTotal(double total) {
        double maxTotal = ExamScoreRules.getMaxTotal();
        double ratio = maxTotal > 0 ? total / maxTotal : 0;
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject s : Subject.coreSubjects()) {
            scores.put(s, s.getMaxScore() * ratio);
        }
        return scores;
    }
}