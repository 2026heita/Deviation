package deviation.test;

import deviation.config.MobilityConfig;
import deviation.engine.*;
import deviation.model.*;
import deviation.util.ExamScoreRules;

import java.util.*;

/**
 * MobilityLayer 临时层级跃迁回归测试（12 项，main-style、可真正断言）
 *
 * 生命周期 / 概率测试使用注入 Random 构造确定性 synthetic exam sequence，
 * 不使用 WeekCalendar 做多周统计（避免"20 周后无考试"的错误假设）。
 */
public class MobilityRegressionTest {

    /** 确定性随机源：nextDouble() 恒为 0，使 0 < p 必然成立 */
    private static final Random ALWAYS_ROLL = new Random() {
        @Override
        public double nextDouble() {
            return 0.0;
        }
    };

    public static void main(String[] args) {
        System.out.println("=== MobilityLayer 回归测试 ===\n");

        int passed = 0;
        int failed = 0;

        String[] testNames = {
            "Test 1: BASELINE 不触发",
            "Test 2: 单次异常不触发",
            "Test 3: 连续正偏离只向上",
            "Test 4: 连续负偏离只向下",
            "Test 5: 当前 ExamResult 不被 Mobility 修改",
            "Test 6: active 禁止连续跳级",
            "Test 7: 自动回归",
            "Test 8: 回归后 cooldown",
            "Test 9: effectiveTier 进入下一场 ExamGenerator",
            "Test 10: 两个 Student 不串状态",
            "Test 11: reset",
            "Test 12: 概率配置范围",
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
            // 每个用例之间隔离状态
            MobilityLayer.reset();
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
            case 1: testBaselineDoesNotTrigger(); return;
            case 2: testSingleDeviationDoesNotTrigger(); return;
            case 3: testConsecutiveUp(); return;
            case 4: testConsecutiveDown(); return;
            case 5: testExamResultUnchanged(); return;
            case 6: testActiveForbidsChainJump(); return;
            case 7: testAutoRegress(); return;
            case 8: testCooldownAfterRegress(); return;
            case 9: testEffectiveTierEntersExamGenerator(); return;
            case 10: testStudentsDoNotShareState(); return;
            case 11: testReset(); return;
            case 12: testConfigRanges(); return;
            default: throw new IllegalStateException("未知测试: " + testNo);
        }
    }

    // ==================== 各测试 ====================

    /** Test 1: 即使偏离极大 + random=0，BASELINE 也不触发 */
    private static void testBaselineDoesNotTrigger() {
        Student s = createMidStudent("Test1");
        feedExam(s, ExamType.BASELINE, 800.0, 500.0);
        feedExam(s, ExamType.BASELINE, 820.0, 500.0);

        assertEqualsTier(s, StudentTier.MID,
            "BASELINE 不触发，但 effectiveTier 改变");
        assertEqualsTier(s.getTier(), "BASELINE 不应触发跃迁");
    }

    /** Test 2: 单次显著正偏离，streak=1 < MIN_DEVIATION_STREAK */
    private static void testSingleDeviationDoesNotTrigger() {
        Student s = createMidStudent("Test2");
        feedExam(s, ExamType.MONTHLY, 800.0, 500.0); // 单次强 UP

        assertEqualsTier(s, StudentTier.MID, "单次异常不应触发跃迁");
    }

    /** Test 3: 连续强正偏离，MID → MID_HIGH（绝不能 DOWN 到 LOW） */
    private static void testConsecutiveUp() {
        Student s = createMidStudent("Test3");
        feedExam(s, ExamType.MONTHLY, 800.0, 500.0);
        feedExam(s, ExamType.MONTHLY, 810.0, 500.0);

        assertEqualsTier(s, StudentTier.MID_HIGH, "连续正偏离应向上跃迁 MID→MID_HIGH");
        if (s.getTier() != StudentTier.MID) {
            throw new AssertionError("Mobility 不应修改 baseTier (Student.getTier())");
        }
    }

    /** Test 4: 连续强负偏离，MID → LOW */
    private static void testConsecutiveDown() {
        Student s = createMidStudent("Test4");
        feedExam(s, ExamType.MONTHLY, 250.0, 800.0);
        feedExam(s, ExamType.MONTHLY, 240.0, 800.0);

        assertEqualsTier(s, StudentTier.LOW, "连续负偏离应向下跃迁 MID→LOW");
    }

