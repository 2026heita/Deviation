package deviation.test;

import deviation.config.AcademicProgressConfig;
import deviation.config.WeeklyLearningConfig;
import deviation.data.WeekCalendar;
import deviation.engine.*;
import deviation.engine.PerturbationEngine;
import deviation.model.*;
import deviation.school.timetable.BlockType;
import deviation.school.timetable.ClassBlock;
import deviation.school.timetable.DaySchedule;
import deviation.school.timetable.WeekTimetable;

import java.util.*;

/**
 * BalanceSimulationTest：固定 Seed + 固定初始玩家的 20 周学习成长体检。
 *
 * 只做测量与对比，不改平衡参数、不改成绩。用于回答：
 *   1) 5 种策略的成长曲线 / 最终成绩 / 排名
 *   2) 数学专精是否真有区别
 *   3) StudyAllocation 微观加成长期影响
 *   4) Weekend DEEP_STUDY 长期影响
 *   5) Perturbation 波动量级
 *   6) finalEfficiency 是否长期撞上下限
 *   7) NPC 六次正式考试分布
 *   8) Tier 平均成绩
 * 可重复：相同 seed → 完全相同。
 */
public class BalanceSimulationTest {

    private static final long SEED = 20260817L;

    public static void main(String[] args) {
        System.out.println("=== BalanceSimulationTest (seed=" + SEED + ") ===");

        // 1) 五种策略 + 关键对比
        ScenarioData a = runScenario("A低投入", dA());
        ScenarioData b = runScenario("B均衡", dB());
        ScenarioData c = runScenario("C数学专精", dC());
        ScenarioData d = runScenario("D补弱", dD());
        ScenarioData e = runScenario("E高强度", dE());

        printScenarioTable(new ScenarioData[]{a, b, c, d, e});

        // 2) 数学专精
        double abCalc = ability(b, Subject.MATH);
        double acCalc = ability(c, Subject.MATH);
        System.out.println("\n[2] 数学专精 (Week12 期中 ~ midterm 后), Week20 数学 effectiveAbility:");
        System.out.println(String.format("  B均衡=%.2f  C数学专精=%.2f  差=%.2f", abCalc, acCalc, acCalc - abCalc));

        // 3) StudyAllocation 微观加成：B 带分配 vs B 不带分配（无科目分配）
        ScenarioData bStudy = runScenario("B_StudyAlloc", dB());
        ScenarioData bNoStudy = runScenario("B_Control(无StudyAlloc)", dBNoStudy());
        System.out.println("\n[3] StudyAllocation 微观加成（Week20 平均能力）:");
        System.out.println(String.format("  带StudyAlloc=%.2f 无StudyAlloc=%.2f 差=%.2f  (STUDY_MAX_BONUS=%.2f)",
            bStudy.avgAbilityFinal, bNoStudy.avgAbilityFinal,
            bStudy.avgAbilityFinal - bNoStudy.avgAbilityFinal, AcademicProgressConfig.STUDY_MAX_BONUS));

        // 4) Weekend DEEP_STUDY：C 数学专精 数学DEEP_STUDY周末 vs 恢复周末
        ScenarioData cDeep = runScenario("C_DeepWeekend", dC());
        ScenarioData cRecovery = runScenario("C_RecoveryWeekend", dCRecovery());
        System.out.println("\n[4] Weekend DEEP_STUDY（Week20 数学能力, 其余计划一致）:");
        System.out.println(String.format("  数学DEEP_STUDY周末=%.2f 恢复周末=%.2f 差=%.2f",
            ability(cDeep, Subject.MATH), ability(cRecovery, Subject.MATH),
            ability(cDeep, Subject.MATH) - ability(cRecovery, Subject.MATH)));
        System.out.println(String.format("  (WEEKEND_DEEP_STUDY_COEFFICIENT=%.2f)", WeeklyLearningConfig.WEEKEND_DEEP_STUDY_COEFFICIENT));

        // 5) + 6) 效率链观测（B 均衡）
        printEfficiencyStats(b);

        // 7) + 8) NPC 分布与 Tier（B 均衡）
        printNpcDistribution(b);

        // 9) 玩家相对位置
        System.out.println("\n[玩家相对位置] classRank: A=%d B=%d C=%d D=%d E=%d".formatted(
            a.finalRank, b.finalRank, c.finalRank, d.finalRank, e.finalRank));

        System.out.println("\n=== BalanceSimulation 观察结束 (exit 0) ===");
    }

