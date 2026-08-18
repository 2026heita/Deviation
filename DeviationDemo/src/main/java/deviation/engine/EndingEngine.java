package deviation.engine;

import deviation.config.EndingConfig;
import deviation.data.WeekCalendar;
import deviation.model.ExamResult;
import deviation.model.GameState;
import deviation.model.Student;
import deviation.util.ExamScoreRules;

import java.util.List;

public class EndingEngine {
    
    public static class EndingResult {
        public EndingType type;
        public String report;
        
        public EndingResult(EndingType type, String report) {
            this.type = type;
            this.report = report;
        }
    }

    public enum EndingType {
        STABLE_UP("稳定上浮"),
        LOW_RECOVERY("低位修复"),
        COST_VICTORY("代价型胜利"),
        STAGNATION("停滞期"),
        HIGH_PRESSURE_CRASH("高压崩盘"),
        SELF_NARRATIVE_BREAK("自我叙事崩坏"),
        POTENTIAL_UNFULFILLED("潜力未兑现"),
        SLOW_UP("缓慢上浮");

        private final String name;
        EndingType(String name) { this.name = name; }
        public String getName() { return name; }
    }

    private int initialClassRank;
    private int initialSchoolRank;

    public void setInitialRanks(int classRank, int schoolRank) {
        this.initialClassRank = classRank;
        this.initialSchoolRank = schoolRank;
    }

    // ==================== 正式结算准入 ====================

    /** 是否允许正式结算：termCompleted 且 currentWeek == 学期总周数 */
    public static boolean isEligibleForEnding(GameState gameState) {
        return gameState != null
            && gameState.isTermCompleted()
            && gameState.getCurrentWeek() == WeekCalendar.getTotalWeeks();
    }

    /**
     * 校验成绩一致：必须存在最终正式 ExamResult，且其周次=总周数，且 totalScore 一致。
     * 不一致属于内部状态错误，明确拒绝（不静默择大）。
     */
    public static void validateScoreConsistency(Student player) {
        ExamResult examResult = player.getLatestExamResult();
        if (examResult == null) {
            throw new IllegalStateException("Ending: 缺失最终正式 ExamResult，无法结算");
        }
        if (examResult.getExamWeek() != WeekCalendar.getTotalWeeks()) {
            throw new IllegalStateException("Ending: 最终 ExamResult 周次=" + examResult.getExamWeek()
                + " 应为总周数 " + WeekCalendar.getTotalWeeks());
        }
        double mismatch = Math.abs(player.getTotalScore() - examResult.getTotalScore());
        if (mismatch > 1e-6) {
            throw new IllegalStateException("Ending: totalScore 与最终 ExamResult 不一致: total="
                + player.getTotalScore() + ", exam=" + examResult.getTotalScore()
                + "（内部状态错误，不允许生成 Ending）");
        }
    }

    /** 成绩比例 = finalScore / maxTotal（0~1） */
    public static double scoreRatio(Student player, double maxTotal) {
        return maxTotal > 0 ? player.getTotalScore() / maxTotal : 0.0;
    }

    public EndingType evaluateEnding(Student player, List<Student> allStudents) {
        double maxTotal = ExamScoreRules.getMaxTotal();
        double scoreRatio = scoreRatio(player, maxTotal);
        int classRank = player.getClassRank();
        int classRankChange = initialClassRank - classRank;
        double fatigue = player.getFatigue();
        double emotion = player.getEmotion();
        double confidence = player.getConfidence();
        double selfConsistency = player.getSelfConsistency();

        if (fatigue >= 85 && emotion <= 30) return EndingType.HIGH_PRESSURE_CRASH;
        if (confidence <= 25 && selfConsistency <= 30) return EndingType.SELF_NARRATIVE_BREAK;
        if (scoreRatio >= EndingConfig.EXCELLENT_RATIO && classRank <= 3 && fatigue < 60) return EndingType.STABLE_UP;
        if (scoreRatio >= EndingConfig.GOOD_RATIO && classRankChange >= 2 && emotion >= 50) return EndingType.LOW_RECOVERY;
        if (scoreRatio >= EndingConfig.COST_RATIO && fatigue >= 70) return EndingType.COST_VICTORY;
        if (classRankChange >= -1 && classRankChange <= 1 && fatigue >= 40 && fatigue <= 60) return EndingType.STAGNATION;
        if (scoreRatio < EndingConfig.RISK_RATIO && confidence >= 60) return EndingType.POTENTIAL_UNFULFILLED;
        return EndingType.SLOW_UP;
    }

    public String generateEndingReport(Student player, EndingType ending) {
        int totalWeeks = WeekCalendar.getTotalWeeks();
        double maxTotal = ExamScoreRules.getMaxTotal();

        StringBuilder sb = new StringBuilder();
        sb.append("\n【第 ").append(totalWeeks).append(" 周学期结算】\n\n");
        sb.append("阶段评价：").append(ending.getName()).append("\n\n");

        sb.append("依据：\n");
        sb.append(String.format("- 初始班排：第%d名\n", initialClassRank));
        sb.append(String.format("- 最终班排：第%d名\n", player.getClassRank()));
        int change = initialClassRank - player.getClassRank();
        String arrow = change > 0 ? "↑" + change : (change < 0 ? "↓" + (-change) : "→");
        sb.append(String.format("- 排名变化：%s\n", arrow));
        sb.append(String.format("- 最终校排（估算）：第%d名\n", player.getSchoolRank()));
        sb.append(String.format("- 最终总分：%.0f / %.0f\n", player.getTotalScore(), maxTotal));
        sb.append(String.format("- 疲劳：%.0f\n", player.getFatigue()));
        sb.append(String.format("- 情绪：%.0f\n", player.getEmotion()));
        sb.append(String.format("- 自信：%.0f\n", player.getConfidence()));
        sb.append(String.format("- 自我一致性：%.0f\n\n", player.getSelfConsistency()));

        sb.append("系统判断：\n");
        sb.append(buildReasoning(ending, player, totalWeeks));

        return sb.toString();
    }

