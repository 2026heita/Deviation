package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.EndingEngine;
import deviation.engine.GameEngine;
import deviation.engine.SnapshotService;
import deviation.model.ExamType;
import deviation.model.NpcPlanningStyle;
import deviation.model.Strategy;
import deviation.model.Student;
import deviation.model.WeeklyPlan;
import deviation.model.snapshot.GameSnapshot;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * NpcAiTermSmokeTest：完整学期运行，验证 NPC AI 每周进入正式周循环。
 *
 * 校验：
 * - 无 NPE / 非法科目 / 负权重 / 科目重复（main/keep/weak）+ 相克
 * - 计划权重由 Strategy 提供且非负、和≈1
 * - 非考试周 NPC official totalScore 不因 AI/Growth 改变（只有 ExamEngine 写回）
 * - 整学期 unique plan signatures > 1（抓"全班克隆"退化）
 * - Ending 正常、无 Week totalWeeks+1
 * - Snapshot round-trip 后 planning style 稳定（可确定性重建，无需 schema 升级）
 */
public class NpcAiTermSmokeTest {

    public static void main(String[] args) {
        int runs = 3;
        int failed = 0;
        System.out.println("=== NpcAiTermSmokeTest ===");
        for (int run = 1; run <= runs; run++) {
            try {
                runOne(run);
                System.out.println("Run " + run + ": OK");
            } catch (AssertionError e) {
                System.out.println("Run " + run + ": FAIL - " + e.getMessage());
                e.printStackTrace();
                failed++;
            } catch (Exception e) {
                System.out.println("Run " + run + ": ERROR - " + e);
                e.printStackTrace();
                failed++;
            }
        }
        System.out.println("\n=== 结果: " + (runs - failed) + "/" + runs + " OK ===");
        if (failed > 0) System.exit(1);
    }

    private static void runOne(int run) {
        GameEngine ge = new GameEngine(); // DemoDataFactory 初始状态
        int totalWeeks = WeekCalendar.getTotalWeeks();

        Set<String> signatures = new HashSet<>();

        int processed = 0;
        int guard = 0;
        while (!ge.getGameState().isTermCompleted() && processed < totalWeeks && guard < totalWeeks + 5) {
            int week = ge.getGameState().getCurrentWeek();   // 本次 advance 将处理的周
            boolean examWeek = WeekCalendar.getExamType(week) != ExamType.NONE;

            // 记录 advance 前每个 NPC 的官方分（非考试周不应被 AI/Growth 改变）
            Map<Student, Double> before = snapshotNpcScores(ge);

            ge.advance(0.0);

            // 采样本周计划（advance 后 currentPlan 即为刚处理周的计划）
            for (Student npc : nonPlayers(ge)) {
                WeeklyPlan plan = npc.getCurrentPlan();
                if (plan == null) throw new AssertionError("NPC 缺失本周计划 @Week" + week);
                if (plan.getMainSubject() == null || plan.getKeepSubject() == null
                        || plan.getWeakSubject() == null) {
                    throw new AssertionError("非法空科目 @Week" + week);
                }
                if (plan.getMainSubject() == plan.getKeepSubject()
                        || plan.getMainSubject() == plan.getWeakSubject()
                        || plan.getKeepSubject() == plan.getWeakSubject()) {
                    throw new AssertionError("科目重复 @Week" + week);
                }
                validateWeights(plan, week);
                signatures.add(signature(plan, npc));
            }

            // 非考试周：NPC official totalScore 不因 AI/Growth 改变
            if (!examWeek) {
                for (Map.Entry<Student, Double> e : before.entrySet()) {
                    double after = e.getKey().getTotalScore();
                    if (Math.abs(after - e.getValue()) > 1e-9) {
                        throw new AssertionError("非考试周 Week" + week + " totalScore 变化（AI/Growth 不应直接改分）："
                            + e.getKey().getName() + " " + e.getValue() + "→" + after);
                    }
                }
            }

            processed++;
            guard++;
        }

        int finalWeek = ge.getGameState().getCurrentWeek();
        if (!ge.getGameState().isTermCompleted()) throw new AssertionError("学期应完成");
        if (finalWeek != totalWeeks) throw new AssertionError("finalWeek=" + finalWeek);

        if (signatures.size() <= 1) {
            throw new AssertionError("整学期 unique plan 签名过少（" + signatures.size() + "），疑似全班克隆");
        }

        EndingEngine.EndingResult ending = EndingEngine.calculateEnding(ge.getGameState());
        if (ending == null || ending.type == null) throw new AssertionError("Ending 未生成");

        verifySnapshotStyleStable(ge);

        System.out.printf("  [run-%d] finalWeek=%d termCompleted=%s ending=%s uniquePlanSignatures=%d%n",
            run, finalWeek, ge.getGameState().isTermCompleted(), ending.type, signatures.size());
    }

    private static Map<Student, Double> snapshotNpcScores(GameEngine ge) {
        Map<Student, Double> m = new HashMap<>();
        for (Student s : nonPlayers(ge)) m.put(s, s.getTotalScore());
        return m;
    }

    private static java.util.List<Student> nonPlayers(GameEngine ge) {
        java.util.List<Student> out = new java.util.ArrayList<>();
        for (Student s : ge.getGameState().getAllStudents()) if (!s.isPlayer()) out.add(s);
        return out;
    }

    private static void validateWeights(WeeklyPlan plan, int week) {
        Strategy s = plan.getStrategy();
        if (s == null) throw new AssertionError("strategy 为空 @Week" + week);
        double mw = s.getMainWeight(), kw = s.getKeepWeight(), ww = s.getWeakWeight();
        if (mw < 0 || kw < 0 || ww < 0) throw new AssertionError("负权重 @Week" + week);
        if (Math.abs((mw + kw + ww) - 1.0) > 1e-9) throw new AssertionError("权重和≠1 @Week" + week);
        // main 权重在合法区间
        if (mw < 0.2 || mw > 0.7) {
            throw new AssertionError("main 权重越界 @Week" + week + " mw=" + mw);
        }
    }

    private static String signature(WeeklyPlan plan, Student npc) {
        return plan.getMainSubject().name() + "/" + plan.getKeepSubject().name()
            + "/" + plan.getWeakSubject().name() + "/"
            + NpcPlanningStyle.fromProfile(npc.getNpcProfile()).name();
    }

    private static void verifySnapshotStyleStable(GameEngine ge) {
        GameSnapshot snap = SnapshotService.capture(ge);
        GameEngine restored = SnapshotService.restore(snap);
        for (Student npc : ge.getGameState().getAllStudents()) {
            if (npc.isPlayer()) continue;
            NpcPlanningStyle before = NpcPlanningStyle.fromProfile(npc.getNpcProfile());
            Student rNpc = findByName(restored, npc.getName());
            if (rNpc == null) throw new AssertionError("restore 后找不到 NPC: " + npc.getName());
            NpcPlanningStyle after = NpcPlanningStyle.fromProfile(rNpc.getNpcProfile());
            if (before != after) {
                throw new AssertionError("planning style 经 snapshot 后漂移: " + npc.getName()
                    + " " + before + " -> " + after);
            }
        }
    }

    private static Student findByName(GameEngine ge, String name) {
        for (Student s : ge.getGameState().getAllStudents()) {
            if (s.getName().equals(name)) return s;
        }
        return null;
    }
}