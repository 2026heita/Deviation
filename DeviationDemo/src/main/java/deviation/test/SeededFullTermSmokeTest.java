package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.EndingEngine;
import deviation.engine.GameEngine;
import deviation.model.ExamType;
import deviation.model.Student;

import java.util.ArrayList;
import java.util.List;

/**
 * SeededFullTermSmokeTest：同 seed 完整学期可复现性运行检查（不启动 JavaFX）。
 *
 * 保证项（已建立）：
 *  - 同 seed → 相同开局 GameState（玩家/NPC 初始 ExamProfile / SubjectState / tier）。
 *  - 核心 6 通道（INITIALIZATION / EXAM / PERTURBATION / EVENT / MOBILITY / DISTRIBUTION）分通道隔离。
 *
 * 完整学期位级可复现性：
 *  - 运行 3 次同 seed 完整学期并输出 signature。
 *  - 若完全一致则报告"位级可复现"；否则报告差异（当前受部分 side-effect 反应系统仍使用未 seed 的 static Random 影响，
 *    属"统一 RNG"后续批收口项）。
 */
public class SeededFullTermSmokeTest {

    public static void main(String[] args) {
        System.out.println("=== SeededFullTermSmokeTest ===\n");
        long seed = 20260817L;

        // 1) 保证项：同 seed 开局一致
        SimulationOpening oa = opening(seed);
        SimulationOpening ob = opening(seed);
        if (!oa.equals(ob)) throw new AssertionError("同 seed 开局状态不一致（初始化未复用 seed）");
        System.out.println("  同 seed 开局状态一致 ✓");

        // 2) 完整学期 3 次同 seed（严格完全一致，含 NPC 最终分）
        SimulationSignature a = run(seed);
        SimulationSignature b = run(seed);
        SimulationSignature c = run(seed);
        System.out.println("  [同seed] run1=" + a);
        System.out.println("  [同seed] run2=" + b);
        System.out.println("  [同seed] run3=" + c);
        if (!a.equals(b) || !a.equals(c)) {
            String diff = diffNpc(a, b);
            throw new AssertionError("同 seed 三次 signature 未完全一致（严格要求：含考试 total 与所有 NPC 最终分）。\n  run1=" + a + "\n  run2=" + b + "\n  NPC差异: " + diff);
        }
        System.out.println("  同 seed 三次 signature 完全一致 ✓");

        // 3) 不同 seed 应产生差异（开局层面已保证）
        SimulationSignature d = run(111L);
        SimulationSignature e = run(222L);
        boolean openDiff = opening(111L).differsFrom(opening(222L));
        System.out.println("  [seed=111] initDiff vs 222 = " + openDiff + " | full=" + d);
        System.out.println("  [seed=222] full=" + e);
        if (!openDiff) throw new AssertionError("不同 seed 开局应存在差异");

        // 4) 同 seed 两个 GameEngine 交错推进 == 独立完整运行（抓 shared static RNG 跨实例污染）
        SimulationSignature inter = runInterleaved(seed);
        if (!a.equals(inter)) {
            throw new AssertionError("交错推进结果与独立运行不一致（存在跨 GameEngine 污染）。\n  a=" + a + "\n  inter=" + inter + "\n  " + diffNpc(a, inter));
        }
        System.out.println("  交错推进(X2) 与独立运行一致 ✓");

        System.out.println("\n=== SeededFullTermSmokeTest OK (exit 0) ===");
    }

    /** 两个同 seed GameEngine 交错推进（A1,B1,A2,B2,...），与独立 run(seed) 比较。 */
    private static SimulationSignature runInterleaved(long seed) {
        GameEngine x = new GameEngine(null, seed);
        GameEngine y = new GameEngine(null, seed);
        int total = WeekCalendar.getTotalWeeks();
        List<Double> examTotals = new ArrayList<>();
        int guard = 0;
        while (!x.getGameState().isTermCompleted() && !y.getGameState().isTermCompleted() && guard < total + 5) {
            // 推进 x 前记录其本周考试类型（advance 内会写回该周考试成绩）
            int xWeek = x.getGameState().getCurrentWeek();
            ExamType xEt = WeekCalendar.getExamType(xWeek);
            x.advance(0.0);
            if (xEt != ExamType.NONE) examTotals.add(x.getPlayer().getTotalScore());
            y.advance(0.0);
            guard++;
        }
        Student p = x.getPlayer();
        List<Double> npcFinals = new ArrayList<>();
        for (Student s : x.getGameState().getAllStudents()) {
            if (!s.isPlayer()) npcFinals.add(s.getTotalScore());
        }
        EndingEngine.EndingResult ending = EndingEngine.calculateEnding(x.getGameState());
        return new SimulationSignature(examTotals, p.getTotalScore(), p.getClassRank(), p.getSchoolRank(),
            ending != null && ending.type != null ? ending.type.name() : "NONE", npcFinals);
    }