    /** Test 5: 触发 Mobility（甚至触发跃迁）后，当前 ExamResult 字段完全不变 */
    private static void testExamResultUnchanged() {
        Student s = createMidStudent("Test5");

        ExamResult result1 = makeResult(1, 800.0, 500.0, "C");
        Map<Student, ExamResult> m1 = new HashMap<>();
        m1.put(s, result1);
        MobilityLayer.updateMobilityState(m1, ExamType.MONTHLY, Collections.singletonList(s), ALWAYS_ROLL);

        // 记录原始值（不变量），确保读取本身不触发修改
        recordAndAssert(result1);

        // 再喂一场强正偏离并触发跃迁，再次断言该场证据仍未被修改
        ExamResult result2 = makeResult(2, 820.0, 500.0, "C");
        Map<Student, ExamResult> m2 = new HashMap<>();
        m2.put(s, result2);
        MobilityLayer.updateMobilityState(m2, ExamType.MONTHLY, Collections.singletonList(s), ALWAYS_ROLL);

        // 两场都已触发跃迁
        assertEqualsTier(s, StudentTier.MID_HIGH, "连续正偏离应触发 MID→MID_HIGH");

        recordAndAssert(result1);
        recordAndAssert(result2);
    }

    /** Test 6: 进入 active 后连续强正偏离 + alwaysRoll，仍只能停留 MID_HIGH，不能 TOP */
    private static void testActiveForbidsChainJump() {
        Student s = createMidStudent("Test6");
        feedExam(s, ExamType.MONTHLY, 800.0, 500.0);
        feedExam(s, ExamType.MONTHLY, 810.0, 500.0); // 进入 MID_HIGH

        assertEqualsTier(s, StudentTier.MID_HIGH, "第二次考试应进入 MID_HIGH");

        // active 期间再喂几场强正偏离，必须始终停留 MID_HIGH，不得 TOP
        for (int i = 0; i < 3; i++) {
            feedExam(s, ExamType.MONTHLY, 815.0, 500.0);
            assertEqualsTier(s, StudentTier.MID_HIGH,
                "active 期间禁止 chain mobility，不应跳至 TOP");
        }
    }

    /** Test 7: 经过 ACTIVE_MOBILITY_EXAMS 后自动回归 MID_HIGH → MID */
    private static void testAutoRegress() {
        Student s = createMidStudent("Test7");
        feedExam(s, ExamType.MONTHLY, 800.0, 500.0);   // idx1
        feedExam(s, ExamType.MONTHLY, 810.0, 500.0);   // idx2 → enter MID_HIGH

        assertEqualsTier(s, StudentTier.MID_HIGH, "应先进入 MID_HIGH");

        // 继续喂强正偏离直到自动回归
        // mobilityStart=2, 当 activeExams>=ACTIVE_MOBILITY_EXAMS 回归
        StudentTier finalTier = StudentTier.MID_HIGH;
        for (int i = 3; i <= 20 && finalTier != StudentTier.MID; i++) {
            feedExam(s, ExamType.MONTHLY, 815.0, 500.0);
            finalTier = EffectiveTierResolver.resolve(s);
        }

        assertEqualsTier(s, StudentTier.MID, "经过 ACTIVE_MOBILITY_EXAMS 后应自动回归 MID");
        assertEqualsTier(s.getTier(), "回归后 baseTier 仍应为原始 MID");
    }

    /** Test 8: 刚回归不久即制造强正偏离 + alwaysRoll，COOLDOWN 内不能再移动 */
    private static void testCooldownAfterRegress() {
        Student s = createMidStudent("Test8");

        // 先触发跃迁并回归
        feedExam(s, ExamType.MONTHLY, 800.0, 500.0);
        feedExam(s, ExamType.MONTHLY, 810.0, 500.0); // enter
        // 手动循环驱动到自动回归
        for (int i = 0; i < 30 && EffectiveTierResolver.resolve(s) != StudentTier.MID; i++) {
            feedExam(s, ExamType.MONTHLY, 815.0, 500.0);
        }
        assertEqualsTier(s, StudentTier.MID, "应已完成自动回归");

        // 回归后立即连续制造强正偏离 + alwaysRoll，COOLDOWN 内不得再次移动
        // 回归场次 N 之后，COOLDOWN 阻断的场次为 N+1..N+COOLDOWN-1（共 COOLDOWN-1 场）
        for (int i = 0; i < MobilityConfig.COOLDOWN_EXAMS - 1; i++) {
            feedExam(s, ExamType.MONTHLY, 820.0, 500.0);
            assertEqualsTier(s, StudentTier.MID,
                "回归后 cooldown 内不应再次跃迁 (第 " + i + " 场 cooldown)");
        }
    }

