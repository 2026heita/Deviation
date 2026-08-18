package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.EndingEngine;
import deviation.engine.GameEngine;
import deviation.engine.SnapshotService;
import deviation.model.GameState;
import deviation.model.GrowthNode;
import deviation.model.snapshot.GameSnapshot;

import java.util.Map;

/**
 * SnapshotIntegrationSmokeTest：Save → Load → Continue 真实学期运行。
 *
 * 流程：新局 → 推到 Week8（保存前主动制造 research runtime state）→ capture → restore 全新 GameEngine
 *      → 校验 research state 一致 → 从 Week8 推到学期末 → Ending。
 * 因未统一 RNG，不要求与未中断 run 逐位一致；只要求状态合法、能继续、能结束、无 Week21、research 不丢。
 */
public class SnapshotIntegrationSmokeTest {

    public static void main(String[] args) {
        int runs = 3;
        int failed = 0;
        System.out.println("=== SnapshotIntegrationSmokeTest ===");
        for (int run = 1; run <= runs; run++) {
            try {
                runOne(run);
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
        GameEngine ge = new GameEngine();

        // 推到 Week8
        int saveWeek = 8;
        while (ge.getCurrentWeek() < saveWeek) ge.advance(0.0);

        // 保存前制造至少一个 research runtime state（避免只测"树为空"）
        int savedResearchNodes = manufactureResearchState(ge);

        GameSnapshot snap = SnapshotService.capture(ge);
        GameEngine restored = SnapshotService.restore(snap);
        int restoredWeek = restored.getCurrentWeek();

        // load 后立即校验 research state before == after
        verifyResearchState(ge, restored, savedResearchNodes, run);

        // 继续推到学期末
        int guard = 0;
        while (!restored.getGameState().isTermCompleted() && guard < 30) {
            restored.advance(0.0);
            guard++;
        }

        GameState gs = restored.getGameState();
        int finalWeek = gs.getCurrentWeek();
        if (!gs.isTermCompleted()) throw new AssertionError("学期应完成");
        if (finalWeek != WeekCalendar.getTotalWeeks()) throw new AssertionError("finalWeek=" + finalWeek);
        if (gs.getWeekTimetable(WeekCalendar.getTotalWeeks() + 1) != null)
            throw new AssertionError("不应存在 Week" + (WeekCalendar.getTotalWeeks() + 1) + " 课表");

        var player = gs.getPlayer();
        if (player.getLatestExamResult() == null) throw new AssertionError("最终 ExamResult 缺失");
        if (Math.abs(player.getTotalScore() - player.getLatestExamResult().getTotalScore()) > 1e-6)
            throw new AssertionError("totalScore mismatch");
        if (player.getClassRank() <= 0 || player.getSchoolRank() <= 0)
            throw new AssertionError("rank 非法");
        EndingEngine.EndingResult ending = EndingEngine.calculateEnding(gs);

        System.out.printf("  [run-%d] saveWeek=%d restoredWeek=%d finalWeek=%d termCompleted=%s ending=%s"
                + " savedResearchNodes=%d restoredResearchNodes=%d%n",
            run, saveWeek, restoredWeek, finalWeek, gs.isTermCompleted(), ending.type,
            savedResearchNodes, countResearchNodes(restored));
    }

    /** 制造至少一个 research runtime state：推进部分 observation / method 节点进度。返回被推进的节点数。 */
    private static int manufactureResearchState(GameEngine ge) {
        int count = 0;
        GrowthNode obs = advanceFirstPrereqFree(ge.getObservationTreeEngine());
        if (obs != null) count++;
        GrowthNode mth = advanceFirstPrereqFree(ge.getMethodTreeEngine());
        if (mth != null) count++;
        return count;
    }

    private static GrowthNode advanceFirstPrereqFree(deviation.engine.ObservationTreeEngine e) {
        for (GrowthNode gn : e.getAllNodes().values()) {
            if (gn.getPrerequisites().isEmpty()) { gn.restoreProgress(1); return gn; }
        }
        return null;
    }

    private static GrowthNode advanceFirstPrereqFree(deviation.engine.MethodTreeEngine e) {
        for (GrowthNode gn : e.getAllNodes().values()) {
            if (gn.getPrerequisites().isEmpty()) { gn.restoreProgress(1); return gn; }
        }
        return null;
    }

    /** 校验 restore 后 research state 与 save 前完全一致（progress 不丢、不叠加、不生成事件）。 */
    private static void verifyResearchState(GameEngine before, GameEngine after, int made, int run) {
        Map<String, Integer> obsB = before.getObservationTreeEngine().exportResearchProgress();
        Map<String, Integer> obsA = after.getObservationTreeEngine().exportResearchProgress();
        Map<String, Integer> mthB = before.getMethodTreeEngine().exportResearchProgress();
        Map<String, Integer> mthA = after.getMethodTreeEngine().exportResearchProgress();
        if (!obsB.equals(obsA)) throw new AssertionError("observation research state 不匹配: " + run);
        if (!mthB.equals(mthA)) throw new AssertionError("method research state 不匹配: " + run);
        if (made > 0 && countProgress(obsA) + countProgress(mthA) < made)
            throw new AssertionError("research runtime 应在 load 后保留（before=" + made + "）");
    }

    private static int countResearchNodes(GameEngine e) {
        return countProgress(e.getObservationTreeEngine().exportResearchProgress())
            + countProgress(e.getMethodTreeEngine().exportResearchProgress());
    }

    private static int countProgress(Map<String, Integer> p) {
        int c = 0;
        for (int v : p.values()) if (v > 0) c++;
        return c;
    }
}