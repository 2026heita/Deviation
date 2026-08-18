package deviation.test;

import deviation.data.WeekCalendar;
import deviation.engine.EndingEngine;
import deviation.engine.GameEngine;
import deviation.model.GameState;
import deviation.model.Student;

/**
 * FullTermSmokeTest：真实推进完整学期（不打开 JavaFX Window）。
 *
 * 流程：DemoDataFactory → GameEngine → 逐周 advance → termCompleted → Ending
 * 每次运行通过 DemoDataFactory 重建初始 GameState，验证真实推进链在最终周不崩。
 */
public class FullTermSmokeTest {

    public static void main(String[] args) {
        int runs = 3;
        int failed = 0;

        System.out.println("=== FullTermSmokeTest ===");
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
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runOne(int run) {
        // GameEngine 构造函数已通过 DemoDataFactory 建立真实初始状态
        GameEngine ge = new GameEngine();

        int totalWeeks = WeekCalendar.getTotalWeeks();
        int guard = 0;

        while (!ge.getGameState().isTermCompleted() && guard < totalWeeks + 5) {
            ge.advance(0.0);
            guard++;
        }

        GameState gs = ge.getGameState();
        Student player = gs.getPlayer();

        if (!gs.isTermCompleted()) {
            throw new AssertionError("学期应完成，实际 termCompleted=false");
        }
        if (gs.getCurrentWeek() != totalWeeks) {
            throw new AssertionError("最终周应=" + totalWeeks + "，实际 currentWeek=" + gs.getCurrentWeek());
        }
        // 不存在 Week totalWeeks+1 的课表/计划
        if (gs.getWeekTimetable(totalWeeks + 1) != null) {
            throw new AssertionError("不应存在第 " + (totalWeeks + 1) + " 周课表");
        }
        if (gs.getWeekPlan(totalWeeks + 1) != null) {
            throw new AssertionError("不应存在第 " + (totalWeeks + 1) + " 周计划");
        }

        if (player.getLatestExamResult() == null) {
            throw new AssertionError("最终周缺失正式 ExamResult");
        }
        if (player.getLatestExamResult().getExamWeek() != totalWeeks) {
            throw new AssertionError("最终 ExamResult 周次=" + player.getLatestExamResult().getExamWeek()
                + " 应为 " + totalWeeks);
        }
        if (Math.abs(player.getTotalScore() - player.getLatestExamResult().getTotalScore()) > 1e-6) {
            throw new AssertionError("totalScore 与最终 ExamResult 不一致: "
                + player.getTotalScore() + " vs " + player.getLatestExamResult().getTotalScore());
        }

        // Ending 成功生成
        EndingEngine.EndingResult ending = EndingEngine.calculateEnding(gs);
        if (ending == null || ending.report == null || ending.report.isEmpty()) {
            throw new AssertionError("Ending 未成功生成");
        }

        if (player.getClassRank() <= 0 || player.getSchoolRank() <= 0) {
            throw new AssertionError("最终 rank 非法：class=" + player.getClassRank()
                + ", school=" + player.getSchoolRank());
        }

        System.out.printf("  [run-%d] finalWeek=%d finalScore=%.0f classRank=%d schoolRank=%d termCompleted=%s ending=%s%n",
            run, gs.getCurrentWeek(), player.getTotalScore(), player.getClassRank(),
            player.getSchoolRank(), gs.isTermCompleted(), ending.type);
    }
}