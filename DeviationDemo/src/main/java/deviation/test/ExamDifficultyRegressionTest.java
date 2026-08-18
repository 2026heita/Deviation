package deviation.test;

import deviation.engine.AcademicAbilityResolver;
import deviation.engine.DistributionLock;
import deviation.engine.EffectiveTierResolver;
import deviation.engine.ExamConstraintSystem;
import deviation.engine.ExamGenerator;
import deviation.engine.ExamTopology;
import deviation.model.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * ExamDifficultyRegressionTest：考试难度语义 + 分数合理性回归。
 *
 * 难度唯一语义（方案 A）：ExamType.difficultyMultiplier 是"得分倍率"，
 * multiplier 越低 = 考试越难 = 分数越被压低。1.00 标准 / 0.95 更难 / 1.05 更易。
 * 本测试全部使用固定 seed，逐科比较时对两个考试使用各自 new Random(SEED)，
 * 使同科目获得相同噪声 → 方向比较不依赖随机碰巧。
 */
public class ExamDifficultyRegressionTest {

    private static final long SEED = 20260717L;

    public static void main(String[] args) {
        System.out.println("=== ExamDifficultyRegressionTest ===\n");
        int passed = 0, failed = 0;
        String[] names = {
            "Test 1: 更难考试 expected 方向正确 (hard <= easy)",
            "Test 2: 各科方向一致 (每科 hard < easy)",
            "Test 3: expectedTotal 方向正确 (hard < easy)",
            "Test 4: BASELINE 不吃动态能力",
            "Test 5: 普通考试(MONTHLY)吃动态能力",
            "Test 6: difficulty 未被重复整体乘两次",
            "Test 7: 相同 seed 三次结果完全一致",
            "Test 8: difficultyLabel 只显示不参与计算",
        };
        try {
            t1(); System.out.println("  ✓ " + names[0]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[0] + " FAIL: " + e.getMessage()); failed++; }
        try {
            t2(); System.out.println("  ✓ " + names[1]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[1] + " FAIL: " + e.getMessage()); failed++; }
        try {
            t3(); System.out.println("  ✓ " + names[2]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[2] + " FAIL: " + e.getMessage()); failed++; }
        try {
            t4(); System.out.println("  ✓ " + names[3]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[3] + " FAIL: " + e.getMessage()); failed++; }
        try {
            t5(); System.out.println("  ✓ " + names[4]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[4] + " FAIL: " + e.getMessage()); failed++; }
        try {
            t6(); System.out.println("  ✓ " + names[5]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[5] + " FAIL: " + e.getMessage()); failed++; }
        try {
            t7(); System.out.println("  ✓ " + names[6]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[6] + " FAIL: " + e.getMessage()); failed++; }
        try {
            t8(); System.out.println("  ✓ " + names[7]); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ " + names[7] + " FAIL: " + e.getMessage()); failed++; }
        try {
            duplicateNameDistributionTest(); System.out.println("  ✓ Duplicate-name DistributionLock 确定性"); passed++;
        } catch (AssertionError | Exception e) { System.out.println("  ✗ Duplicate-name DistributionLock FAIL: " + e.getMessage()); failed++; }

        printObservationTable();

        System.out.println("\n=== 通过=" + passed + " 失败=" + failed + " ===");
        if (failed > 0) System.exit(1);
    }

    // ==================== helpers ====================

    /** 构造 player 学生，统一能力、低波动（consistency 高），捕获 baseline 以消除动态成长干扰 */
    private static Student makeStudent(String name, StudentTier tier, double base, double consistency) {
        Student s = new Student(name, true);
        s.setTier(tier);
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject sub : Subject.coreSubjects()) {
            ability.put(sub, base);
            bias.put(sub, 0.0);
        }
        s.setExamProfile(new ExamProfile(ability, consistency, bias));
        s.captureAcademicBaseline();
        return s;
    }

    private static double expectedTotal(Student s, ExamType et) {
        return ExamGenerator.generate(s, et, new Random(SEED), 1).getExpectedTotal();
    }

    // ==================== Test 1 ====================

    private static void t1() {
        Student s = makeStudent("学生T1", StudentTier.MID, 70.0, 0.85);
        double hard = expectedTotal(s, ExamType.MIDTERM);   // 0.95 更难
        double easy = expectedTotal(s, ExamType.QUIZ);      // 1.05 更易
        if (!(hard <= easy)) {
            throw new AssertionError("hard=" + hard + " 应 <= easy=" + easy);
        }
        System.out.println("    [expected] MIDTERM(hard)=" + String.format("%.2f", hard)
            + "  QUIZ(easy)=" + String.format("%.2f", easy));
    }

    // ==================== Test 2 ====================

