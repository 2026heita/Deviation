
package deviation;

import deviation.console.ConsoleRenderer;
import deviation.data.WeekCalendar;
import deviation.engine.*;
import deviation.model.GameState;
import deviation.model.Student;
import deviation.model.WeeklyPlan;

import java.util.Random;

public class TestConsoleGame {
    public static void main(String[] args) {
        System.out.println("=== 游戏初始化 ===");
        
        GameEngine gameEngine = new GameEngine();
        GameState gameState = gameEngine.getGameState();
        Random random = new Random();
        
        ConsoleRenderer.printGameStart();
        
        for (int week = 1; week <= WeekCalendar.getTotalWeeks(); week++) {
            ConsoleRenderer.printWeekHeader(week);
            
            WeeklyPlan plan = generateRandomPlan(gameEngine.getGrowthTreeEngine(), random);
            gameEngine.setPlayerPlan(plan);
            
            gameEngine.processCurrentWeek();
            
            ConsoleRenderer.printWeekSummary(week, gameState.getPlayer());
            ConsoleRenderer.printNpcUpdate(gameState.getAllStudents());
            
            ConsoleRenderer.printFeedback(FeedbackEngine.generateWeeklyFeedback(gameState.getPlayer(), week));
            
            if (week == WeekCalendar.getTotalWeeks()) {
                EndingEngine.EndingResult result = EndingEngine.calculateEnding(gameState);
                ConsoleRenderer.printEnding(result.type, result.report);
            }
        }
        
        System.out.println("\n=== 游戏结束 ===");
    }
    
    private static WeeklyPlan generateRandomPlan(GrowthTreeEngine growthTree, Random random) {
        WeeklyPlan plan = new WeeklyPlan();
        plan.setMainSubject(deviation.model.Subject.values()[random.nextInt(3)]);
        plan.setKeepSubject(deviation.model.Subject.values()[random.nextInt(3)]);
        plan.setWeakSubject(deviation.model.Subject.CHINESE);
        plan.setLifeMode(deviation.model.LifeMode.values()[random.nextInt(deviation.model.LifeMode.values().length)]);
        plan.setWeekendAction(deviation.model.WeekendAction.values()[random.nextInt(deviation.model.WeekendAction.values().length)]);
        
        String[] nodeIds = growthTree.getAllNodes().keySet().toArray(new String[0]);
        plan.setGrowthNodeId(nodeIds[random.nextInt(nodeIds.length)]);
        
        return plan;
    }
}

