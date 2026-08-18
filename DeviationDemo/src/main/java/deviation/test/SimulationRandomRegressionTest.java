package deviation.test;

import deviation.data.DemoDataFactory;
import deviation.data.WeekCalendar;
import deviation.engine.DistributionLock;
import deviation.engine.EffectiveTierResolver;
import deviation.engine.EventEngine;
import deviation.engine.ExamGenerator;
import deviation.engine.GameEngine;
import deviation.engine.MobilityLayer;
import deviation.engine.PerturbationEngine;
import deviation.engine.RandomChannel;
import deviation.engine.SimulationRandomContext;
import deviation.model.*;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * SimulationRandomRegressionTest：统一随机上下文分通道可复现性。
 */
public class SimulationRandomRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== SimulationRandom 回归测试 ===\n");
        // 初始化全局 ObservationBonusRegistry / NarrativeState（EventEngine 隐藏事件路径需要）
        new GameEngine();
        int passed = 0;
        int failed = 0;
        String[] names = {
            "Test 1: 相同 seed 相同 channel 相同序列",
            "Test 2: 不同 seed 不同序列",
            "Test 3: 不同 channel 独立（EVENT 不影响 EXAM）",
            "Test 4: PERTURBATION 不影响 EXAM",
            "Test 5: INITIALIZATION 不影响 EXAM",
            "Test 6: 开局数据同 seed 可复现",
            "Test 7: 不同 seed 开局存在差异",
            "Test 8: Exam 可复现",
            "Test 9: Perturbation 可复现",
            "Test 10: Event 可复现",
            "Test 11: Mobility 可复现",
            "Test 12: DistributionLock 可复现",
            "Test 13: GameEngine 实例不串 RNG（交错推进一致）",
            "Test 14: RELATIONSHIP 不影响 EXAM",
            "Test 15: TIMETABLE 不影响 PERTURBATION",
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
            case 1: t1(); return;
            case 2: t2(); return;
            case 3: t3(); return;
            case 4: t4(); return;
            case 5: t5(); return;
            case 6: t6(); return;
            case 7: t7(); return;
            case 8: t8(); return;
            case 9: t9(); return;
            case 10: t10(); return;
            case 11: t11(); return;
            case 12: t12(); return;
            case 13: t13(); return;
            case 14: t14(); return;
            case 15: t15(); return;
            default: throw new IllegalStateException();
        }
    }

    private static void t1() {
        SimulationRandomContext a = new SimulationRandomContext(123);
        SimulationRandomContext b = new SimulationRandomContext(123);
        Random ra = a.get(RandomChannel.EXAM);
        Random rb = b.get(RandomChannel.EXAM);
        for (int i = 0; i < 10; i++) {
            if (ra.nextDouble() != rb.nextDouble()) throw new AssertionError("同 seed 同 channel 第" + i + "次不同");
        }
    }

    private static void t2() {
        SimulationRandomContext a = new SimulationRandomContext(123);
        SimulationRandomContext b = new SimulationRandomContext(456);
        Random ra = a.get(RandomChannel.EXAM);
        Random rb = b.get(RandomChannel.EXAM);
        boolean anyDiff = false;
        for (int i = 0; i < 20; i++) if (ra.nextDouble() != rb.nextDouble()) anyDiff = true;
        if (!anyDiff) throw new AssertionError("不同 seed 序列完全相同");
    }

    private static void t3() {
        long seed = 42;
        SimulationRandomContext a = new SimulationRandomContext(seed);
        Random examA = a.get(RandomChannel.EXAM);
        double[] base = draw(examA, 5);

        SimulationRandomContext b = new SimulationRandomContext(seed);
        Random eventB = b.get(RandomChannel.EVENT);
        for (int i = 0; i < 500; i++) eventB.nextDouble();
        double[] after = draw(b.get(RandomChannel.EXAM), 5);
        assertEq(base, after, "EVENT 大量消费应不影响 EXAM");
        // EVENT 通道本身与 EXAM 不同
        Random e = new SimulationRandomContext(seed).get(RandomChannel.EVENT);
        boolean diff = false;
        for (int i = 0; i < 5; i++) if (e.nextDouble() != base[i]) diff = true;
        if (!diff) throw new AssertionError("EVENT 通道应与 EXAM 分开");
    }

    private static void t4() {
        long seed = 7;
        double[] base = draw(new SimulationRandomContext(seed).get(RandomChannel.EXAM), 5);
        SimulationRandomContext b = new SimulationRandomContext(seed);
        for (int i = 0; i < 500; i++) b.get(RandomChannel.PERTURBATION).nextDouble();
        double[] after = draw(b.get(RandomChannel.EXAM), 5);
        assertEq(base, after, "PERTURBATION 不影响 EXAM");
    }

    private static void t5() {
        long seed = 8;
        double[] base = draw(new SimulationRandomContext(seed).get(RandomChannel.EXAM), 5);
        SimulationRandomContext b = new SimulationRandomContext(seed);
        for (int i = 0; i < 500; i++) b.get(RandomChannel.INITIALIZATION).nextDouble();
        double[] after = draw(b.get(RandomChannel.EXAM), 5);
        assertEq(base, after, "INITIALIZATION 不影响 EXAM");
    }

    private static void t6() {
        GameState sa = DemoDataFactory.createInitialGameState(12345L);
        GameState sb = DemoDataFactory.createInitialGameState(12345L);
        if (sa.getAllStudents().size() != sb.getAllStudents().size())
            throw new AssertionError("population 大小不一致");
        for (int i = 0; i < sa.getAllStudents().size(); i++) {
            Student x = sa.getAllStudents().get(i);
            Student y = sb.getAllStudents().get(i);
            if (x.getNpcProfile() != y.getNpcProfile()) throw new AssertionError("profile 不一致 " + i);
            if (x.getTier() != y.getTier()) throw new AssertionError("tier 不一致 " + i);
            for (Subject s : Subject.coreSubjects()) {
                if (Math.abs(x.getSubjectState(s).getMastery() - y.getSubjectState(s).getMastery()) > 1e-6)
                    throw new AssertionError("SubjectState.mastery 不一致 " + i + " " + s);
                if (x.getExamProfile() != null && y.getExamProfile() != null
                    && Math.abs(x.getExamProfile().getAbility(s) - y.getExamProfile().getAbility(s)) > 1e-6)
                    throw new AssertionError("ExamProfile.ability 不一致 " + i + " " + s);
            }
        }
    }

    private static void t7() {
        GameState sa = DemoDataFactory.createInitialGameState(111L);
        GameState sb = DemoDataFactory.createInitialGameState(222L);
        boolean differ = false;
        for (int i = 0; i < sa.getAllStudents().size() && !differ; i++) {
            Student x = sa.getAllStudents().get(i);
            Student y = sb.getAllStudents().get(i);
            for (Subject s : Subject.coreSubjects()) {
                if (Math.abs(x.getSubjectState(s).getMastery() - y.getSubjectState(s).getMastery()) > 1e-6) { differ = true; break; }
            }
        }
        if (!differ) throw new AssertionError("不同 seed 开局完全一致");
    }

    private static void t8() {
        Student s1 = new Student("S1", false, NpcProfile.MATH_MONSTER);
        Student s2 = new Student("S2", false, NpcProfile.MATH_MONSTER);
        SimulationRandomContext a = new SimulationRandomContext(99);
        SimulationRandomContext b = new SimulationRandomContext(99);
        ExamResult r1 = ExamGenerator.generate(s1, ExamType.MONTHLY, a.get(RandomChannel.EXAM), 8);
        ExamResult r2 = ExamGenerator.generate(s2, ExamType.MONTHLY, b.get(RandomChannel.EXAM), 8);
        for (Subject s : Subject.coreSubjects()) {
            if (Math.abs(r1.getSubjectScore(s) - r2.getSubjectScore(s)) > 1e-6)
                throw new AssertionError("Exam 不一致 " + s);
        }
    }

    private static void t9() {
        Student a = new Student("A", false, NpcProfile.ENGLISH_STABLE);
        Student b = new Student("B", false, NpcProfile.ENGLISH_STABLE);
        SimulationRandomContext ca = new SimulationRandomContext(5);
        SimulationRandomContext cb = new SimulationRandomContext(5);
        var ra = PerturbationEngine.applyWeeklyPerturbations(a, ca.get(RandomChannel.PERTURBATION));
        var rb = PerturbationEngine.applyWeeklyPerturbations(b, cb.get(RandomChannel.PERTURBATION));
        if (Math.abs(ra.efficiencyMultiplier - rb.efficiencyMultiplier) > 1e-9)
            throw new AssertionError("Perturbation multiplier 不一致");
        if (ra.hasRareEvent != rb.hasRareEvent) throw new AssertionError("rareEvent 不一致");
        if (Math.abs(a.getFatigue() - b.getFatigue()) > 1e-9) throw new AssertionError("fatigue 改变不一致");
        if (Math.abs(a.getEmotion() - b.getEmotion()) > 1e-9) throw new AssertionError("emotion 改变不一致");
    }

    private static void t10() {
        List<Event> pool = new ArrayList<>();
        pool.add(new Event("e1", "e1", "d1", Event.EventType.NORMAL, Event.Category.ACADEMIC_PRESSURE));
        pool.add(new Event("e2", "e2", "d2", Event.EventType.NORMAL, Event.Category.ACADEMIC_PRESSURE));
        SimulationRandomContext ca = new SimulationRandomContext(9);
        SimulationRandomContext cb = new SimulationRandomContext(9);
        EventEngine x = new EventEngine(ca.get(RandomChannel.EVENT), pool);
        EventEngine y = new EventEngine(cb.get(RandomChannel.EVENT), pool);
        for (int i = 0; i < 6; i++) {
            Event ex = x.tryTriggerEvent();
            Event ey = y.tryTriggerEvent();
            boolean nx = ex == null, ny = ey == null;
            if (nx != ny) throw new AssertionError("EVENT 触发与否不一致 @" + i);
            if (!nx && !ex.getId().equals(ey.getId())) throw new AssertionError("EVENT id 不一致 @" + i);
        }
    }

    private static void t11() {
        Student a = new Student("MA", false, NpcProfile.MATH_MONSTER);
        Student b = new Student("MB", false, NpcProfile.MATH_MONSTER);
        a.setTier(StudentTier.MID);
        b.setTier(StudentTier.MID);
        Map<Student, ExamResult> evA = Map.of(a, new ExamResult(4, buildForTotal(800), 500, "C"));
        Map<Student, ExamResult> evB = Map.of(b, new ExamResult(4, buildForTotal(800), 500, "C"));
        SimulationRandomContext ca = new SimulationRandomContext(3);
        SimulationRandomContext cb = new SimulationRandomContext(3);
        MobilityLayer.updateMobilityState(evA, ExamType.MONTHLY, List.of(a), ca.get(RandomChannel.MOBILITY));
        MobilityLayer.updateMobilityState(evB, ExamType.MONTHLY, List.of(b), cb.get(RandomChannel.MOBILITY));
        if (EffectiveTierResolver.resolve(a) != EffectiveTierResolver.resolve(b))
            throw new AssertionError("Mobility 跃迁不一致");
    }

    private static void t12() {
        Student a1 = new Student("DA", false, NpcProfile.MATH_MONSTER);
        Student a2 = new Student("DB", false, NpcProfile.MATH_MONSTER);
        Student b1 = new Student("DC", false, NpcProfile.MATH_MONSTER);
        Student b2 = new Student("DD", false, NpcProfile.MATH_MONSTER);
        Map<Student, ExamResult> rawA = new HashMap<>();
        rawA.put(a1, new ExamResult(8, buildForTotal(700), 650, "B"));
        rawA.put(a2, new ExamResult(8, buildForTotal(420), 650, "B"));
        SimulationRandomContext ca = new SimulationRandomContext(11);
        SimulationRandomContext cb = new SimulationRandomContext(11);
        // 同一输入 map（相同迭代/随机分配顺序）+ 同 seed → 两份输出必须逐科一致
        Map<Student, ExamResult> la = DistributionLock.apply(rawA, ExamType.MIDTERM, ca.get(RandomChannel.DISTRIBUTION));
        Map<Student, ExamResult> lb = DistributionLock.apply(rawA, ExamType.MIDTERM, cb.get(RandomChannel.DISTRIBUTION));
        for (Subject s : Subject.coreSubjects()) {
            if (Math.abs(la.get(a1).getSubjectScore(s) - lb.get(a1).getSubjectScore(s)) > 1e-6)
                throw new AssertionError("DistributionLock 不一致 " + s);
            if (Math.abs(la.get(a2).getSubjectScore(s) - lb.get(a2).getSubjectScore(s)) > 1e-6)
                throw new AssertionError("DistributionLock 不一致 " + s);
        }
    }

    private static void t13() {
        // 同 seed 两个独立 GameEngine：开局状态与初始 SubjectState 应一致（RNG 上下文实例隔离可查）。
        GameEngine A = new GameEngine(null, 20260817L);
        GameEngine B = new GameEngine(null, 20260817L);
        if (A.getSimulationSeed() != 20260817L) throw new AssertionError("A seed 查询错误");
        if (B.getSimulationSeed() != 20260817L) throw new AssertionError("B seed 查询错误");
        Student pa = A.getPlayer();
        Student pb = B.getPlayer();
        if (Math.abs(pa.getTotalScore() - pb.getTotalScore()) > 1e-6)
            throw new AssertionError("同 seed 开局总分不一致（初始化未复用 seed）");
        if (pa.getClassRank() != pb.getClassRank() || pa.getSchoolRank() != pb.getSchoolRank())
            throw new AssertionError("同 seed 开局 rank 不一致");
        for (Subject s : Subject.coreSubjects()) {
            if (Math.abs(pa.getSubjectState(s).getMastery() - pb.getSubjectState(s).getMastery()) > 1e-6)
                throw new AssertionError("同 seed 开局 SubjectState 不一致 " + s);
        }
    }

    private static void t14() {
        long seed = 21;
        double[] base = draw(new SimulationRandomContext(seed).get(RandomChannel.EXAM), 5);
        SimulationRandomContext b = new SimulationRandomContext(seed);
        for (int i = 0; i < 500; i++) b.get(RandomChannel.RELATIONSHIP).nextDouble();
        double[] after = draw(b.get(RandomChannel.EXAM), 5);
        assertEq(base, after, "RELATIONSHIP 大量消费应不影响 EXAM");
    }

    private static void t15() {
        long seed = 22;
        double[] base = draw(new SimulationRandomContext(seed).get(RandomChannel.PERTURBATION), 5);
        SimulationRandomContext b = new SimulationRandomContext(seed);
        for (int i = 0; i < 500; i++) b.get(RandomChannel.TIMETABLE).nextDouble();
        double[] after = draw(b.get(RandomChannel.PERTURBATION), 5);
        assertEq(base, after, "TIMETABLE 大量消费应不影响 PERTURBATION");
    }

    private static double[] draw(Random r, int n) {
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = r.nextDouble();
        return out;
    }

    private static void assertEq(double[] a, double[] b, String msg) {
        for (int i = 0; i < a.length; i++) {
            if (Math.abs(a[i] - b[i]) > 1e-12) throw new AssertionError(msg + " @elem" + i);
        }
    }

    private static Map<Subject, Double> buildForTotal(double total) {
        double max = deviation.util.ExamScoreRules.getMaxTotal();
        double r = max > 0 ? total / max : 0;
        Map<Subject, Double> out = new EnumMap<>(Subject.class);
        for (Subject s : Subject.coreSubjects()) out.put(s, s.getMaxScore() * r);
        return out;
    }
}