    private String buildReasoning(EndingType ending, Student player, int totalWeeks) {
        double fatigue = player.getFatigue();
        double emotion = player.getEmotion();
        int change = initialClassRank - player.getClassRank();

        switch (ending) {
            case STABLE_UP:
                return "你完成了排名上浮" + (change > 0 ? " " + change + " 位" : "") +
                        "，状态回报与投入基本成正比。" +
                        (fatigue > 45 ? " 疲劳有所累积，但仍在可控范围内。" : " 状态管理也处于合理水平。") + "\n" +
                        "这个评价意味着策略和执行的匹配度较高。\n" +
                        "不过需要注意，稳步上升的前提是状态的可维持性——下一阶段继续保持同样的节奏即可。";

            case LOW_RECOVERY:
                return "你从相对低位完成了修复，排名" + (change > 0 ? "上升 " + change + " 位" : "变化不大") +
                        "。这个阶段更接近低位修复，而不是失败。\n" +
                        "修复过程没有造成明显的状态代价" +
                        (emotion >= 50 ? "，情绪也在恢复过程中。" : "。") + "\n" +
                        "但修复需要时间，短期内的进步往往伴随后续的瓶颈。不建议因为初步成效而过度扩张学习量。";

            case COST_VICTORY:
                return "分数确实提升了，总分的增长是真实的。\n" +
                        "但代价主要转移到了疲劳上（" + fatigue + "）。当前结果有效，但不可持续。\n" +
                        "如果继续以疲劳为代价推进，" + (totalWeeks > 6 ? "期中后的延续性将成为问题。" : "后续延续性将成为问题。") + "\n" +
                        "建议尽快进入恢复周期，避免状态进一步恶化。";

            case STAGNATION:
                return "第 " + totalWeeks + " 周结束时，排名变化几乎为零。\n" +
                        "这不是退步，但也不是进步——现有策略已经达到当前水平的极限。\n" +
                        "停滞期的关键问题不是努力不够，而是路径选择需要调整。\n" +
                        "建议审视自己的主攻方向和科目分配策略。";

            case HIGH_PRESSURE_CRASH:
                return "高压模式在本阶段造成了明确的状态代价。疲劳（" + fatigue +
                        "）和情绪（" + emotion + "）的双重指标都指向\"不可持续\"。\n" +
                        "这种情况下，即使短期成绩有亮点，也属于不可复现的结果。\n" +
                        "最优先的事项不是追赶排名，而是恢复基础状态。\n" +
                        "建议下一阶段必须降低强度，进入强制休息期。";

            case SELF_NARRATIVE_BREAK:
                return "自我一致性已经很低了——你对自己的认知和实际表现产生了明显落差。\n" +
                        "这种情况下最危险的不是成绩本身，而是自我欺骗的可能性。\n" +
                        "当前排名比预期低，但自信仍在，这种组合说明策略或执行力出了问题。\n" +
                        "建议降低预期，接受现实，重新制定可达成的阶段性目标。";

            case POTENTIAL_UNFULFILLED:
                return "你的状态数据（自信 " + player.getConfidence() + "）表明你相信自己有能力，\n" +
                        "但最终总分（" + String.format("%.0f", player.getTotalScore()) +
                        "）没有反映这种预期。\n" +
                        "这种落差通常意味着策略选择或执行过程中出现了明显缺口，而不是能力问题。\n" +
                        "建议系统复盘本阶段的每次选择，找出哪些决策没有产生预期效果。";

            case SLOW_UP:
                return "进步缓慢——但确实在进步。\n" +
                        "这种模式最考验耐心和节奏把控：缓慢上浮不等于失败，而是最现实的增长路径。\n" +
                        (change > 0 ? "排名 " + change + " 位的上升虽然不快，\n" : "") +
                        "但比快速冲刺的风险要低得多。\n" +
                        "建议保持当前节奏，不要因为进步慢就急于切换策略。";

            default:
                return "第 " + totalWeeks + " 周结束，学期评价已生成。请查看关键数据自行判断本学期的表现。";
        }
    }
    
    /**
     * 正式结算入口：要求 termCompleted && currentWeek == 总周数，并校验成绩一致。
     */
    public static EndingResult calculateEnding(GameState gameState) {
        if (!isEligibleForEnding(gameState)) {
            throw new IllegalStateException("Ending 仅在学期完成后结算（termCompleted && currentWeek=="
                + WeekCalendar.getTotalWeeks() + "）；当前 termCompleted="
                + (gameState != null ? gameState.isTermCompleted() : "null"));
        }
        EndingEngine engine = new EndingEngine();
        Student player = gameState.getPlayer();
        validateScoreConsistency(player);
        engine.setInitialRanks(6, 300);
        EndingType type = engine.evaluateEnding(player, gameState.getAllStudents());
        String report = engine.generateEndingReport(player, type);
        return new EndingResult(type, report);
    }
}