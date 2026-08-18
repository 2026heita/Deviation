package deviation.engine;

import deviation.data.WeekCalendar;
import deviation.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class FeedbackEngine {

    private static final Random random = new Random();
    
    public static List<String> generateWeeklyFeedback(Student player, int week) {
        List<String> fb = new ArrayList<>();
        fb.add("");
        fb.add("【第 " + week + " 周反馈】");
        fb.add("");
        fb.add("状态：疲劳 " + (int)player.getFatigue() + "，情绪 " + (int)player.getEmotion());
        PerceptionLayer.PerceptionResult pr = PerceptionLayer.calculate(player, WeekCalendar.getExamType(week) != ExamType.NONE);
        fb.add("总分：" + String.format("[%.0f~%.0f]", pr.getMin(), pr.getMax()));
        return fb;
    }

    public static List<String> generateFullFeedback(Student player, List<Student> allStudents, int week, WeeklyPlan plan, GrowthTreeEngine gte) {
        List<String> fb = new ArrayList<>();
        ExamType examType = WeekCalendar.getExamType(week);

        fb.add("");
        fb.add("【第 " + week + " 周 " + (examType != ExamType.NONE ? examType.getName() : "周日志") + "】");
        fb.add("");

        if (week == 1 && examType == ExamType.BASELINE) {
            addBaselineFeedback(fb, player, allStudents);
        } else if (examType == ExamType.NONE) {
            addWeeklyLog(fb, player, plan, gte);
        } else {
            addScoreOverview(fb, player);
            addSubjectChanges(fb, player, plan);
            addStatusImpact(fb, player);
            addNpcChanges(fb, player, allStudents);
            addRiskWarnings(fb, player, week, plan);
        }
        return fb;
    }

    // ---- 周日志 (非考试周) ----
    private static void addWeeklyLog(List<String> fb, Student player, WeeklyPlan plan, GrowthTreeEngine gte) {
        fb.add("一、本周策略");
        fb.add("主攻：" + safeName(plan.getMainSubject()) + "，保底：" + safeName(plan.getKeepSubject())
                + "，补弱：" + safeName(plan.getWeakSubject()));
        fb.add("生活模式：" + safeName(plan.getLifeMode()));
        fb.add("周末行动：" + safeName(plan.getWeekendAction()));
        GrowthNode gn = gte != null && plan.getGrowthNodeId() != null ? gte.getAllNodes().get(plan.getGrowthNodeId()) : null;
        String nodeDisplay = gn != null ? gn.getName() + " (" + gn.getProgressWeeks() + "/" + gn.getRequiredWeeks() + ")"
                : (plan.getGrowthNodeId() != null ? plan.getGrowthNodeId() : "无");
        fb.add("成长研发：" + nodeDisplay);
        fb.add("");

        fb.add("二、本周变化");

        Subject main = plan.getMainSubject();
        if (main != null) {
            SubjectState ms = player.getSubjectState(main);
            String desc = describeSubjectChange(main, ms, true);
            fb.add("- 主攻科" + main.getName() + "：" + desc);
        }
        Subject keep = plan.getKeepSubject();
        if (keep != null) {
            SubjectState ks = player.getSubjectState(keep);
            String desc = describeSubjectChange(keep, ks, true);
            fb.add("- 保底科" + keep.getName() + "：" + desc);
        }
        Subject weak = plan.getWeakSubject();
        if (weak != null) {
            SubjectState ws = player.getSubjectState(weak);
            String desc = describeSubjectChange(weak, ws, true);
            fb.add("- 补弱科" + weak.getName() + "：" + desc);
        }

        fb.add("- 疲劳 " + player.getFatigue() + "，情绪 " + player.getEmotion());
        fb.add("");

        fb.add("三、风险提示");
        String risk = generateSingleRisk(player, plan);
        fb.add(risk);
    }

    // ---- 基础测评反馈 (第1周) ----
    private static void addBaselineFeedback(List<String> fb, Student player, List<Student> allStudents) {
        fb.add("本周为基础测评，当前数据用于建立初始基线，不代表策略收益。");
        fb.add("");

        fb.add("初始观测数据：");
        PerceptionLayer.PerceptionResult pr = PerceptionLayer.calculate(player, true);
        fb.add(String.format("总分：%.0f / 900（基线）", pr.getMidpoint()));
        fb.add(String.format("班排：第%d名（初始观测）", player.getClassRank()));
        fb.add(String.format("校排：第%d名（初始观测）", player.getSchoolRank()));
        fb.add("");

        fb.add("初始结构分析：");
        List<String> issues = new ArrayList<>();
        for (Subject s : Subject.values()) {
            if (!s.isCore()) continue;
            SubjectState st = player.getSubjectState(s);
            if (st.getProficiency() <= 40) {
                issues.add(s.getName() + "熟练度偏低（" + String.format("%.0f", st.getProficiency())
                        + "），短期考试手感不足。");
            } else if (st.getForgetting() >= 25) {
                issues.add(s.getName() + "遗忘压力偏高（" + String.format("%.0f", st.getForgetting())
                        + "），后续若不维护可能限制总分上限。");
            }
        }
        if (!issues.isEmpty()) {
            for (String issue : issues) fb.add("- " + issue);
        } else {
            fb.add("各科初始结构较为均衡。");
        }
        fb.add("");

        fb.add("状态概况：");
        fb.add(String.format("疲劳 %.0f，情绪 %.0f，自信 %.0f，一致性 %.0f",
                player.getFatigue(), player.getEmotion(),
                player.getConfidence(), player.getSelfConsistency()));
        fb.add("");

        fb.add("班级初始格局：");
        int count = 0;
        for (Student s : allStudents) {
            if (s.isPlayer()) continue;
            if (count >= 3) break;
            fb.add(String.format("- %s：第%d名（%s）",
                    s.getName(), s.getClassRank(),
                    s.getNpcProfile() != null ? s.getNpcProfile().getName() : "未知"));
            count++;
        }
        fb.add("");

        fb.add("下一阶段将应用策略选择，届时反馈将反映策略的实际效果。");
    }

    // ---- Section 1: 成绩概览 ----
    private static void addScoreOverview(List<String> fb, Student player) {
        fb.add("一、成绩概览");
        PerceptionLayer.PerceptionResult pr = PerceptionLayer.calculate(player, true);
        fb.add(String.format("总分：%.0f / 900", pr.getMidpoint()));

        int classChange = player.getLastClassRank() - player.getClassRank();
        String classArrow = classChange > 0 ? "↑" : (classChange < 0 ? "↓" : "→");
        fb.add(String.format("班排：第%d名，较上次 %s", player.getClassRank(), classArrow));

        int schoolChange = player.getLastSchoolRank() - player.getSchoolRank();
        String schoolArrow = schoolChange > 0 ? "↑" : (schoolChange < 0 ? "↓" : "→");
        fb.add(String.format("校排：第%d名，较上次 %s", player.getSchoolRank(), schoolArrow));
        fb.add("");
    }

    // ---- Section 2: 单科关键变化 ----
    private static void addSubjectChanges(List<String> fb, Student player, WeeklyPlan plan) {
        fb.add("二、单科关键变化");

        Subject bestSubj = null;
        double bestGain = Double.NEGATIVE_INFINITY;
        Subject worstSubj = null;
        double worstGain = Double.POSITIVE_INFINITY;
        Subject riskSubj = null;
        double maxRisk = -1;

        for (Subject s : Subject.values()) {
            SubjectState st = player.getSubjectState(s);
            double gain = st.getCurrentScore() - st.getLastScore();
            if (gain > bestGain) { bestGain = gain; bestSubj = s; }
            if (gain < worstGain) { worstGain = gain; worstSubj = s; }
            double risk = st.getForgetting() + (100 - st.getProficiency()) * 0.3;
            if (risk > maxRisk) { maxRisk = risk; riskSubj = s; }
        }

        if (bestSubj != null) {
            String reason = buildGainReason(player, bestSubj, plan);
            fb.add(String.format("- %s %.1f → %.1f（+%.1f）%s",
                    bestSubj.getName(),
                    player.getSubjectState(bestSubj).getLastScore(),
                    player.getSubjectState(bestSubj).getCurrentScore(),
                    bestGain, reason));
        }
        if (worstSubj != null && worstGain < 0) {
            String reason = buildLossReason(player, worstSubj, plan);
            fb.add(String.format("- %s %.1f → %.1f（%.1f）%s",
                    worstSubj.getName(),
                    player.getSubjectState(worstSubj).getLastScore(),
                    player.getSubjectState(worstSubj).getCurrentScore(),
                    worstGain, reason));
        }
        if (riskSubj != null) {
            SubjectState rs = player.getSubjectState(riskSubj);
            String riskDesc = buildRiskDesc(riskSubj, rs);
            fb.add(String.format("- 最大风险科目：%s。%s", riskSubj.getName(), riskDesc));
        }
        fb.add("");
    }

    private static String buildGainReason(Student player, Subject s, WeeklyPlan plan) {
        SubjectState st = player.getSubjectState(s);
        if (plan.getMainSubject() == s) {
            if (plan.getWeekendAction() == WeekendAction.DEEP_PRACTICE)
                return "。上涨来自连续主攻和深度刷题，熟练度提升明显。";
            return "。本周主攻带动掌握度和熟练度同步提升。";
        }
        if (plan.getWeakSubject() == s) {
            return "。补弱策略生效，基础漏洞正在逐步补上。";
        }
        if (plan.getKeepSubject() == s) {
            return "。保底维护持续发挥作用，避免了遗忘累积。";
        }
        if (st.getProficiency() >= 50) return "。熟练度基础较好，自然发挥稳定。";
        return "。涨幅来自掌握度提升和近期趋势修复。";
    }

    private static String buildLossReason(Student player, Subject s, WeeklyPlan plan) {
        SubjectState st = player.getSubjectState(s);
        if (st.getForgetting() >= 30 && st.getProficiency() <= 40)
            return "。遗忘压力累积且熟练度不足，短期发挥受限。";
        if (!s.isCore()) return "。作为背景科缺乏维护，自然衰减。";
        if (st.getForgetting() >= 30)
            return "。主要因为遗忘压力累积，且连续多周未作为主攻或保底。";
        if (st.getProficiency() <= 40)
            return "。熟练度低于40，短期发挥因手感不足而下行。";
        if (player.getFatigue() > 60)
            return "。高疲劳增加了考试随机波动，导致分值偏低。";
        if (plan.getMainSubject() != s && plan.getKeepSubject() != s && plan.getWeakSubject() != s)
            return "。连续未被选择维护，自然遗忘拉低了分数。";
        return "。下降幅度较小，属于正常波动。";
    }

    private static String buildRiskDesc(Subject s, SubjectState st) {
        StringBuilder sb = new StringBuilder();
        if (st.getForgetting() >= 30) sb.append("遗忘压力已达").append(String.format("%.0f", st.getForgetting())).append("，");
        if (st.getProficiency() <= 40) sb.append("熟练度仅").append(String.format("%.0f", st.getProficiency())).append("，");
        if (st.getTrend() <= -3) sb.append("近期趋势持续下滑，");
        if (sb.length() == 0) sb.append("当前无明显风险信号，");
        sb.append("需要关注后续维护。");
        return sb.toString();
    }

    // ---- Section 3: 状态影响 ----
    private static void addStatusImpact(List<String> fb, Student player) {
        fb.add("三、状态影响");
        double fatigue = player.getFatigue();
        double emotion = player.getEmotion();
        double confidence = player.getConfidence();
        double sc = player.getSelfConsistency();

        if (fatigue >= 70) {
            fb.add(String.format("- 疲劳 %.0f，已进入高风险区，本次考试随机波动扩大。", fatigue));
        } else if (fatigue >= 50) {
            fb.add(String.format("- 疲劳 %.0f，中等偏高，尚未影响发挥但已接近临界。", fatigue));
        } else {
            fb.add(String.format("- 疲劳 %.0f，处于安全区间，状态对考试影响有限。", fatigue));
        }

        if (emotion >= 80) {
            fb.add(String.format("- 情绪 %.0f 抵消了部分压力，但不能消除遗忘和熟练度问题。", emotion));
        } else if (emotion <= 35) {
            fb.add(String.format("- 情绪 %.0f 处于低位，学习效率已受影响，本次表现可能低于实际水平。", emotion));
        } else {
            fb.add(String.format("- 情绪 %.0f，正常区间，未对考试产生明显干扰。", emotion));
        }

        if (confidence >= 70) {
            fb.add(String.format("- 自信 %.0f，有助于稳定发挥，但需警惕过度乐观。", confidence));
        } else if (confidence <= 35) {
            fb.add(String.format("- 自信 %.0f 偏低，可能影响答题节奏和临场判断。", confidence));
        }

        if (sc <= 35) {
            fb.add(String.format("- 自我一致性 %.0f，出现叙事不稳——当前表现与自我认知产生明显差异。", sc));
        } else {
            fb.add(String.format("- 自我一致性 %.0f，当前策略仍能被解释和接受。", sc));
        }
        fb.add("");
    }

    // ---- Section 4: NPC变化 ----
    private static void addNpcChanges(List<String> fb, Student player, List<Student> allStudents) {
        fb.add("四、NPC变化");

        List<Student> npcs = new ArrayList<>();
        for (Student s : allStudents) if (!s.isPlayer()) npcs.add(s);

        npcs.sort((a, b) -> {
            int ca = a.getLastClassRank() - a.getClassRank();
            int cb = b.getLastClassRank() - b.getClassRank();
            return Integer.compare(cb, ca);
        });

        int count = 0;
        for (Student n : npcs) {
            if (count >= 3) break;
            int change = n.getLastClassRank() - n.getClassRank();
            if (Math.abs(change) >= 1) {
                String text = buildNpcDescription(n, change);
                fb.add("- " + text);
                count++;
            }
        }
        if (count == 0) fb.add("- 本周NPC排名无显著变化。");
        fb.add("");
    }

    private static String buildNpcDescription(Student n, int change) {
        String verb = change > 0 ? "升至第" : "降至第";
        NpcProfile profile = n.getNpcProfile();
        double fatigue = n.getFatigue();
        String name = n.getName();

        switch (profile) {
            case STABLE_TOP:
                return name + verb + n.getClassRank() + "。稳定性继续兑现，波动在预期范围内。";
            case MATH_MONSTER:
                return name + verb + n.getClassRank() + "。数学优势仍是核心驱动，但其他科目表现一般。";
            case ENGLISH_STABLE:
                return name + verb + n.getClassRank() + "。英语稳定输出，总分结构偏向语言类科目。";
            case PHYSICS_TALENT:
                return name + verb + n.getClassRank() + "。物理单科突出，但总分结构偏单科驱动。";
            case HISTORY_LATE_BLOOMER:
                return name + verb + n.getClassRank() + "。历史后劲开始释放，但整体仍处于上升通道初期。";
            case HIGH_PRESSURE_SPRINTER:
                return name + verb + n.getClassRank()
                        + (fatigue > 60 ? "。冲刺模式带来名次变化，高疲劳是明确的代价。" : "。冲刺效率仍在可维持范围内。");
            case HIDDEN_WORKER:
                return name + verb + n.getClassRank() + "。变动幅度异常，可能存在未被观察到的高强度投入。";
            case SLACKER_SWING:
                return name + verb + n.getClassRank() + "。波动符合预期，策略不连续导致排名不稳定。";
            case FAMILY_PRESSURE:
                return name + verb + n.getClassRank() + "。外部压力仍在影响状态，分数波动与情绪高度相关。";
            case LATE_RISER:
                return name + verb + n.getClassRank() + "。逆袭趋势正在建立，但基础仍不够稳固。";
            default:
                return name + verb + n.getClassRank() + "。排名变化幅度在正常范围内。";
        }
    }

    // ---- Section 5: 风险提示 ----
    private static void addRiskWarnings(List<String> fb, Student player, int week, WeeklyPlan plan) {
        fb.add("五、下一阶段风险");
        List<String> risks = new ArrayList<>();

        Subject main = plan.getMainSubject();
        Subject keep = plan.getKeepSubject();

        if (player.getFatigue() >= 70) {
            risks.add("疲劳已经进入高风险区，继续冲刺可能换来分数，但也会扩大后续波动。");
        }
        if (player.getEmotion() <= 35) {
            risks.add("情绪持续低迷，若不加干预将形成负反馈——效率下降导致成绩下降，进一步压低情绪。");
        }

        for (Subject s : Subject.values()) {
            if (s != main && s != keep) {
                SubjectState st = player.getSubjectState(s);
                if (st.getForgetting() >= 35 && s.isCore()) {
                    risks.add("如果继续忽略" + s.getName() + "，遗忘累积会进一步拖累总分和排名。");
                    break;
                }
            }
        }

        boolean hasLowProf = false;
        for (Subject s : Subject.values()) {
            SubjectState st = player.getSubjectState(s);
            if (st.getProficiency() <= 35) { hasLowProf = true; break; }
        }
        if (hasLowProf) {
            risks.add("存在熟练度严重不足的科目，结构性短板会限制总分的上限。");
        }

        if (week == 4) {
            PerceptionLayer.PerceptionResult pr4 = PerceptionLayer.calculate(player, true);
            if (pr4.getMidpoint() < 450) {
                risks.add("月考成绩偏低，期中前的时间窗口已经不多了。");
            }
        }
        if (week == 6) {
            risks.add("距离期中仅剩两周，策略调整的空间在收窄。");
        }
        if (week == 7) {
            risks.add("期中前最后一周，是否继续冲刺需要权衡风险和收益。");
        }

        if (risks.isEmpty()) risks.add("当前状态平稳，没有明确的风险信号。");

        for (String r : risks) fb.add("- " + r);
        fb.add("");
    }

    // ---- 辅助 ----
    private static String generateSingleRisk(Student player, WeeklyPlan plan) {
        if (player.getFatigue() > 60) return "疲劳已偏高，继续高强度可能在考试周增加波动。";
        if (player.getEmotion() < 40) return "情绪偏低，如继续冲刺可能带来额外的心理成本。";

        Subject main = plan.getMainSubject();
        Subject weak = plan.getWeakSubject();
        if (main != null && weak != null) {
            SubjectState ws = player.getSubjectState(weak);
            if (ws.getForgetting() > 25) return "补弱科遗忘压力偏高，需要注意。";
        }

        return "当前状态稳定，没有明确的短期风险。";
    }

    private static String describeSubjectChange(Subject s, SubjectState st, boolean selected) {
        if (selected) {
            if (st.getMastery() >= 65) return "掌握度较高，学习投入转化效率好。";
            if (st.getProficiency() <= 40) return "熟练度仍偏低，需要持续训练。";
            return "本周投入后基础在逐步建立。";
        } else {
            if (st.getForgetting() >= 30) return "未被选择维护，遗忘开始累积。";
            return "未被本周选择，自然波动中。";
        }
    }

    private static String safeName(Object obj) {
        if (obj == null) return "无";
        if (obj instanceof Subject) return ((Subject) obj).getName();
        if (obj instanceof LifeMode) return ((LifeMode) obj).getName();
        if (obj instanceof WeekendAction) return ((WeekendAction) obj).getName();
        return obj.toString();
    }

    // ---- NPC-only for right panel ----
    public static String generateNpcPanelText(List<Student> allStudents) {
        List<Student> npcs = new ArrayList<>();
        for (Student s : allStudents) if (!s.isPlayer()) npcs.add(s);

        npcs.sort((a, b) -> {
            int ca = Math.abs(a.getLastClassRank() - a.getClassRank());
            int cb = Math.abs(b.getLastClassRank() - b.getClassRank());
            if (ca != cb) return Integer.compare(cb, ca);
            return Integer.compare(a.getClassRank(), b.getClassRank());
        });

        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (Student n : npcs) {
            if (shown >= 3) break;
            int change = n.getLastClassRank() - n.getClassRank();
            if (shown > 0) sb.append("\n\n");
            if (Math.abs(change) >= 1) {
                sb.append(buildNpcDescription(n, change));
            } else {
                sb.append(n.getName()).append("：第").append(n.getClassRank()).append("名")
                  .append("（").append(n.getNpcProfile() != null ? n.getNpcProfile().getName() : "NPC").append("）");
            }
            shown++;
        }
        if (shown == 0) sb.append("本周NPC排名无显著变化。");
        return sb.toString().trim();
    }

    // ---- Judgment hint for left panel ----
    public static String generateJudgmentHint(Student player, int week) {
        StringBuilder sb = new StringBuilder();

        double fatigue = player.getFatigue();
        double emotion = player.getEmotion();
        double confidence = player.getConfidence();
        boolean examWeek = WeekCalendar.getExamType(week) != ExamType.NONE;
        boolean postMonthly = (week == 5);
        boolean postMidterm = (week == 8);

        Subject weakestForget = null;
        double maxForget = -1;
        Subject lowestProf = null;
        double minProf = 101;
        Subject lowestScore = null;
        double minScore = Double.MAX_VALUE;
        for (Subject s : Subject.values()) {
            SubjectState st = player.getSubjectState(s);
            if (st.getForgetting() > maxForget) { maxForget = st.getForgetting(); weakestForget = s; }
            if (st.getProficiency() < minProf) { minProf = st.getProficiency(); lowestProf = s; }
            if (st.getCurrentScore() < minScore) { minScore = st.getCurrentScore(); lowestScore = s; }
        }

        if (postMonthly) {
            sb.append("月考后策略提示：\n");
            if (fatigue >= 65) {
                sb.append("- 疲劳已达 ").append(fatigue).append("，冲刺效费比低。建议转为稳定作息或休息模式恢复。\n");
            }
            if (weakestForget != null && maxForget >= 25) {
                sb.append("- ").append(weakestForget.getName())
                    .append("：遗忘压力").append(String.format("%.0f", maxForget))
                    .append("，存在结构性失分风险。\n");
            }
            if (lowestProf != null && minProf <= 40) {
                sb.append("- ").append(lowestProf.getName())
                    .append("：熟练度仅").append(String.format("%.0f", minProf))
                    .append("，短期无法通过补弱快速拉升。\n");
            }
            if (lowestScore != null) {
                sb.append("- 当前最大短板：").append(lowestScore.getName())
                    .append("（").append(String.format("%.0f", minScore)).append("分）\n");
            }
            if (fatigue >= 70 && emotion <= 40) {
                sb.append("- 状态双低：疲劳和情绪同时处于风险区，继续冲刺会扩大波动。\n");
            }
            sb.append("- 建议：优先维护已掌握科目，对短板科目控制遗忘即可。");
        } else if (postMidterm) {
            sb.append("期中完成。阶段评价已生成，展开日志查看完整复盘。");
        } else {
            if (fatigue >= 70) {
                sb.append("- 疲劳已进入高风险区。冲刺模式可能带来短期收益，但会扩大考试波动。");
            } else if (fatigue >= 55) {
                sb.append("- 疲劳偏高，继续冲刺的效费比在下降。考虑稳定作息恢复节奏。");
            }

            if (weakestForget != null && maxForget >= 20 && sb.length() < 60) {
                if (sb.length() > 0) sb.append("\n");
                sb.append("- ").append(weakestForget.getName())
                    .append("：遗忘压力偏高（").append(String.format("%.0f", maxForget))
                    .append("），存在失分隐患。");
            }
            if (lowestProf != null && minProf <= 45 && sb.length() < 100) {
                if (sb.length() > 0) sb.append("\n");
                sb.append("- ").append(lowestProf.getName())
                    .append("：熟练度偏低（").append(String.format("%.0f", minProf))
                    .append("），需要增加训练。");
            }

            if (examWeek) {
                if (sb.length() > 0) sb.append("\n");
                if (week == 1) {
                    sb.append("- 第 1 周：当前数据仅用于建立基线。");
                } else {
                    sb.append("- 第 ").append(week).append(" 周为")
                            .append(WeekCalendar.getWeekDescription(week))
                            .append("，注意考前调整策略。");
                }
            }

            if (emotion <= 35) {
                if (sb.length() > 0) sb.append("\n");
                sb.append("- 情绪已进入低风险区，建议考虑休息或社交模式恢复状态。");
            }

            if (sb.length() == 0) {
                if (week == 1) {
                    sb.append("- 基础测评完成，当前为初始基线。请根据结构分析制定首周策略。");
                } else {
                    sb.append("- 当前状态稳定，继续当前策略风险可控。");
                }
            }
        }

        return sb.toString();
    }
}