    // ==================== 场景导演 ====================

    interface Director {
        WeeklyPlan plan(GameEngine ge, int week);
        void study(GameEngine ge, int week, WeeklyPlan plan);   // 自习分配（可空=不分配）
        void weekend(GameEngine ge, int week, WeeklyPlan plan); // 周末行动
    }

    private static Director dA() {
        return new Director() {
            public WeeklyPlan plan(GameEngine ge, int week) {
                WeeklyPlan p = new WeeklyPlan();
                p.setStrategy(Strategy.RECOVERY); p.setLifeMode(LifeMode.OBSERVATION);
                p.setMainSubject(Subject.MATH); p.setKeepSubject(Subject.ENGLISH); p.setWeakSubject(Subject.HISTORY);
                return p;
            }
            public void study(GameEngine ge, int week, WeeklyPlan plan) { assignStudy(ge, week, i -> null, true); }
            public void weekend(GameEngine ge, int week, WeeklyPlan plan) {
                assignWeekend(ge, week, (d, s) -> List.of("补觉", "自由放松", "观察").get((week + s) % 3));
            }
        };
    }

    private static Director dB() {
        return new Director() {
            public WeeklyPlan plan(GameEngine ge, int week) {
                WeeklyPlan p = new WeeklyPlan();
                p.setStrategy(Strategy.STABLE); p.setLifeMode(LifeMode.STABLE_ROUTINE);
                List<Subject> cores = cores();
                // 真正的均衡：主/保/弱三科每周轮转，单一科目不会始终占满主修席位 → 不提前撞 saturation
                p.setMainSubject(cores.get(week % cores.size()));
                p.setKeepSubject(cores.get((week + 1) % cores.size()));
                p.setWeakSubject(cores.get((week + 2) % cores.size()));
                return p;
            }
            public void study(GameEngine ge, int week, WeeklyPlan plan) {
                List<Subject> cores = cores();
                assignStudy(ge, week, i -> cores.get(i % cores.size()), false); // 九科均分
            }
            public void weekend(GameEngine ge, int week, WeeklyPlan plan) {
                List<Subject> cores = cores();
                assignWeekend(ge, week, (d, s) ->
                    s % 2 == 0 ? cores.get((week + s) % cores.size()).getChineseName()  // 均分深度刷题
                               : List.of("错题回顾", "补觉").get((week + s) % 2));       // 恢复类
            }
        };
    }

    private static Director dBNoStudy() {
        return new Director() {
            public WeeklyPlan plan(GameEngine ge, int week) { return dB().plan(ge, week); }
            public void study(GameEngine ge, int week, WeeklyPlan plan) { assignStudy(ge, week, i -> null, true); } // 只休息/观察，无科目
            public void weekend(GameEngine ge, int week, WeeklyPlan plan) { dB().weekend(ge, week, plan); }
        };
    }

    private static Director dC() {
        return new Director() {
            public WeeklyPlan plan(GameEngine ge, int week) {
                WeeklyPlan p = new WeeklyPlan();
                p.setStrategy(Strategy.AGGRESSIVE); p.setLifeMode(LifeMode.STABLE_ROUTINE);
                p.setMainSubject(Subject.MATH); p.setKeepSubject(Subject.ENGLISH); p.setWeakSubject(Subject.PHYSICS);
                return p;
            }
            public void study(GameEngine ge, int week, WeeklyPlan plan) { assignStudy(ge, week, i -> Subject.MATH, false); }
            public void weekend(GameEngine ge, int week, WeeklyPlan plan) {
                assignWeekend(ge, week, (d, s) -> "数学");
            }
        };
    }

    private static Director dCRecovery() {
        return new Director() {
            public WeeklyPlan plan(GameEngine ge, int week) { return dC().plan(ge, week); }
            public void study(GameEngine ge, int week, WeeklyPlan plan) { dC().study(ge, week, plan); }
            public void weekend(GameEngine ge, int week, WeeklyPlan plan) {
                assignWeekend(ge, week, (d, s) -> List.of("补觉", "自由放松", "错题回顾").get(s % 3));
            }
        };
    }

