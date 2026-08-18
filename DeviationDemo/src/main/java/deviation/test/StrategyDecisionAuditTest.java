package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.AcademicAbilityResolver;
import deviation.engine.GameEngine;
import deviation.gameplay.effect.EffectLayer;
import deviation.gameplay.effect.EffectModifier;
import deviation.gameplay.effect.EffectType;
import deviation.model.*;
import deviation.school.timetable.BlockType;
import deviation.school.timetable.ClassBlock;
import deviation.school.timetable.DaySchedule;
import deviation.school.timetable.WeekTimetable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * StrategyDecisionAuditTest：策略价值审计（确定性，不用几十次随机掩盖）。
 *
 * 固定 seed，所有策略共享同一初始玩家/NPC；在每个"局势"下跑 3 周（week9~11，无正式考试干扰），
 * 只改变玩家的 WeeklyPlan/StudyAllocation/Weekend，比较 目标科 ability / 全科avg / fatigue / confidence。
 *
 * 真 invariant（失败即 exit1）：状态合法、同 seed 可复现。
 * 其余为设计观察输出，不预设答案。
 */
public class StrategyDecisionAuditTest {

    private static final long SEED = 20260817L;

    enum S { BAL, WEAK, FOCUS, SPRINT, RECOV }
    enum Scene { NORMAL, WEAK_MATH, STRONG_MATH, HIGH_FATIGUE, LOWFAT_NEAR_EXAM, NEG_EFFECT, POS_WINDOW }

    public static void main(String[] args) {
        System.out.println("=== StrategyDecisionAuditTest (seed=" + SEED + ", 3周 window week9..11) ===\n");
        System.out.println("科目序: 语文 数学 英语 物理 化学 生物 历史 政治 地理");

        // 各局势 × 策略比较
        runScene(Scene.NORMAL, "A普通", new S[]{S.BAL, S.WEAK, S.FOCUS, S.SPRINT, S.RECOV});
        runScene(Scene.WEAK_MATH, "B明显弱科(数学低)", new S[]{S.BAL, S.WEAK, S.FOCUS, S.RECOV});
        runScene(Scene.STRONG_MATH, "C强科(数学高)继续冲", new S[]{S.BAL, S.FOCUS});
        runScene(Scene.HIGH_FATIGUE, "D高疲劳", new S[]{S.SPRINT, S.BAL, S.RECOV});
        runScene(Scene.LOWFAT_NEAR_EXAM, "E低疲劳+临考", new S[]{S.SPRINT, S.BAL, S.RECOV});
        runScene(Scene.NEG_EFFECT, "F负面学习Effect", new S[]{S.SPRINT, S.RECOV, S.BAL});
        runScene(Scene.POS_WINDOW, "G正面学习窗口", new S[]{S.SPRINT, S.BAL, S.RECOV});

        // 真 invariant 1：状态合法 + 2：同 seed 可复现
        invariantRanges();
        invariantRepro();

        System.out.println("\n=== StrategyDecisionAuditTest 观察结束 (exit 0) ===");
    }

    // ==================== 运行 ====================

    static Result run(S s, Scene scene) {
        GameEngine ge = new GameEngine(null, SEED);
        advanceToWeek(ge, 9);      // 用同一中性计划推进到 week9
        applyScene(ge, scene);

        Result r = new Result();
        r.preMath = math(ge); r.preAvg = avg(ge); r.preFat = ge.getPlayer().getFatigue();
        r.preConf = ge.getPlayer().getConfidence(); r.preTotal = ge.getPlayer().getTotalScore();

        for (int w = 9; w <= 11; w++) {
            configure(ge, w, s);
            ge.advance(0.0);
        }
        r.postMath = math(ge); r.postAvg = avg(ge); r.postFat = ge.getPlayer().getFatigue();
        r.postConf = ge.getPlayer().getConfidence(); r.postTotal = ge.getPlayer().getTotalScore();
        return r;
    }

    static class Result {
        double preMath, postMath, preAvg, postAvg, preFat, postFat, preConf, postConf, preTotal, postTotal;
        double dMath() { return postMath - preMath; }
        double dAvg() { return postAvg - preAvg; }
        double dFat() { return postFat - preFat; }
        double dConf() { return postConf - preConf; }
        double dTotal() { return postTotal - preTotal; }
        String fmt() {
            return String.format("math=%+6.2f avg=%+6.2f fat=%+6.1f->%5.1f conf=%+6.1f total=%+6.1f",
                dMath(), dAvg(), preFat, postFat, dConf(), dTotal());
        }
    }

    private static void runScene(Scene scene, String label, S[] strategies) {
        System.out.println("\n### " + label + "  (" + scene + ")");
        String bestMath = null, bestAvg = null;
        double bestMathVal = -1e9, bestAvgVal = -1e9;
        for (S s : strategies) {
            Result r = run(s, scene);
            System.out.println(String.format("  %-6s | %s", s, r.fmt()));
            if (r.dMath() > bestMathVal) { bestMathVal = r.dMath(); bestMath = s.toString(); }
            if (r.dAvg() > bestAvgVal) { bestAvgVal = r.dAvg(); bestAvg = s.toString(); }
        }
        System.out.println("  最优(目标科成长): " + bestMath + " | 最优(全科avg成长): " + bestAvg);
    }

