package deviation.test;

import deviation.engine.AcademicAbilityResolver;
import deviation.engine.GrowthEngine;
import deviation.model.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;

/**
 * LearningFocusRegressionTest：隔离 Growth，定位"专精某科反馈弱"的真实原因。
 *
 * 只调用真实 GrowthEngine.applyWeeklyGrowth，不开学期、不动随机、
 * 固定 efficiency=1.0、Perturbation 不影响此处（Growth 不读 perturb）、StudyAllocation 显式传入。
 */
public class LearningFocusRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== LearningFocusRegressionTest ===");
        System.out.println("数学/语文... 顺序: " + String.join("/", coreNames()));

        testA();      // WeeklyPlan 主攻隔离
        testStudy();  // StudyAllocation 三组(无/均衡/集中MATH) 8周
        testDim();    // 高能力区 diminishing return

        System.out.println("\n=== LearningFocusRegressionTest OK (exit 0) ===");
    }

    private static List<String> coreNames() {
        List<String> names = new ArrayList<>();
        for (Subject s : Subject.coreSubjects()) names.add(s.getChineseName());
        return names;
    }

    // ==================== 工具 ====================

    private static Student fresh(String name) {
        Student s = new Student(name, true);
        s.setTier(StudentTier.MID);
        EnumMap<Subject, Double> ability = new EnumMap<>(Subject.class);
        EnumMap<Subject, Double> bias = new EnumMap<>(Subject.class);
        for (Subject sub : Subject.coreSubjects()) { ability.put(sub, 60.0); bias.put(sub, 0.0); }
        s.setExamProfile(new ExamProfile(ability, 0.8, bias));
        s.captureAcademicBaseline();
        return s;
    }

    private static Summary grow(Student s, WeeklyPlan plan, StudyAllocation alloc, int weeks) {
        Summary sum = new Summary();
        for (int w = 0; w < weeks; w++) {
            s.setCurrentPlan(plan);
            GrowthEngine.applyWeeklyGrowth(s, 1.0, 0.0, alloc); // efficiency 固定 1.0
        }
        sum.math = index(s.getSubjectState(Subject.MATH));
        sum.abilityMath = AcademicAbilityResolver.resolve(s, Subject.MATH, ExamType.MONTHLY);
        sum.avgAbility = avgAbility(s);
        sum.totalIndex = totalIndex(s);
        sum.mathMastery = s.getSubjectState(Subject.MATH).getMastery();
        sum.mathProficiency = s.getSubjectState(Subject.MATH).getProficiency();
        return sum;
    }

    static class Summary {
        double math;          // 数学 academic index
        double abilityMath;
        double avgAbility;
        double totalIndex;    // 九科 academic index 求和
        double mathMastery, mathProficiency;
    }

    private static double index(SubjectState st) {
        return st.getMastery() * 0.35 + st.getProficiency() * 0.30
             + st.getConfidence() * 0.15 - st.getForgetting() * 0.10 + st.getTrend() * 0.10;
    }
    private static double totalIndex(Student s) {
        double sum = 0;
        for (Subject sub : Subject.coreSubjects()) sum += index(s.getSubjectState(sub));
        return sum;
    }
    private static double avgAbility(Student s) {
        double sum = 0; int n = 0;
        for (Subject sub : Subject.coreSubjects()) { sum += AcademicAbilityResolver.resolve(s, sub, ExamType.MONTHLY); n++; }
        return n > 0 ? sum / n : 0;
    }
    private static double mathAbility(Student s) {
        return AcademicAbilityResolver.resolve(s, Subject.MATH, ExamType.MONTHLY);
    }

    private static WeeklyPlan balancedPlan() {
        WeeklyPlan p = new WeeklyPlan();
        p.setStrategy(Strategy.STABLE); p.setLifeMode(LifeMode.STABLE_ROUTINE);
        p.setMainSubject(Subject.MATH); p.setKeepSubject(Subject.ENGLISH); p.setWeakSubject(Subject.HISTORY);
        return p;
    }
    private static WeeklyPlan focusPlan() {
        WeeklyPlan p = new WeeklyPlan();
        p.setStrategy(Strategy.AGGRESSIVE); p.setLifeMode(LifeMode.STABLE_ROUTINE);
        p.setMainSubject(Subject.MATH); p.setKeepSubject(Subject.ENGLISH); p.setWeakSubject(Subject.PHYSICS);
        return p;
    }

    // ==================== Test A：WeeklyPlan 主攻隔离 ====================

    private static void testA() {
        System.out.println("\n[A] WeeklyPlan 主攻科隔离（单周, eff=1.0, StudyAlloc关闭, Weekend关闭）");
        Student sB = fresh("B均衡(主修MATH wt0.4)");
        Student sC = fresh("C专精(主修MATH wt0.7)");
        double preB = sB.getSubjectState(Subject.MATH).getMastery();
        double preC = sC.getSubjectState(Subject.MATH).getMastery();
        double preBp = sB.getSubjectState(Subject.MATH).getProficiency();
        double preCp = sC.getSubjectState(Subject.MATH).getProficiency();
        sB.setCurrentPlan(balancedPlan());
        sC.setCurrentPlan(focusPlan());
        GrowthEngine.applyWeeklyGrowth(sB, 1.0, 0.0, StudyAllocation.empty());
        GrowthEngine.applyWeeklyGrowth(sC, 1.0, 0.0, StudyAllocation.empty());
        double dBm = sB.getSubjectState(Subject.MATH).getMastery() - preB;
        double dCm = sC.getSubjectState(Subject.MATH).getMastery() - preC;
        double dBp = sB.getSubjectState(Subject.MATH).getProficiency() - preBp;
        double dCp = sC.getSubjectState(Subject.MATH).getProficiency() - preCp;
        System.out.println(String.format("  均衡 math mastery Δ=%.2f  proficiency Δ=%.2f", dBm, dBp));
        System.out.println(String.format("  专精 math mastery Δ=%.2f  proficiency Δ=%.2f", dCm, dCp));
        System.out.println(String.format("  比例(专精/均衡 mastery)=%.2f", dCm / dBm));
    }

    // ==================== StudyAllocation 三组 8 周 ====================

    private static void testStudy() {
        System.out.println("\n[StudyAllocation] 同 WeeklyPlan(主修MATH), 三组 8 周, eff=1.0");
        // A 无 / B 均衡(9科各1块) / C 集中(MATH 9块)
        Student a = fresh("A_无自习");
        Student b = fresh("B_均衡自习");
        Student c = fresh("C_集中MATH");

        EnumMap<Subject, Integer> emptyMap = new EnumMap<>(Subject.class);
        StudyAllocation allocA = new StudyAllocation(emptyMap, 0, 0, 0, 0); // eligible=0

        EnumMap<Subject, Integer> balMap = new EnumMap<>(Subject.class);
        for (Subject sub : Subject.coreSubjects()) balMap.put(sub, 1);       // 9科各1块
        StudyAllocation allocB = new StudyAllocation(balMap, 0, 0, 9, 9);

        EnumMap<Subject, Integer> conMap = new EnumMap<>(Subject.class);
        conMap.put(Subject.MATH, 9);                                          // 9块全给数学
        StudyAllocation allocC = new StudyAllocation(conMap, 0, 0, 9, 9);

        Summary sa = grow(a, balancedPlan(), allocA, 8);
        Summary sb = grow(b, balancedPlan(), allocB, 8);
        Summary sc = grow(c, balancedPlan(), allocC, 8);

        System.out.println("  分配 -> Math mastery/prof | Math ability | 全科avg能力");
        System.out.println(String.format("  无自习  : %.1f/%.1f  | %.2f | %.2f", sa.mathMastery, sa.mathProficiency, sa.abilityMath, sa.avgAbility));
        System.out.println(String.format("  均衡自习: %.1f/%.1f  | %.2f | %.2f", sb.mathMastery, sb.mathProficiency, sb.abilityMath, sb.avgAbility));
        System.out.println(String.format("  集中MATH: %.1f/%.1f  | %.2f | %.2f", sc.mathMastery, sc.mathProficiency, sc.abilityMath, sc.avgAbility));
        System.out.println(String.format("  集中-无 Math ability Δ=%.2f ; 集中-均衡 Δ=%.2f",
            sc.abilityMath - sa.abilityMath, sc.abilityMath - sb.abilityMath));
        System.out.println("  (集中MATH subjectShare=1, coverage=1 → allocationFactor≈0.15, 即接近15%上限)");
    }

    // ==================== 高能力区 diminishing ====================

    private static void testDim() {
        System.out.println("\n[Diminishing] 同一主攻MATH一周, 不同初始math水平下的成长");
        for (double lvl : new double[]{45, 70, 90}) {
            Student s = fresh("lvl" + (int) lvl);
            s.getSubjectState(Subject.MATH).setMastery(lvl);
            s.getSubjectState(Subject.MATH).setProficiency(lvl - 5);
            double ab0 = mathAbility(s);
            double m0 = s.getSubjectState(Subject.MATH).getMastery();
            double p0 = s.getSubjectState(Subject.MATH).getProficiency();
            s.setCurrentPlan(focusPlan());
            GrowthEngine.applyWeeklyGrowth(s, 1.0, 0.0, StudyAllocation.empty());
            double dm = s.getSubjectState(Subject.MATH).getMastery() - m0;
            double dp = s.getSubjectState(Subject.MATH).getProficiency() - p0;
            double ab1 = mathAbility(s);
            System.out.println(String.format("  math起始 %.0f/%.0f: 一周 masteryΔ=%.2f profΔ=%.2f  ability %.2f->%.2f",
                m0, p0, dm, dp, ab0, ab1));
        }
    }
}