    private static Director dD() {
        return new Director() {
            public WeeklyPlan plan(GameEngine ge, int week) {
                WeeklyPlan p = new WeeklyPlan();
                p.setStrategy(Strategy.RECOVERY); p.setLifeMode(LifeMode.STABLE_ROUTINE);
                List<Subject> weak = weakest(ge, 3); // 最弱3科
                p.setMainSubject(weak.get(0)); p.setKeepSubject(weak.size() > 1 ? weak.get(1) : Subject.ENGLISH);
                p.setWeakSubject(weak.size() > 2 ? weak.get(2) : Subject.HISTORY);
                return p;
            }
            public void study(GameEngine ge, int week, WeeklyPlan plan) {
                Subject w = weakestOne(ge);
                assignStudy(ge, week, i -> w, false);
            }
            public void weekend(GameEngine ge, int week, WeeklyPlan plan) {
                Subject w = weakestOne(ge);
                assignWeekend(ge, week, (d, s) -> w.getChineseName());
            }
        };
    }

    private static Director dE() {
        return new Director() {
            public WeeklyPlan plan(GameEngine ge, int week) {
                WeeklyPlan p = new WeeklyPlan();
                p.setStrategy(Strategy.AGGRESSIVE); p.setLifeMode(LifeMode.SPRINT);
                List<Subject> cores = cores();
                p.setMainSubject(cores.get(0)); p.setKeepSubject(cores.get(1)); p.setWeakSubject(cores.get(2));
                return p;
            }
            public void study(GameEngine ge, int week, WeeklyPlan plan) {
                List<Subject> cores = cores();
                assignStudy(ge, week, i -> cores.get((i + week) % cores.size()), false);
            }
            public void weekend(GameEngine ge, int week, WeeklyPlan plan) {
                List<Subject> cores = cores();
                assignWeekend(ge, week, (d, s) -> cores.get((s + week) % cores.size()).getChineseName());
            }
        };
    }

    // ==================== 运行 ====================

    static class ScenarioData {
        String name;
        double initAvgAbility, avgAbilityFinal, initMath, finalMath;
        Map<Subject, Double> finalAbility = new HashMap<>();
        double[] weekScore = new double[21];
        int finalRank;
        List<int[]> examWeeks = new ArrayList<>();              // {week, examTypeOrdinal}
        List<Double> examTotals = new ArrayList<>();
        List<Double> examExpected = new ArrayList<>();
        List<Double> npcMinAll = new ArrayList<>();
        List<Double> npcMeanAll = new ArrayList<>();
        List<Double> npcMedAll = new ArrayList<>();
        List<Double> npcMaxAll = new ArrayList<>();
        Map<StudentTier, List<Double>> tierScores = new EnumMap<>(StudentTier.class);
        List<double[]> effObs = new ArrayList<>();  // {week,base,effect,perturb,final,finalNeutral}
    }

    private static ScenarioData runScenario(String name, Director director) {
        GameEngine ge = new GameEngine(null, SEED);
        ScenarioData data = new ScenarioData();
        data.name = name;
        for (StudentTier t : StudentTier.values()) data.tierScores.put(t, new ArrayList<>());

        Student p = ge.getPlayer();
        data.initAvgAbility = avgAbility(ge);
        data.initMath = ability(ge, Subject.MATH);

        int totalWeeks = WeekCalendar.getTotalWeeks();
        int guard = 0;
        while (!ge.getGameState().isTermCompleted() && guard < totalWeeks + 2) {
            int week = ge.getGameState().getCurrentWeek();
            WeeklyPlan plan = director.plan(ge, week);
            ge.setPlayerPlan(plan);
            director.study(ge, week, plan);
            director.weekend(ge, week, plan);
            ExamType et = WeekCalendar.getExamType(week);
            ge.advance(0.0);
            data.weekScore[week] = p.getTotalScore();
            if (et != ExamType.NONE) {
                data.examWeeks.add(new int[]{week, et.ordinal()});
                data.examTotals.add(p.getTotalScore());
                data.examExpected.add(p.getLatestExamResult() != null ? p.getLatestExamResult().getExpectedTotal() : 0.0);
                // NPC 分布
                double[] npc = npcScores(ge);
                double[] mm = minMeanMedMax(npc);
                data.npcMinAll.add(mm[0]); data.npcMeanAll.add(mm[1]);
                data.npcMedAll.add(mm[2]); data.npcMaxAll.add(mm[3]);
                collectTierScores(ge, data.tierScores);
            }
            data.finalRank = p.getClassRank();
            guard++;
        }
        data.avgAbilityFinal = avgAbility(ge);
        data.finalMath = ability(ge, Subject.MATH);
        for (Subject s : Subject.coreSubjects()) data.finalAbility.put(s, ability(ge, s));
        data.effObs.addAll(ge.getPlayerEffObs());
        return data;
    }