    // ==================== 建局势 ====================

    private static void applyScene(GameEngine ge, Scene scene) {
        Student p = ge.getPlayer();
        switch (scene) {
            case WEAK_MATH:
                p.getSubjectState(Subject.MATH).setMastery(30);
                p.getSubjectState(Subject.MATH).setProficiency(28);
                break;
            case STRONG_MATH:
                p.getSubjectState(Subject.MATH).setMastery(92);
                p.getSubjectState(Subject.MATH).setProficiency(88);
                break;
            case HIGH_FATIGUE:
                p.setFatigue(85); p.setEmotion(30); p.setConfidence(40);
                break;
            case LOWFAT_NEAR_EXAM:
                p.setFatigue(28); p.setEmotion(70); p.setConfidence(80);
                break;
            case NEG_EFFECT:
                p.addEffect(new EffectModifier("audit_neg", EffectType.LEARNING_EFFICIENCY, -0.4, 3, false, "scale", EffectLayer.TEMPORARY, "audit_neg"));
                p.addEffect(new EffectModifier("audit_fat", EffectType.FATIGUE, 0.5, 2, false, "scale", EffectLayer.TEMPORARY, "audit_fat"));
                break;
            case POS_WINDOW:
                p.addEffect(new EffectModifier("audit_pos", EffectType.LEARNING_EFFICIENCY, 0.5, 3, false, "scale", EffectLayer.TEMPORARY, "audit_pos"));
                break;
            default: break;
        }
    }

    private static void advanceToWeek(GameEngine ge, int target) {
        while (ge.getGameState().getCurrentWeek() < target) {
            int w = ge.getGameState().getCurrentWeek();
            ge.setPlayerPlan(neutralPlan());
            ge.advance(0.0);
        }
    }

    private static WeeklyPlan neutralPlan() {
        WeeklyPlan p = new WeeklyPlan();
        p.setStrategy(Strategy.STABLE); p.setLifeMode(LifeMode.STABLE_ROUTINE);
        p.setMainSubject(Subject.CHINESE); p.setKeepSubject(Subject.ENGLISH); p.setWeakSubject(Subject.HISTORY);
        return p;
    }

    // ==================== 策略配置 ====================

    private static void configure(GameEngine ge, int week, S s) {
        Student p = ge.getPlayer();
        WeeklyPlan plan;
        List<Subject> cores = coreList();
        switch (s) {
            case BAL:
                plan = new WeeklyPlan(); plan.setStrategy(Strategy.STABLE); plan.setLifeMode(LifeMode.STABLE_ROUTINE);
                plan.setMainSubject(cores.get(week % cores.size()));
                plan.setKeepSubject(cores.get((week + 1) % cores.size()));
                plan.setWeakSubject(cores.get((week + 2) % cores.size()));
                ge.setPlayerPlan(plan);
                assignStudy(ge, week, i -> cores.get(i % cores.size()), false);
                assignWeekend(ge, week, (d, slot) -> slot % 2 == 0 ? cores.get((week + slot) % cores.size()).getChineseName()
                                                                    : List.of("错题回顾", "补觉").get((week + slot) % 2));
                break;
            case WEAK: {
                List<Subject> weak = weakest(ge, 3);
                plan = new WeeklyPlan(); plan.setStrategy(Strategy.RECOVERY); plan.setLifeMode(LifeMode.STABLE_ROUTINE);
                plan.setMainSubject(weak.get(0)); plan.setKeepSubject(weak.get(1));
                plan.setWeakSubject(weak.size() > 2 ? weak.get(2) : Subject.ENGLISH);
                ge.setPlayerPlan(plan);
                Subject w = weak.get(0);
                assignStudy(ge, week, i -> w, false);
                assignWeekend(ge, week, (d, slot) -> w.getChineseName());
                break;
            }
            case FOCUS:
                plan = new WeeklyPlan(); plan.setStrategy(Strategy.AGGRESSIVE); plan.setLifeMode(LifeMode.STABLE_ROUTINE);
                plan.setMainSubject(Subject.MATH); plan.setKeepSubject(Subject.ENGLISH); plan.setWeakSubject(Subject.PHYSICS);
                ge.setPlayerPlan(plan);
                assignStudy(ge, week, i -> Subject.MATH, false);
                assignWeekend(ge, week, (d, slot) -> Subject.MATH.getChineseName());
                break;
            case SPRINT:
                plan = new WeeklyPlan(); plan.setStrategy(Strategy.AGGRESSIVE); plan.setLifeMode(LifeMode.SPRINT);
                plan.setMainSubject(cores.get(0)); plan.setKeepSubject(cores.get(1)); plan.setWeakSubject(cores.get(2));
                ge.setPlayerPlan(plan);
                assignStudy(ge, week, i -> cores.get((i + week) % cores.size()), false);
                assignWeekend(ge, week, (d, slot) -> cores.get((slot + week) % cores.size()).getChineseName());
                break;
            case RECOV:
            default:
                plan = new WeeklyPlan(); plan.setStrategy(Strategy.RECOVERY); plan.setLifeMode(LifeMode.OBSERVATION);
                plan.setMainSubject(Subject.MATH); plan.setKeepSubject(Subject.ENGLISH); plan.setWeakSubject(Subject.HISTORY);
                ge.setPlayerPlan(plan);
                assignStudy(ge, week, i -> null, true); // 只观察/休息
                assignWeekend(ge, week, (d, slot) -> List.of("补觉", "自由放松", "补觉").get(slot % 3));
                break;
        }
    }