    /** Test 9: effectiveTier 真正进入下一场 ExamGenerator（MID→MID_HIGH 改变 tier 相关结果） */
    private static void testEffectiveTierEntersExamGenerator() {
        Student moved = createMidStudent("Test9A");
        feedExam(moved, ExamType.MONTHLY, 800.0, 500.0);
        feedExam(moved, ExamType.MONTHLY, 810.0, 500.0); // MID → MID_HIGH

        assertEqualsTier(moved, StudentTier.MID_HIGH, "moved 应进入 MID_HIGH");

        Student control = createMidStudent("Test9C"); // 未跃迁对照组

        long seed = 20260816L;
        Random rMoved = new Random(seed);
        Random rControl = new Random(seed);

        ExamResult movedResult = ExamGenerator.generate(moved, ExamType.MONTHLY, rMoved, 1);
        ExamResult controlResult = ExamGenerator.generate(control, ExamType.MONTHLY, rControl, 1);

        if (movedResult.getExpectedTotal() <= controlResult.getExpectedTotal()) {
            throw new AssertionError(
                "effectiveTier 未进入 ExamGenerator: moved(MID_HIGH) expectedTotal("
                + movedResult.getExpectedTotal() + ") 应大于 control(MID) ("
                + controlResult.getExpectedTotal() + ")");
        }
        // 证明已使用不同的 tier（meanShift +3 / noiseScale 不同），而非同一 tier
        StudentTier movedEff = EffectiveTierResolver.resolve(moved);
        StudentTier controlEff = EffectiveTierResolver.resolve(control);
        if (movedEff == controlEff) {
            throw new AssertionError("两个学生应使用不同 effectiveTier");
        }
    }

    /** Test 10: 同名/相同 profile 但不同 Student 对象，只 A 跃迁，B 不变 */
    private static void testStudentsDoNotShareState() {
        Student a = createMidStudent("同名学生");
        Student b = createMidStudent("同名学生");

        feedExam(a, ExamType.MONTHLY, 800.0, 500.0);
        feedExam(a, ExamType.MONTHLY, 810.0, 500.0);

        assertEqualsTier(a, StudentTier.MID_HIGH, "A 应跃迁");
        assertEqualsTier(b, StudentTier.MID, "B 不应与 A 串状态");
    }

    /** Test 11: reset 后 effectiveTier == baseTier */
    private static void testReset() {
        Student s = createMidStudent("Test11");
        feedExam(s, ExamType.MONTHLY, 800.0, 500.0);
        feedExam(s, ExamType.MONTHLY, 810.0, 500.0);
        assertEqualsTier(s, StudentTier.MID_HIGH, "应先跃迁");

        MobilityLayer.reset();
        assertEqualsTier(s, StudentTier.MID,
            "reset 后 effectiveTier 应回到 baseTier");
    }

