
package deviation.console;

import deviation.data.WeekCalendar;
import deviation.engine.EndingEngine;
import deviation.engine.FeedbackEngine;
import deviation.engine.InformationUnlockEngine;
import deviation.model.*;

import java.util.List;

public class ConsoleRenderer {

    public static void printWeekHeader(int week) {
        System.out.println("\n");
        System.out.println("=".repeat(50));
        System.out.println(String.format("      第 %d 周 - %s", week, WeekCalendar.getWeekDescription(week)));
        System.out.println("=".repeat(50));
    }

    public static void printPlayerStatus(Student player) {
        System.out.println("\n--- 当前状态 ---");
        System.out.println(String.format("疲劳度: %d/100", player.getFatigue()));
        System.out.println(String.format("情绪: %d/100", player.getEmotion()));
        System.out.println(String.format("自信: %d/100", player.getConfidence()));
        System.out.println(String.format("自我一致性: %d/100", player.getSelfConsistency()));
    }

    public static void printSubjectScores(Student student) {
        System.out.println("\n--- 科目分数 ---");
        for (Subject s : Subject.values()) {
            SubjectState state = student.getSubjectState(s);
            System.out.println(String.format("  %s: %.1f", s.getName(), state.getCurrentScore()));
        }
        PerceptionLayer.PerceptionResult pr = PerceptionLayer.calculate(student);
        System.out.println(String.format("  总分: %.1f / 900", pr.getMidpoint()));
    }

    public static void printRankings(Student player) {
        System.out.println("\n--- 排名 ---");
        System.out.println(String.format("班排: 第%d名 (上次: 第%d名)", player.getClassRank(), player.getLastClassRank()));
        System.out.println(String.format("校排: 第%d名 (上次: 第%d名)", player.getSchoolRank(), player.getLastSchoolRank()));
    }

    public static void printFeedback(List<String> feedback) {
        System.out.println("\n" + "-".repeat(50));
        for (String line : feedback) {
            System.out.println(line);
        }
        System.out.println("-".repeat(50));
    }

    public static void printEnding(EndingEngine.EndingType ending, String report) {
        System.out.println("\n");
        System.out.println("=".repeat(50));
        System.out.println("         阶段结算 - 第" + WeekCalendar.getTotalWeeks() + "周结束");
        System.out.println("=".repeat(50));
        System.out.println(report);
    }

    public static void printGameStart() {
        System.out.println("\n");
        System.out.println("=".repeat(50));
        System.out.println("     中国高中成长策略模拟 Demo");
        System.out.println("=".repeat(50));
        System.out.println("游戏说明:");
        System.out.println("- 共" + WeekCalendar.getTotalWeeks() + "周，每周进行策略选择");
        System.out.println("- 影响学习效率、状态和排名");
        System.out.println("- 第" + WeekCalendar.getTotalWeeks() + "周将给出阶段评价");
        System.out.println("- 输出风格: 冷静、克制、现实主义");
        System.out.println("- 同学信息会随时间逐渐解锁");
        System.out.println("=".repeat(50));
    }

    public static void printWeekSummary(int week, Student player) {
        System.out.println("\n" + "=".repeat(50));
        System.out.println(String.format("第 %d 周结束", week));
        System.out.println("=".repeat(50));
        printSubjectScores(player);
        printRankings(player);
        printPlayerStatus(player);
    }

    public static void printNpcUpdate(List<Student> npcs) {
        System.out.println("\n--- NPC动态 ---");
        for (Student npc : npcs) {
            if (!npc.isPlayer()) {
                String displayName = npc.getDisplayName();
                String personality = npc.getPersonalityDescription();
                boolean canPredict = InformationUnlockEngine.canPredictNpc(npc);
                
                if (npc.getInfoUnlockPhase() >= 1) {
                    int rankChange = npc.getLastClassRank() - npc.getClassRank();
                    String changeStr = rankChange > 0 ? "↑" + rankChange : (rankChange < 0 ? "↓" + (-rankChange) : "→");
                    PerceptionLayer.PerceptionResult pr = PerceptionLayer.calculate(npc);
                    System.out.println(String.format("  %s (%s): 班排%s 总分%.0f",
                            displayName, personality, changeStr, pr.getMidpoint()));
                } else {
                    System.out.println(String.format("  %s: 尚未熟悉", displayName));
                }
            }
        }
    }
}