    private static SimulationOpening opening(long seed) {
        GameEngine ge = new GameEngine(null, seed);
        Student p = ge.getPlayer();
        List<Double> ability = new ArrayList<>();
        for (deviation.model.Subject s : deviation.model.Subject.coreSubjects()) {
            ability.add(p.getExamProfile().getAbility(s));
        }
        return new SimulationOpening(p.getTotalScore(), p.getClassRank(), ability);
    }

    private static SimulationSignature run(long seed) {
        GameEngine ge = new GameEngine(null, seed);
        return signOf(ge);
    }

    private static SimulationSignature signOf(GameEngine ge) {
        int total = WeekCalendar.getTotalWeeks();
        List<Double> examTotals = new ArrayList<>();
        int guard = 0;
        while (!ge.getGameState().isTermCompleted() && guard < total + 5) {
            int week = ge.getGameState().getCurrentWeek();
            ExamType et = WeekCalendar.getExamType(week);
            ge.advance(0.0);
            if (et != ExamType.NONE) examTotals.add(ge.getPlayer().getTotalScore());
            guard++;
        }
        Student p = ge.getPlayer();
        List<Double> npcFinals = new ArrayList<>();
        for (Student s : ge.getGameState().getAllStudents()) {
            if (!s.isPlayer()) npcFinals.add(s.getTotalScore());
        }
        EndingEngine.EndingResult ending = EndingEngine.calculateEnding(ge.getGameState());
        return new SimulationSignature(examTotals, p.getTotalScore(), p.getClassRank(), p.getSchoolRank(),
            ending != null && ending.type != null ? ending.type.name() : "NONE", npcFinals);
    }

    static final class SimulationOpening {
        final double totalScore;
        final int classRank;
        final List<Double> ability;
        SimulationOpening(double totalScore, int classRank, List<Double> ability) {
            this.totalScore = totalScore; this.classRank = classRank; this.ability = new ArrayList<>(ability);
        }
        boolean equals(SimulationOpening o) {
            if (classRank != o.classRank || Math.abs(totalScore - o.totalScore) > 1e-6) return false;
            if (ability.size() != o.ability.size()) return false;
            for (int i = 0; i < ability.size(); i++) if (Math.abs(ability.get(i) - o.ability.get(i)) > 1e-6) return false;
            return true;
        }
        boolean differsFrom(SimulationOpening o) { return !equals(o); }
    }

    static final class SimulationSignature {
        final List<Double> examTotals;
        final double finalScore;
        final int classRank;
        final int schoolRank;
        final String ending;
        final List<Double> npcFinals;
        SimulationSignature(List<Double> examTotals, double finalScore, int classRank, int schoolRank, String ending, List<Double> npcFinals) {
            this.examTotals = new ArrayList<>(examTotals);
            this.finalScore = finalScore; this.classRank = classRank; this.schoolRank = schoolRank; this.ending = ending;
            this.npcFinals = new ArrayList<>(npcFinals);
        }
        boolean equals(SimulationSignature o) {
            if (classRank != o.classRank || schoolRank != o.schoolRank) return false;
            if (!ending.equals(o.ending)) return false;
            if (Math.abs(finalScore - o.finalScore) > 1e-6) return false;
            if (examTotals.size() != o.examTotals.size()) return false;
            for (int i = 0; i < examTotals.size(); i++) if (Math.abs(examTotals.get(i) - o.examTotals.get(i)) > 1e-6) return false;
            if (npcFinals.size() != o.npcFinals.size()) return false;
            for (int i = 0; i < npcFinals.size(); i++) if (Math.abs(npcFinals.get(i) - o.npcFinals.get(i)) > 1e-6) return false;
            return true;
        }
        @Override public String toString() {
            return "{final=" + (long) finalScore + " classRank=" + classRank + " schoolRank=" + schoolRank
                + " ending=" + ending + " exams=" + examTotals + " npc=" + npcFinals + "}";
        }
    }

    /** 返回两条 signature 首个不同 NPC 分数片段（诊断用）。 */
    private static String diffNpc(SimulationSignature a, SimulationSignature b) {
        if (a.examTotals.size() != b.examTotals.size()) return "exam 数量不同";
        for (int i = 0; i < a.examTotals.size(); i++) {
            if (Math.abs(a.examTotals.get(i) - b.examTotals.get(i)) > 1e-6) {
                return "exam[" + i + "] " + a.examTotals.get(i) + " vs " + b.examTotals.get(i);
            }
        }
        int n = Math.min(a.npcFinals.size(), b.npcFinals.size());
        for (int i = 0; i < n; i++) {
            if (Math.abs(a.npcFinals.get(i) - b.npcFinals.get(i)) > 1e-6) {
                return "npc[" + i + "] " + a.npcFinals.get(i) + " vs " + b.npcFinals.get(i);
            }
        }
        return "size差 npc " + a.npcFinals.size() + " vs " + b.npcFinals.size();
    }
}