    // ==================== 工具 ====================

    private static List<Subject> coreList() { return new ArrayList<>(Arrays.asList(Subject.coreSubjects())); }

    private static double math(GameEngine ge) { return AcademicAbilityResolver.resolve(ge.getPlayer(), Subject.MATH, ExamType.MONTHLY); }
    private static double avg(GameEngine ge) {
        double sum = 0; int n = 0;
        for (Subject s : Subject.coreSubjects()) { sum += AcademicAbilityResolver.resolve(ge.getPlayer(), s, ExamType.MONTHLY); n++; }
        return n > 0 ? sum / n : 0;
    }

    private static List<Subject> weakest(GameEngine ge, int n) {
        List<Subject> cores = coreList();
        cores.sort((a, b) -> Double.compare(ability(ge, b), ability(ge, a)));
        List<Subject> w = new ArrayList<>();
        for (int i = 0; i < Math.min(n, cores.size()); i++) w.add(cores.get(cores.size() - 1 - i));
        return w;
    }
    private static double ability(GameEngine ge, Subject s) { return AcademicAbilityResolver.resolve(ge.getPlayer(), s, ExamType.MONTHLY); }

    private static void assignStudy(GameEngine ge, int week, java.util.function.Function<Integer, Subject> slotSubj, boolean restOnly) {
        WeekTimetable tt = ge.getGameState().getWeekTimetable(week);
        PlayerWeekPlanState pp = ge.getGameState().getWeekPlan(week);
        if (tt == null || pp == null) return;
        int[] idx = {0};
        for (int d = 0; d < 5; d++) {
            DaySchedule ds = tt.getDay(d);
            if (ds == null) continue;
            int bi = 0;
            for (ClassBlock b : ds.getBlocks()) {
                if (b == null) { bi++; continue; }
                if (b.getType() == BlockType.STUDY || b.getType() == BlockType.FREE_TIME) {
                    if (restOnly) pp.setStudyChoice(d, bi, "观察");
                    else { Subject x = slotSubj.apply(idx[0]++); if (x != null) pp.setStudyChoice(d, bi, x.getChineseName()); }
                }
                bi++;
            }
        }
    }

    private static void assignWeekend(GameEngine ge, int week, WLabel f) {
        PlayerWeekPlanState pp = ge.getGameState().getWeekPlan(week);
        if (pp == null) return;
        int[] slot = {0};
        for (int day : new int[]{5, 6}) for (String per : new String[]{"morning", "afternoon", "evening"}) {
            pp.setWeekendAction(day, per, f.get(week, slot[0]++));
        }
    }
    interface WLabel { String get(int week, int slot); }

    // ==================== 真 invariant ====================

    private static void invariantRanges() {
        // 跑一次完整窗口并校验状态合法性
        GameEngine ge = new GameEngine(null, SEED);
        advanceToWeek(ge, 9);
        applyScene(ge, Scene.NORMAL);
        for (int w = 9; w <= 11; w++) { configure(ge, w, S.BAL); ge.advance(0.0); }
        Student p2 = ge.getPlayer();
        if (p2.getFatigue() < 0 || p2.getFatigue() > 100 || p2.getEmotion() < 0 || p2.getEmotion() > 100
            || p2.getConfidence() < 0 || p2.getConfidence() > 100) {
            throw new AssertionError("状态越界: fat=" + p2.getFatigue() + " emo=" + p2.getEmotion() + " conf=" + p2.getConfidence());
        }
        for (Subject s : Subject.coreSubjects()) {
            SubjectState st = p2.getSubjectState(s);
            if (st.getMastery() < 0 || st.getMastery() > 100) throw new AssertionError("mastery越界 " + s);
        }
        System.out.println("  [invariant] 状态全部在合法范围 ✓");
    }

    private static void invariantRepro() {
        Result a = run(S.SPRINT, Scene.HIGH_FATIGUE);
        Result b = run(S.SPRINT, Scene.HIGH_FATIGUE);
        if (Math.abs(a.dMath() - b.dMath()) > 1e-9 || Math.abs(a.dAvg() - b.dAvg()) > 1e-9) {
            throw new AssertionError("同 seed 不复现: " + a.fmt() + " vs " + b.fmt());
        }
        System.out.println("  [invariant] 同 seed 策略结果完全一致 ✓");
    }
}