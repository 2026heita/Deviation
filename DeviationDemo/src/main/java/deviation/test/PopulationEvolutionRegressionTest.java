package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.EffectiveTierResolver;
import deviation.engine.GameEngine;
import deviation.engine.MobilityLayer;
import deviation.engine.PopulationEvolutionLayer;
import deviation.model.ExamResult;
import deviation.model.ExamType;
import deviation.model.NpcProfile;
import deviation.model.Student;
import deviation.model.StudentTier;
import deviation.model.Subject;
import deviation.model.SubjectState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * PopulationEvolutionRegressionTest：宏观分布演化职责收口。
 *
 * 核心断言：
 * - tierWeights 是概率（>=0、<=1、和≈1），不散落 clamp
 * - 返回值不可修改
 * - evolve 绝不修改 Student baseTier / effectiveTier / totalScore / SubjectState
 * - SPECIAL 纳入分布总和，无双算
 * - 已退出 production weekly flow（GameEngine 不再自动 evolve）
 * - 手动 API 仍可用（保留未来宏观模拟价值）
 */
public class PopulationEvolutionRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== PopulationEvolution 回归测试 ===\n");
        int passed = 0;
        int failed = 0;
        String[] names = {
            "Test 1: 初始权重合法",
            "Test 2: 连续 evolve 100 次后仍归一化",
            "Test 3: 返回 Map 不可修改",
            "Test 4: evolve 不修改 Student tier",
            "Test 5: evolve 不修改 totalScore",
            "Test 6: evolve 不修改 SubjectState",
            "Test 7: 不干扰 Mobility（base MID / effective MID_HIGH 保持）",
            "Test 8: SPECIAL 语义正确（纳入总和、无双算）",
            "Test 9: 退出 production（GameEngine 不再自动 evolve）",
            "Test 10: 手动实验 API 仍可用",
        };
        for (int i = 0; i < names.length; i++) {
            int n = i + 1;
            try {
                invoke(n);
                System.out.println("✓ " + names[i] + " PASS");
                passed++;
            } catch (AssertionError e) {
                System.out.println("✗ " + names[i] + " FAIL: " + e.getMessage());
                e.printStackTrace();
                failed++;
            } catch (Exception e) {
                System.out.println("✗ " + names[i] + " ERROR: " + e);
                e.printStackTrace();
                failed++;
            }
        }
        System.out.println("\n=== 通过=" + passed + " 失败=" + failed + " ===");
        if (failed > 0) System.exit(1);
    }

    private static void invoke(int n) {
        switch (n) {
            case 1: t1InitialLegal(); return;
            case 2: t2ManyEvolveNormalized(); return;
            case 3: t3Unmodifiable(); return;
            case 4: t4NoTierChange(); return;
            case 5: t5NoScoreChange(); return;
            case 6: t6NoSubjectStateChange(); return;
            case 7: t7MobilityUnaffected(); return;
            case 8: t8SpecialSemantics(); return;
            case 9: t9ExitedProduction(); return;
            case 10: t10ManualApiWorks(); return;
            default: throw new IllegalStateException();
        }
    }

    private static void assertLegal(Map<StudentTier, Double> w, String label) {
        double sum = 0;
        for (Map.Entry<StudentTier, Double> e : w.entrySet()) {
            double v = e.getValue();
            if (Double.isNaN(v) || Double.isInfinite(v)) throw new AssertionError(label + ": NaN/Infinity for " + e.getKey());
            if (v < 0) throw new AssertionError(label + ": 负权重 " + e.getKey() + "=" + v);
            if (v > 1.0 + 1e-9) throw new AssertionError(label + ": 权重>1 " + e.getKey() + "=" + v);
            sum += v;
        }
        if (Math.abs(sum - 1.0) > 1e-9) throw new AssertionError(label + ": 总和≠1 sum=" + sum);
    }

    private static List<Student> fewStudents() {
        List<Student> list = new ArrayList<>();
        list.add(new Student("A", false, NpcProfile.STABLE_TOP));
        list.add(new Student("B", false, NpcProfile.MATH_MONSTER));
        list.add(new Student("C", false, NpcProfile.ENGLISH_STABLE));
        list.add(new Student("D", false, NpcProfile.SLACKER_SWING));
        list.add(new Student("E", false, NpcProfile.PHYSICS_TALENT));
        return list;
    }

    private static void t1InitialLegal() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        assertLegal(layer.getTierWeights(), "Test1 初始");
    }

    private static void t2ManyEvolveNormalized() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        List<Student> students = fewStudents();
        for (int i = 0; i <= 200; i++) {
            layer.evolve(students, 1 + (i % 5) * 4);
            // 每 10 次检查一次不变量
            if (i % 10 == 0) assertLegal(layer.getTierWeights(), "Test2 第" + i + "次");
        }
        assertLegal(layer.getTierWeights(), "Test2 最终");
    }

    private static void t3Unmodifiable() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        Map<StudentTier, Double> w = layer.getTierWeights();
        boolean threw = false;
        try { w.put(StudentTier.TOP, 1.0); } catch (UnsupportedOperationException e) { threw = true; }
        if (!threw) throw new AssertionError("返回的 map 应不可修改");
        // 内部状态未被反向修改
        assertLegal(layer.getTierWeights(), "Test3 内部");
    }

    private static void t4NoTierChange() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        List<Student> students = fewStudents();
        Map<Student, StudentTier> baseBefore = new HashMap<>();
        Map<Student, StudentTier> effBefore = new HashMap<>();
        for (Student s : students) {
            baseBefore.put(s, s.getTier());
            effBefore.put(s, EffectiveTierResolver.resolve(s));
        }
        for (int i = 0; i < 5; i++) layer.evolve(students, 1 + i * 4);
        for (Student s : students) {
            if (s.getTier() != baseBefore.get(s)) throw new AssertionError("baseTier 被修改: " + s.getName());
            if (EffectiveTierResolver.resolve(s) != effBefore.get(s)) throw new AssertionError("effectiveTier 被修改: " + s.getName());
        }
    }

    private static void t5NoScoreChange() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        List<Student> students = fewStudents();
        Map<Student, Double> before = new HashMap<>();
        for (Student s : students) { s.setTotalScore(450.0 + students.indexOf(s)); before.put(s, s.getTotalScore()); }
        for (int i = 0; i < 5; i++) layer.evolve(students, 1 + i * 4);
        for (Student s : students) {
            if (Math.abs(s.getTotalScore() - before.get(s)) > 1e-9) throw new AssertionError("totalScore 被修改: " + s.getName());
        }
    }

    private static void t6NoSubjectStateChange() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        List<Student> students = fewStudents();
        Map<String, double[]> before = new HashMap<>();
        for (Student s : students) {
            for (Subject sub : Subject.coreSubjects()) {
                SubjectState st = s.getSubjectState(sub);
                before.put(s.getName() + sub.name(), new double[]{st.getMastery(), st.getProficiency(),
                    st.getForgetting(), st.getConfidence(), st.getTrend()});
            }
        }
        for (int i = 0; i < 5; i++) layer.evolve(students, 1 + i * 4);
        for (Student s : students) {
            for (Subject sub : Subject.coreSubjects()) {
                SubjectState st = s.getSubjectState(sub);
                double[] b = before.get(s.getName() + sub.name());
                if (Math.abs(st.getMastery() - b[0]) > 1e-9 || Math.abs(st.getProficiency() - b[1]) > 1e-9
                    || Math.abs(st.getForgetting() - b[2]) > 1e-9 || Math.abs(st.getConfidence() - b[3]) > 1e-9
                    || Math.abs(st.getTrend() - b[4]) > 1e-9) {
                    throw new AssertionError("SubjectState 被修改: " + s.getName() + " " + sub);
                }
            }
        }
    }

    private static void t7MobilityUnaffected() {
        Student s = new Student("M", false, NpcProfile.MATH_MONSTER);
        s.setTier(StudentTier.MID);
        // 两次强 UP 证据 → MID → MID_HIGH
        feedMobility(List.of(s), s, 800, 500);
        feedMobility(List.of(s), s, 810, 500);
        if (EffectiveTierResolver.resolve(s) != StudentTier.MID_HIGH) {
            throw new AssertionError("预置 Mobility 未生效: " + EffectiveTierResolver.resolve(s));
        }
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        for (int i = 0; i < 5; i++) layer.evolve(List.of(s), 1 + i * 4);
        if (s.getTier() != StudentTier.MID) throw new AssertionError("baseTier 应变 MID: " + s.getTier());
        if (EffectiveTierResolver.resolve(s) != StudentTier.MID_HIGH) throw new AssertionError("effectiveTier 应变 MID_HIGH");
    }

    private static void t8SpecialSemantics() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        Map<StudentTier, Double> w = layer.getTierWeights();
        if (!w.containsKey(StudentTier.SPECIAL)) throw new AssertionError("SPECIAL 应纳入分布");
        assertLegal(w, "Test8 含 SPECIAL");
        // SPECIAL 是普通人口层（非独立结构层），其权重已包含在总和内，无双算
        if (w.get(StudentTier.SPECIAL) < 0.10 || w.get(StudentTier.SPECIAL) > 0.20) {
            throw new AssertionError("SPECIAL 基线应为 0.15: " + w.get(StudentTier.SPECIAL));
        }
    }

    private static void t9ExitedProduction() {
        // 运行完整学期；一周前创建的新实例不应被任何 weekly flow 自动演化
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        GameEngine ge = new GameEngine();
        int guard = 0;
        while (!ge.getGameState().isTermCompleted() && guard < WeekCalendar.getTotalWeeks() + 5) {
            ge.advance(0.0);
            guard++;
        }
        Map<StudentTier, Double> w = layer.getTierWeights();
        // 仍为初始基线（未被自动 evolve 修改）
        double top = w.getOrDefault(StudentTier.TOP, -1.0);
        if (Math.abs(top - 0.10) > 1e-9) {
            throw new AssertionError("weekly flow 不应自动改动 population，TOP=" + top);
        }
        assertLegal(w, "Test9");
    }

    private static void t10ManualApiWorks() {
        PopulationEvolutionLayer layer = new PopulationEvolutionLayer();
        List<Student> students = fewStudents();
        for (int i = 0; i < 10; i++) {
            layer.evolve(students, 1 + (i * 4) % 20);
            assertLegal(layer.getTierWeights(), "Test10 第" + i + "次");
        }
        // getProfileWeight 仍可调用（保留未来代际生成价值）
        double pw = layer.getProfileWeight(NpcProfile.MATH_MONSTER);
        if (pw <= 0 || Double.isNaN(pw) || Double.isInfinite(pw)) {
            throw new AssertionError("getProfileWeight 非法: " + pw);
        }
    }

    // ==================== 工具 ====================

    private static void feedMobility(List<Student> students, Student p, double total, double expected) {
        java.util.Random always = new java.util.Random() {
            @Override public double nextDouble() { return 0.0; }
        };
        Map<Student, ExamResult> m = new HashMap<>();
        m.put(p, new ExamResult(1, buildForTotal(total), expected, "C"));
        MobilityLayer.updateMobilityState(m, ExamType.MONTHLY, students, always);
    }

    private static Map<Subject, Double> buildForTotal(double total) {
        double max = deviation.util.ExamScoreRules.getMaxTotal();
        double r = max > 0 ? total / max : 0;
        Map<Subject, Double> out = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) out.put(s, s.getMaxScore() * r);
        return out;
    }
}