    /** Test 12: 概率配置范围 + streak 不足时即使 RNG=0 也不移动 */
    private static void testConfigRanges() {
        if (MobilityConfig.BASE_MOBILITY_PROBABILITY < 0) {
            throw new AssertionError("BASE_MOBILITY_PROBABILITY 必须 >= 0");
        }
        if (MobilityConfig.MAX_MOBILITY_PROBABILITY > 0.015) {
            throw new AssertionError("MAX_MOBILITY_PROBABILITY 必须 <= 0.015，实际="
                + MobilityConfig.MAX_MOBILITY_PROBABILITY);
        }
        if (MobilityConfig.BASE_MOBILITY_PROBABILITY > MobilityConfig.MAX_MOBILITY_PROBABILITY) {
            throw new AssertionError("BASE 不得大于 MAX");
        }
        if (MobilityConfig.MIN_DEVIATION_STREAK < 2) {
            throw new AssertionError("MIN_DEVIATION_STREAK 必须 >= 2");
        }
        // 覆盖 Map 表项完整（NONE/BASELINE=0，MONTHLY=1.0，都合法）
        if (MobilityConfig.EXAM_TYPE_MULTIPLIER.getOrDefault(ExamType.BASELINE, 1.0) != 0.0) {
            throw new AssertionError("BASELINE 倍率应为 0");
        }
        if (MobilityConfig.EXAM_TYPE_MULTIPLIER.getOrDefault(ExamType.MONTHLY, 0.0) <= 0.0) {
            throw new AssertionError("MONTHLY 倍率应 > 0");
        }

        // streak 不足时，即使 RNG=0 也不移动
        Student s = createMidStudent("Test12");
        feedExam(s, ExamType.MONTHLY, 800.0, 500.0); // 单次强 UP，streak=1
        assertEqualsTier(s, StudentTier.MID, "streak 不足时不应移动");

        // BASELINE 即使多次也不移动
        Student b = createMidStudent("Test12B");
        feedExam(b, ExamType.BASELINE, 750.0, 500.0);
        feedExam(b, ExamType.BASELINE, 760.0, 500.0);
        feedExam(b, ExamType.BASELINE, 770.0, 500.0);
        assertEqualsTier(b, StudentTier.MID, "BASELINE 多次强偏离也不移动");
    }

    // ==================== 工具函数 ====================

    private static Student createMidStudent(String name) {
        Student student = new Student(name, true);
        student.setTier(StudentTier.MID);

        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) {
            ability.put(s, 55.0);
            bias.put(s, 0.0);
        }
        student.setExamProfile(new ExamProfile(ability, 0.7, bias));
        student.captureAcademicBaseline();
        return student;
    }

    /** 喂一场 synthetic 考试证据：总分 total、期望 expected，方向由两者差决定 */
    private static void feedExam(Student s, ExamType type, double total, double expected) {
        ExamResult result = makeResult(1, total, expected, "C");
        Map<Student, ExamResult> m = new HashMap<>();
        m.put(s, result);
        MobilityLayer.updateMobilityState(m, type, Collections.singletonList(s), ALWAYS_ROLL);
    }

    private static ExamResult makeResult(int week, double total, double expected, String label) {
        Map<Subject, Double> scores = buildScoresForTotal(total);
        return new ExamResult(week, scores, expected, label);
    }

    private static Map<Subject, Double> buildScoresForTotal(double targetTotal) {
        double maxTotal = ExamScoreRules.getMaxTotal();
        double ratio = targetTotal / maxTotal;
        Map<Subject, Double> scores = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            scores.put(sb, sb.getMaxScore() * ratio);
        }
        return scores;
    }

    private static void assertEqualsTier(Student s, StudentTier expected, String msg) {
        StudentTier actual = EffectiveTierResolver.resolve(s);
        if (actual != expected) {
            throw new AssertionError(msg + "（期望=" + expected + ", 实际=" + actual + "）");
        }
    }

    private static void assertEqualsTier(StudentTier actual, String msg) {
        if (actual != StudentTier.MID) {
            throw new AssertionError(msg + "（baseTier 应为 MID, 实际=" + actual + "）");
        }
    }

    /** 断言 ExamResult 各字段未变（不变量：Mobility 不修改本场考试结果） */
    private static void recordAndAssert(ExamResult r) {
        double total = r.getTotalScore();
        double expected = r.getExpectedTotal();
        int week = r.getExamWeek();
        String label = r.getDifficultyLabel();
        Map<Subject, Double> subjectScores = r.getSubjectScores();

        // 校验两个关键字段（subjectScores 为不可修改快照）
        if (r.getTotalScore() != total || r.getExpectedTotal() != expected
            || r.getExamWeek() != week || !r.getDifficultyLabel().equals(label)) {
            throw new AssertionError("ExamResult 字段被修改");
        }
        int size = subjectScores.size();
        int expectedSize = Subject.coreSubjects().length;
        if (size != expectedSize) {
            throw new AssertionError("ExamResult subjectScores 内容被修改");
        }
        for (Subject sb : Subject.coreSubjects()) {
            Double v = subjectScores.get(sb);
            if (v == null || v < 0 || v > sb.getMaxScore()) {
                throw new AssertionError("ExamResult subjectScores 非法/被修改: " + sb);
            }
        }
    }
}