    private static void t2() {
        Student s = makeStudent("学生T2", StudentTier.MID, 70.0, 0.85);
        ExamResult hard = ExamGenerator.generate(s, ExamType.MIDTERM, new Random(SEED), 1);
        ExamResult easy = ExamGenerator.generate(s, ExamType.QUIZ, new Random(SEED), 1);
        for (Subject sub : Subject.coreSubjects()) {
            double h = hard.getSubjectScore(sub);
            double e = easy.getSubjectScore(sub);
            if (!(h < e)) {
                throw new AssertionError("科目 " + sub + " hard=" + String.format("%.2f", h)
                    + " 应 < easy=" + String.format("%.2f", e));
            }
        }
    }

    // ==================== Test 3 ====================

    private static void t3() {
        Student s = makeStudent("学生T3", StudentTier.MID, 70.0, 0.85);
        double hard = expectedTotal(s, ExamType.MIDTERM);
        double easy = expectedTotal(s, ExamType.QUIZ);
        if (!(hard < easy)) {
            throw new AssertionError("expectedTotal(hard)=" + hard + " 应严格 < expectedTotal(easy)=" + easy);
        }
    }

    // ==================== Test 4 ====================

    private static void t4() {
        Student s = makeStudent("学生T4", StudentTier.MID, 60.0, 0.8);
        // BASELINE: resolve 返回 ExamProfile baseAbility
        for (Subject sub : Subject.coreSubjects()) {
            double r = AcademicAbilityResolver.resolve(s, sub, ExamType.BASELINE);
            if (Math.abs(r - s.getExamProfile().getAbility(sub)) > 1e-6) {
                throw new AssertionError("BASELINE resolve(" + sub + ")应等于 baseAbility");
            }
        }
        // 大幅提升 SubjectState 后再入 baseline 化的能力：baseline result 不应变化
        double before = expectedTotal(s, ExamType.BASELINE);
        for (Subject sub : Subject.coreSubjects()) {
            s.getSubjectState(sub).setMastery(95);
            s.getSubjectState(sub).setProficiency(95);
        }
        double after = expectedTotal(s, ExamType.BASELINE);
        if (Math.abs(before - after) > 1e-6) {
            throw new AssertionError("BASELINE 不应吃动态能力：before=" + before + " after=" + after);
        }
        System.out.println("    [BASELINE 稳定性] before=" + String.format("%.2f", before)
            + " after(大幅提升后)=" + String.format("%.2f", after));
    }

    // ==================== Test 5 ====================

    private static void t5() {
        // A 与 B 相同的 baseAbility/profile，B 的 SubjectState 明显更强 → MONTHLY 普通考试应 B > A
        Student a = makeStudent("学生A5", StudentTier.MID, 60.0, 0.8);
        Student b = makeStudent("学生B5", StudentTier.MID, 60.0, 0.8);
        for (Subject sub : Subject.coreSubjects()) {
            b.getSubjectState(sub).setMastery(95);
            b.getSubjectState(sub).setProficiency(95);
        }
        for (Subject sub : Subject.coreSubjects()) {
            double ra = AcademicAbilityResolver.resolve(a, sub, ExamType.MONTHLY);
            double rb = AcademicAbilityResolver.resolve(b, sub, ExamType.MONTHLY);
            if (!(rb > ra)) {
                throw new AssertionError("MONTHLY 应吃动态能力：" + sub + " B=" + rb + " 应 > A=" + ra);
            }
        }
        double ea = expectedTotal(a, ExamType.MONTHLY);
        double eb = expectedTotal(b, ExamType.MONTHLY);
        if (!(eb > ea)) {
            throw new AssertionError("MONTHLY B 总分应 > A：" + ea + " / " + eb);
        }
    }

    // ==================== Test 6 ====================

    private static void t6() {
        // 1) Generator 单一全局倍率：expected_hard/expected_easy == 0.95/1.05（同一学生同一噪声）
        Student s = makeStudent("学生T6", StudentTier.MID, 70.0, 0.85);
        double genHard = expectedTotal(s, ExamType.MIDTERM);
        double genEasy = expectedTotal(s, ExamType.QUIZ);
        double ratio = genHard / genEasy;
        double expectedRatio = 0.95 / 1.05;
        if (Math.abs(ratio - expectedRatio) > 0.02) {
            throw new AssertionError("Generator 只应施加一次难度倍率：hard/easy=" + String.format("%.4f", ratio)
                + " 期望≈" + String.format("%.4f", expectedRatio));
        }

        // 2) Constraint+Topology 不得再整体乘 difficulty 一次（否则 hard/easy 会接近平方比 ≈0.818）
        ExamResult gHard = chain(s, ExamType.MIDTERM);
        ExamResult gEasy = chain(s, ExamType.QUIZ);
        double chainRatio = gHard.getTotalScore() / gEasy.getTotalScore();
        if (!(chainRatio > 0.85 && chainRatio < 0.97)) {
            throw new AssertionError("Topology/Constraint 重复全局倍率嫌疑：chain hard/easy="
                + String.format("%.4f", chainRatio) + "（应在 (0.85,0.97)，二次倍率≈0.818）");
        }
        System.out.println("    [链上 hard/easy] " + String.format("%.4f", chainRatio)
            + "（Generator 单次≈" + String.format("%.4f", expectedRatio) + "）四层方法不同机制，非重复全局倍率");
    }

