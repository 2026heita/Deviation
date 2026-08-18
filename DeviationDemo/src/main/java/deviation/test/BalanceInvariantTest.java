package deviation.test;

import deviation.config.WeeklyLearningConfig;
import deviation.data.WeekCalendar;
import deviation.engine.AcademicAbilityResolver;
import deviation.engine.GameEngine;
import deviation.engine.WeekendDeepStudyApplier;
import deviation.model.*;
import deviation.school.timetable.BlockType;
import deviation.school.timetable.ClassBlock;
import deviation.school.timetable.DaySchedule;
import deviation.school.timetable.WeekTimetable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BalanceInvariantTest：学习成长 + 考试分数的硬不变量（真正 FAIL）。
 * 全部固定 seed，异常即退出码 1。
 */
public class BalanceInvariantTest {

    private static final long SEED = 20260817L;

    public static void main(String[] args) {
        int pass = 0, fail = 0;
        try { t1(); System.out.println("  ✓ Test1 高投入成长 >= 低投入成长"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test1 FAIL: " + e.getMessage()); fail++; }
        try { t2(); System.out.println("  ✓ Test2 数学专精 >= 均衡数学生长"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test2 FAIL: " + e.getMessage()); fail++; }
        try { t3(); System.out.println("  ✓ Test3 DEEP_STUDY(MATH) 只增益数学不给英语"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test3 FAIL: " + e.getMessage()); fail++; }
        try { t4(); System.out.println("  ✓ Test4 finalEfficiency 恒在合法范围"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test4 FAIL: " + e.getMessage()); fail++; }
        try { t5(); System.out.println("  ✓ Test5 状态/能力/成绩合法范围"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test5 FAIL: " + e.getMessage()); fail++; }
        try { t6(); System.out.println("  ✓ Test6 同 seed 结果完全一致"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test6 FAIL: " + e.getMessage()); fail++; }
        try { t7(); System.out.println("  ✓ Test7 数学专精成长明显 > 均衡"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test7 FAIL: " + e.getMessage()); fail++; }
        try { t8(); System.out.println("  ✓ Test8 专精未凭空增加总成长预算"); pass++; }
        catch (AssertionError e) { System.out.println("  ✗ Test8 FAIL: " + e.getMessage()); fail++; }
        System.out.println("=== BalanceInvariant 通过=" + pass + " 失败=" + fail + " ===");
        if (fail > 0) System.exit(1);
    }

    // ==================== 运行工具 ====================

    /** 跑一次完整学期，返回部分摘要。 */
    static Res run(char mode) {
        GameEngine ge = new GameEngine(null, SEED);
        int tw = WeekCalendar.getTotalWeeks();
        int guard = 0;
        while (!ge.getGameState().isTermCompleted() && guard < tw + 2) {
            int week = ge.getGameState().getCurrentWeek();
            ge.setPlayerPlan(planOf(mode, week));
            assignStudy(ge, week, mode == 'A');   // A=休息无科目；其余分配科目
            assignWeekend(ge, week, mode);
            ge.advance(0.0);
            guard++;
        }
        Res r = new Res();
        r.player = ge.getPlayer();
        r.finalTotal = r.player.getTotalScore();
        r.avgAbility = avgAbility(ge);
        r.mathAbility = ability(ge, Subject.MATH);
        r.totalIndex = totalIndex(r.player);
        for (Subject s : Subject.coreSubjects()) r.abilityBySubj.put(s, ability(ge, s));
        r.effObs = ge.getPlayerEffObs();
        return r;
    }

    static class Res {
        Student player;
        double finalTotal, avgAbility, mathAbility;
        Map<Subject, Double> abilityBySubj = new HashMap<>();
        double totalIndex;
        List<double[]> effObs = new ArrayList<>();
    }

    private static WeeklyPlan planOf(char mode, int week) {
        WeeklyPlan p = new WeeklyPlan();
        switch (mode) {
            case 'A': p.setStrategy(Strategy.RECOVERY); p.setLifeMode(LifeMode.OBSERVATION);
                p.setMainSubject(Subject.MATH); p.setKeepSubject(Subject.ENGLISH); p.setWeakSubject(Subject.HISTORY); break;
            case 'B': p.setStrategy(Strategy.STABLE); p.setLifeMode(LifeMode.STABLE_ROUTINE);
                List<Subject> bcores = new ArrayList<>(Arrays.asList(Subject.coreSubjects()));
                p.setMainSubject(bcores.get(week % bcores.size()));
                p.setKeepSubject(bcores.get((week + 1) % bcores.size()));
                p.setWeakSubject(bcores.get((week + 2) % bcores.size()));
                break;
            case 'C': p.setStrategy(Strategy.AGGRESSIVE); p.setLifeMode(LifeMode.STABLE_ROUTINE);
                p.setMainSubject(Subject.MATH); p.setKeepSubject(Subject.ENGLISH); p.setWeakSubject(Subject.PHYSICS); break;
            case 'E': p.setStrategy(Strategy.AGGRESSIVE); p.setLifeMode(LifeMode.SPRINT);
                List<Subject> c = new ArrayList<>(Arrays.asList(Subject.coreSubjects()));
                p.setMainSubject(c.get(0)); p.setKeepSubject(c.get(1)); p.setWeakSubject(c.get(2)); break;
            default: break;
        }
        return p;
    }

    private static void assignStudy(GameEngine ge, int week, boolean restOnly) {
        WeekTimetable tt = ge.getGameState().getWeekTimetable(week);
        PlayerWeekPlanState pp = ge.getGameState().getWeekPlan(week);
        if (tt == null || pp == null) return;
        List<Subject> cores = new ArrayList<>(Arrays.asList(Subject.coreSubjects()));
        int[] i = {0};
        for (int d = 0; d < 5; d++) {
            DaySchedule ds = tt.getDay(d);
            if (ds == null) continue;
            int bi = 0;
            for (ClassBlock b : ds.getBlocks()) {
                if (b == null) { bi++; continue; }
                if (b.getType() == BlockType.STUDY || b.getType() == BlockType.FREE_TIME) {
                    if (restOnly) pp.setStudyChoice(d, bi, "观察");
                    else pp.setStudyChoice(d, bi, cores.get((i[0]++) % cores.size()).getChineseName());
                }
                bi++;
            }
        }
    }

    private static void assignWeekend(GameEngine ge, int week, char mode) {
        PlayerWeekPlanState pp = ge.getGameState().getWeekPlan(week);
        if (pp == null) return;
        String[] days = {"5", "6"};
        String[] periods = {"morning", "afternoon", "evening"};
        List<Subject> cores = new ArrayList<>(Arrays.asList(Subject.coreSubjects()));
        int[] s = {0};
        for (String day : days) for (String per : periods) {
            String label;
            switch (mode) {
                case 'A': label = "补觉"; break;
                case 'C': label = Subject.MATH.getChineseName(); break;
                case 'E': label = cores.get((s[0] + week) % cores.size()).getChineseName(); break; // 全科深度刷题(高强度)
                default: // B 均衡：均分深度刷题 + 恢复类
                    label = s[0] % 2 == 0 ? cores.get((week + s[0]) % cores.size()).getChineseName()
                                          : List.of("错题回顾", "补觉").get((week + s[0]) % 2);
                    break;
            }
            pp.setWeekendAction(Integer.parseInt(day), per, label);
            s[0]++;
        }
    }

    private static double ability(GameEngine ge, Subject s) {
        return AcademicAbilityResolver.resolve(ge.getPlayer(), s, ExamType.MONTHLY);
    }
    private static double indexOf(SubjectState st) {
        return st.getMastery() * 0.35 + st.getProficiency() * 0.30 + st.getConfidence() * 0.15
             - st.getForgetting() * 0.10 + st.getTrend() * 0.10;
    }
    private static double totalIndex(Student s) {
        double sum = 0;
        for (Subject sub : Subject.coreSubjects()) sum += indexOf(s.getSubjectState(sub));
        return sum;
    }
    private static double avgAbility(GameEngine ge) {
        double sum = 0; int n = 0;
        for (Subject s : Subject.coreSubjects()) { sum += ability(ge, s); n++; }
        return n > 0 ? sum / n : 0;
    }

    // ==================== 不变量 ====================

    private static void t1() {
        Res hi = run('E');
        Res lo = run('A');
        if (!(hi.avgAbility >= lo.avgAbility)) {
            throw new AssertionError("高投入 avg=" + hi.avgAbility + " 应 >= 低投入 avg=" + lo.avgAbility);
        }
        if (!(hi.finalTotal >= lo.finalTotal)) {
            throw new AssertionError("高投入 final=" + hi.finalTotal + " 应 >= 低投入 final=" + lo.finalTotal);
        }
    }

    private static void t2() {
        Res c = run('C');
        Res b = run('B');
        if (!(c.mathAbility >= b.mathAbility)) {
            throw new AssertionError("数学专精 math=" + c.mathAbility + " 应 >= 均衡 math=" + b.mathAbility);
        }
    }

    private static void t3() {
        Student s = new Student("t3", true);
        SubjectState m = s.getSubjectState(Subject.MATH);
        SubjectState e = s.getSubjectState(Subject.ENGLISH);
        double m0 = m.getMastery(), e0 = e.getMastery();
        WeekendDeepStudyApplier.applySubjectGrowth(s, Subject.MATH);
        if (!(m.getMastery() > m0)) throw new AssertionError("DEEP_STUDY(MATH) 应增加数学 mastery");
        if (Math.abs(e.getMastery() - e0) > 1e-9) throw new AssertionError("DEEP_STUDY(MATH) 不应改变英语 mastery");
    }

    private static void t4() {
        Res r = run('B');
        for (double[] o : r.effObs) {
            double f = o[4];
            if (f < WeeklyLearningConfig.MIN_LEARNING_EFFICIENCY - 1e-6
                || f > WeeklyLearningConfig.MAX_LEARNING_EFFICIENCY + 1e-6) {
                throw new AssertionError("finalEfficiency=" + f + " 越界 [" +
                    WeeklyLearningConfig.MIN_LEARNING_EFFICIENCY + "," + WeeklyLearningConfig.MAX_LEARNING_EFFICIENCY + "]");
            }
        }
    }

    private static void t5() {
        Res r = run('B');
        Student p = r.player;
        for (Subject s : Subject.coreSubjects()) {
            SubjectState st = p.getSubjectState(s);
            assertRange(st.getMastery(), "mastery(" + s + ")");
            assertRange(st.getProficiency(), "proficiency(" + s + ")");
            assertRange(st.getConfidence(), "confidence(" + s + ")");
            assertRange(st.getForgetting(), "forgetting(" + s + ")");
            double ab = AcademicAbilityResolver.resolve(p, s, ExamType.MONTHLY);
            if (ab < 0 || ab > 100) throw new AssertionError("effectiveAbility 越界 " + ab + " for " + s);
        }
        if (p.getLatestExamResult() != null) {
            double t = p.getLatestExamResult().getTotalScore();
            if (!(t >= 0 && t <= deviation.util.ExamScoreRules.getMaxTotal())) {
                throw new AssertionError("考试总分越界 " + t);
            }
            if (Double.isNaN(t) || Double.isInfinite(t)) throw new AssertionError("考试总分非有限值");
        }
    }
    private static void assertRange(double v, String name) {
        if (Double.isNaN(v) || Double.isInfinite(v) || v < 0 || v > 100) {
            throw new AssertionError(name + " 越界=" + v);
        }
    }

    private static void t6() {
        Res r1 = run('B');
        Res r2 = run('B');
        if (Math.abs(r1.finalTotal - r2.finalTotal) > 1e-6 || Math.abs(r1.avgAbility - r2.avgAbility) > 1e-6) {
            throw new AssertionError("同 seed Balance 不一致: final=" + r1.finalTotal + "/" + r2.finalTotal
                + " avg=" + r1.avgAbility + "/" + r2.avgAbility);
        }
    }

    private static double nonMathAvg(Map<Subject, Double> m) {
        double sum = 0; int n = 0;
        for (Subject s : Subject.coreSubjects()) {
            if (s == Subject.MATH) continue;
            sum += m.getOrDefault(s, 0.0); n++;
        }
        return n > 0 ? sum / n : 0;
    }

    /** Math Focus 的数学成长需明显高于 Balanced（明确阈值，非 +0.0001）。 */
    private static void t7() {
        Res c = run('C');
        Res b = run('B');
        double diff = c.mathAbility - b.mathAbility;
        System.out.println("    [专精vs均衡数学] C=" + String.format("%.2f", c.mathAbility)
            + " B=" + String.format("%.2f", b.mathAbility) + " 差=" + String.format("%.2f", diff));
        if (!(diff >= 4.0)) {
            throw new AssertionError("数学专精应明显高于均衡（期望≥4），实际 diff=" + String.format("%.2f", diff));
        }
    }

    /** 监督：专精不应凭空多出大量总成长预算，且非数学科目不应整体更高。 */
    private static void t8() {
        Res c = run('C');
        Res b = run('B');
        if (c.totalIndex > b.totalIndex * 1.15) {
            throw new AssertionError("专精总成长预算异常膨胀: C totalIndex=" + String.format("%.1f", c.totalIndex)
                + " B=" + String.format("%.1f", b.totalIndex));
        }
        double cNon = nonMathAvg(c.abilityBySubj);
        double bNon = nonMathAvg(b.abilityBySubj);
        if (cNon > bNon + 2.0) {
            throw new AssertionError("专精不应让非数学科目整体更高: C非数学avg=" + String.format("%.2f", cNon)
                + " B=" + String.format("%.2f", bNon));
        }
    }
}