    private static List<Subject> cores() { return new ArrayList<>(Arrays.asList(Subject.coreSubjects())); }

    private static double ability(GameEngine ge, Subject s) {
        return AcademicAbilityResolver.resolve(ge.getPlayer(), s, ExamType.MONTHLY);
    }

    private static double avgAbility(GameEngine ge) {
        double sum = 0; int n = 0;
        for (Subject s : Subject.coreSubjects()) { sum += ability(ge, s); n++; }
        return n > 0 ? sum / n : 0;
    }

    private static double ability(ScenarioData d, Subject s) {
        Double v = d.finalAbility.get(s);
        return v != null ? v : 0.0;
    }

    private static double[] npcScores(GameEngine ge) {
        List<Double> s = new ArrayList<>();
        for (Student st : ge.getAllStudents()) if (!st.isPlayer()) s.add(st.getTotalScore());
        double[] r = new double[s.size()];
        for (int i = 0; i < s.size(); i++) r[i] = s.get(i);
        return r;
    }

    private static double[] minMeanMedMax(double[] arr) {
        double[] copy = arr.clone();
        Arrays.sort(copy);
        double min = copy.length > 0 ? copy[0] : 0;
        double max = copy.length > 0 ? copy[copy.length - 1] : 0;
        double mean = 0; for (double v : copy) mean += v;
        mean = copy.length > 0 ? mean / copy.length : 0;
        double med = copy.length > 0 ? copy[copy.length / 2] : 0;
        return new double[]{min, mean, med, max};
    }

    private static void collectTierScores(GameEngine ge, Map<StudentTier, List<Double>> tierScores) {
        for (Student st : ge.getAllStudents()) {
            if (st.isPlayer()) continue;
            StudentTier t = EffectiveTierResolver.resolve(st);
            tierScores.computeIfAbsent(t, k -> new ArrayList<>()).add(st.getTotalScore());
        }
    }

    // ==================== 赋值工具 ====================

    private static void assignStudy(GameEngine ge, int week, java.util.function.Function<Integer, Subject> slotSubject, boolean restMode) {
        WeekTimetable tt = ge.getGameState().getWeekTimetable(week);
        PlayerWeekPlanState p = ge.getGameState().getWeekPlan(week);
        if (tt == null || p == null) return;
        int[] idx = {0};
        for (int d = 0; d < 5; d++) {
            DaySchedule ds = tt.getDay(d);
            if (ds == null) continue;
            int bi = 0;
            for (ClassBlock b : ds.getBlocks()) {
                if (b == null) { bi++; continue; }
                BlockType bt = b.getType();
                if (bt == BlockType.STUDY || bt == BlockType.FREE_TIME) {
                    if (restMode) p.setStudyChoice(d, bi, "观察");
                    else { Subject s = slotSubject.apply(idx[0]++); if (s != null) p.setStudyChoice(d, bi, s.getChineseName()); }
                }
                bi++;
            }
        }
    }

    private static void assignWeekend(GameEngine ge, int week, WeekendLabel f) {
        PlayerWeekPlanState p = ge.getGameState().getWeekPlan(week);
        if (p == null) return;
        String[] days = new String[]{"5", "6"};
        String[] periods = new String[]{"morning", "afternoon", "evening"};
        int slot = 0;
        for (String day : days) for (String per : periods) {
            p.setWeekendAction(Integer.parseInt(day), per, f.get(day, slot));
            slot++;
        }
    }
    interface WeekendLabel { String get(String day, int slot); }

    private static List<Subject> weakest(GameEngine ge, int n) {
        List<Subject> cores = cores();
        cores.sort(Comparator.comparingDouble(s -> -ability(ge, s)));
        List<Subject> weak = new ArrayList<>();
        for (int i = 0; i < Math.min(n, cores.size()); i++) weak.add(cores.get(cores.size() - 1 - i));
        return weak;
    }