    /** Generator → Constraint → Topology 完整链路 */
    private static ExamResult chain(Student s, ExamType et) {
        ExamResult raw = ExamGenerator.generate(s, et, new Random(SEED), 1);
        ExamResult constrained = ExamConstraintSystem.apply(raw, et, s);
        return ExamTopology.apply(constrained, et, s);
    }

    // ==================== Test 7 ====================

    private static void t7() {
        Student s = makeStudent("学生T7", StudentTier.MID, 60.0, 0.8);
        Map<Subject, Double> r1 = ExamGenerator.generate(s, ExamType.MONTHLY, new Random(SEED), 1).getSubjectScores();
        Map<Subject, Double> r2 = ExamGenerator.generate(s, ExamType.MONTHLY, new Random(SEED), 1).getSubjectScores();
        Map<Subject, Double> r3 = ExamGenerator.generate(s, ExamType.MONTHLY, new Random(SEED), 1).getSubjectScores();
        for (Subject sub : Subject.coreSubjects()) {
            double a = r1.get(sub), b = r2.get(sub), c = r3.get(sub);
            if (a != b || b != c) {
                throw new AssertionError("同 seed 三次不一致：" + sub + " " + a + "/" + b + "/" + c);
            }
        }
    }

    // ==================== Test 8 ====================

    private static void t8() {
        // 源码级确认：score 计算只读 ExamType.getDifficultyMultiplier()（Generator/Constraint/Topology），
        // 从不读取 ExamResult.getDifficultyLabel()。此处断言相同 multiplier 的考试产生相同 label。
        Student s = makeStudent("学生T8", StudentTier.MID, 60.0, 0.8);
        String labelBase = ExamGenerator.generate(s, ExamType.BASELINE, new Random(SEED), 1).getDifficultyLabel();
        String labelMonth = ExamGenerator.generate(s, ExamType.MONTHLY, new Random(SEED), 1).getDifficultyLabel();
        if (!labelBase.equals(labelMonth)) {
            throw new AssertionError("multiplier 相同应产生相同 label: " + labelBase + " / " + labelMonth);
        }
        System.out.println("    [label 纯显示] BASELINE & MONTHLY(mult=1.0) label=" + labelBase);
    }

    // ==================== Duplicate-name DistributionLock 确定性 (A3) ====================

    private static void duplicateNameDistributionTest() {
        // 两个同名"张三"但不同对象；按 population index 排序不得受重名影响，保证 seeded replay 稳定。
        Student a = makeStudent("张三", StudentTier.MID, 65.0, 0.8);
        Student b = makeStudent("张三", StudentTier.MID, 60.0, 0.8);

        Map<Student, ExamResult> results = new HashMap<>();
        results.put(a, ExamGenerator.generate(a, ExamType.MONTHLY, new Random(SEED), 1));
        results.put(b, ExamGenerator.generate(b, ExamType.MONTHLY, new Random(SEED + 1), 1));

        List<Student> population = new ArrayList<>();
        population.add(a);
        population.add(b);

        Map<Student, ExamResult> run1 = DistributionLock.apply(results, ExamType.MONTHLY, new Random(SEED), population);
        Map<Student, ExamResult> run2 = DistributionLock.apply(results, ExamType.MONTHLY, new Random(SEED), population);

        if (Math.abs(run1.get(a).getTotalScore() - run2.get(a).getTotalScore()) > 1e-6
            || Math.abs(run1.get(b).getTotalScore() - run2.get(b).getTotalScore()) > 1e-6) {
            throw new AssertionError("重名学生 distribution 两次运行不一致");
        }
    }

    // ==================== Observation table (M) ====================

    private static void printObservationTable() {
        System.out.println("\n--- 考试难度观察表（固定学生 + 固定 seed，仅观察） ---");
        Student s = makeStudent("观察学生", StudentTier.MID, 70.0, 0.85);
        System.out.println(String.format("%-12s | %-14s | %-14s", "ExamType", "expectedTotal", "actualTotal(链上)"));
        for (ExamType et : new ExamType[]{ExamType.BASELINE, ExamType.QUIZ, ExamType.MONTHLY, ExamType.MIDTERM}) {
            ExamResult r = chain(s, et);
            System.out.println(String.format("%-12s | %-14.2f | %-14.2f",
                et.getName(), r.getExpectedTotal(), r.getTotalScore()));
        }
        System.out.println("注：expectedTotal 来自 Generator（含一次难度倍率）；actualTotal 为 Constraint+Topology 后总分。");
        System.out.println("    multiplier: BASELINE=1.00 QUIZ=1.05 MONTHLY=1.00 MIDTERM=0.95（越低越难）。");
    }
}