    private static Subject weakestOne(GameEngine ge) {
        List<Subject> w = weakest(ge, 1);
        return w.isEmpty() ? Subject.ENGLISH : w.get(0);
    }

    // ==================== 打印 ====================

    private static void printScenarioTable(ScenarioData[] arr) {
        System.out.println("\n[1] 五策略概览  (avg能力=MONTHLY口径 resolve; rank=期末classRank)");
        System.out.println(String.format("%-16s %-8s %-8s %-12s %-12s %-8s", "Scenario", "W1分", "W20分",
            "W1 avg能力", "W20 avg能力", "W20rank"));
        for (ScenarioData d : arr) {
            System.out.println(String.format("%-16s %-8.1f %-8.1f %-12.2f %-12.2f %-8d",
                d.name, d.weekScore[1], d.weekScore[20], d.initAvgAbility, d.avgAbilityFinal, d.finalRank));
        }
        for (ScenarioData d : arr) {
            System.out.println("  " + d.name + " 各科final能力: ");
            for (Subject s : Subject.coreSubjects()) {
                System.out.printf("    %s=%.1f ", s.getChineseName(), d.finalAbility.getOrDefault(s, 0.0));
            }
            System.out.println();
        }
    }

    private static void printEfficiencyStats(ScenarioData d) {
        // obs: {week,base,effect,perturb,final,finalNeutral}
        List<double[]> obs = d.effObs;
        double pMin = 2, pMax = 0, pSum = 0;
        double fMin = 9, fMax = 0, fSum = 0;
        int hitMin = 0, hitMax = 0;
        double delSum = 0;
        for (double[] o : obs) {
            pMin = Math.min(pMin, o[3]); pMax = Math.max(pMax, o[3]); pSum += o[3];
            fMin = Math.min(fMin, o[4]); fMax = Math.max(fMax, o[4]); fSum += o[4];
            if (o[4] <= WeeklyLearningConfig.MIN_LEARNING_EFFICIENCY + 1e-6) hitMin++;
            if (o[4] >= WeeklyLearningConfig.MAX_LEARNING_EFFICIENCY - 1e-6) hitMax++;
            delSum += o[4] - o[5]; // perturbed - neutral
        }
        int n = Math.max(1, obs.size());
        System.out.println("\n[6] finalEfficiency 链（B均衡, " + n + "周）:");
        System.out.println(String.format("  perturbMultiplier min=%.3f max=%.3f avg=%.3f (理论范围 0.85~1.15, 均值1.0)",
            pMin, pMax, pSum / n));
        System.out.println(String.format("  finalEfficiency min=%.3f max=%.3f avg=%.3f 撞MIN数=%d 撞MAX数=%d (合法[%s,%s])",
            fMin, fMax, fSum / n, hitMin, hitMax,
            WeeklyLearningConfig.MIN_LEARNING_EFFICIENCY, WeeklyLearningConfig.MAX_LEARNING_EFFICIENCY));
        System.out.println(String.format("  perturbed-vs-neutral 每周 finalEff 平均差=%.4f（说明扰动制造波动但均值≈0）", delSum / n));
    }

    // ==================== 打印 NPC 分布与 Tier ====================

    private static void printNpcDistribution(ScenarioData b) {
        System.out.println("\n[7] NPC 六次正式考试分布 (min/mean/median/max)");
        System.out.println(String.format("  %-6s %-10s %-10s %-10s %-10s", "Week", "min", "mean", "median", "max"));
        for (int i = 0; i < b.examWeeks.size(); i++) {
            System.out.println(String.format("  %-6d %-10.1f %-10.1f %-10.1f %-10.1f",
                b.examWeeks.get(i)[0], b.npcMinAll.get(i), b.npcMeanAll.get(i), b.npcMedAll.get(i), b.npcMaxAll.get(i)));
        }
        System.out.println("\n[8] Tier 平均正式成绩（覆盖所有考试周）");
        for (StudentTier t : StudentTier.values()) {
            List<Double> l = b.tierScores.getOrDefault(t, new ArrayList<>());
            double mean = l.isEmpty() ? 0 : l.stream().mapToDouble(x -> x).average().orElse(0);
            System.out.println(String.format("  %-10s n=%2d mean=%.1f", t, l.size(), mean));
        }
    }
}