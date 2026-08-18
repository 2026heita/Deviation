package deviation.engine;

import deviation.config.NpcPlanningConfig;
import deviation.data.WeekCalendar;
import deviation.model.ExamType;
import deviation.model.Identity;
import deviation.model.LifeMode;
import deviation.model.NpcPlanningStyle;
import deviation.model.NpcProfile;
import deviation.model.Strategy;
import deviation.model.Student;
import deviation.model.Subject;
import deviation.model.WeeklyPlan;
import deviation.model.WeekendAction;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * NpcEngine：NPC 每周学业规划（策略层，只读决策）。
 *
 * 关键不变量：
 * - 不改 official totalScore（正式成绩只来自 Growth → AcademicAbilityResolver → ExamResult → totalScore）
 * - 不改 SubjectState / AcademicBaseline / ExamProfile
 * - 无固定三科占位、无姓名分支
 * - 每周按当前 SubjectState / fatigue / 考试阶段重新评估（计划不会整学期复制）
 *
 * 权重合法性：main/keep/weak 权重由 Strategy 提供且已归一化（各策略和为 1）。
 */
public class NpcEngine {

    /**
     * 生成某个 NPC 本周学习计划（只读：不写分数、不写 SubjectState、不写 baseline/profile）。
     */
    public static WeeklyPlan generateNpcPlan(Student npc, int week) {
        WeeklyPlan plan = new WeeklyPlan();
        NpcProfile profile = npc.getNpcProfile();
        NpcPlanningStyle style = NpcPlanningStyle.fromProfile(profile);

        double fatigue = npc.getFatigue();
        int examIn = weeksUntilNextExam(week);

        Subject[] slots = pickDistinctSubjects(npc, style);
        Subject main = slots[0];
        Subject keep = slots[1];
        Subject weak = slots[2];

        Strategy strategy = chooseStrategy(style, fatigue, examIn, npc);
        LifeMode lifeMode = chooseLifeMode(fatigue, examIn, style);

        plan.setMainSubject(main);
        plan.setKeepSubject(keep);
        plan.setWeakSubject(weak);
        plan.setStrategy(strategy);
        plan.setLifeMode(lifeMode);
        plan.setWeekendAction(chooseWeekendAction(npc, style, fatigue));

        // 不生成假 growthNodeId：正式成长链不消费 legacy GrowthTree

        npc.setCurrentPlan(plan);
        return plan;
    }

    /**
     * 距离下次考试周数（0 = 本周即为考试周）。不硬编码 4/8/12/16/20。
     */
    static int weeksUntilNextExam(int currentWeek) {
        for (int w = currentWeek; w <= WeekCalendar.getTotalWeeks(); w++) {
            if (WeekCalendar.getExamType(w) != ExamType.NONE) {
                return w - currentWeek;
            }
        }
        return Integer.MAX_VALUE;
    }

    /**
     * 选择 main / keep / weak（三者尽量不同）。
     * keep = 当前最强（保护优势）；weak = 当前最弱（真正薄弱项）；
     * main 由风格决定但不与 keep / weak 冲突。
     */
    private static Subject[] pickDistinctSubjects(Student npc, NpcPlanningStyle style) {
        List<Subject> ranked = NpcAcademicAssessmentResolver.rankedCoreByIndex(npc);
        int size = ranked.size();
        int weakestIdx = size - 1;   // 最弱
        int keepIdx = 0;             // 最强

        int mainIdx;
        switch (style) {
            case STRENGTH_FOCUS:
                mainIdx = 1;                                         // 第二强
                break;
            case STABILITY:
                mainIdx = yieldBestIndex(npc, ranked, keepIdx);      // 高收益且 != keep
                break;
            case WEAKNESS_RECOVERY:
            case BALANCED:
            default:
                mainIdx = Math.max(1, size - 2);                     // 第二弱（补弱）
                break;
        }

        return new Subject[] {
            ranked.get(mainIdx),
            ranked.get(keepIdx),
            ranked.get(weakestIdx)
        };
    }

    /** 返回 high-yield（学业 + 趋势）最高、且不等于 keep 的下标。 */
    private static int yieldBestIndex(Student npc, List<Subject> ranked, int keepIdx) {
        int best = 1;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 1; i < ranked.size(); i++) {
            if (i == keepIdx) continue;
            double sc = NpcAcademicAssessmentResolver.yieldScore(npc, ranked.get(i));
            if (sc > bestScore) { bestScore = sc; best = i; }
        }
        return best == keepIdx ? 1 : best;
    }

    /**
     * 由风格 / 疲劳 / 考前窗口选择战略（权重由 Strategy 保证合法）。
     */
    private static Strategy chooseStrategy(NpcPlanningStyle style, double fatigue,
                                           int examIn, Student npc) {
        // 高疲劳 → 恢复型：降低激进、提高恢复，绝不直接扣分
        if (fatigue >= NpcPlanningConfig.HIGH_FATIGUE_THRESHOLD) {
            return Strategy.RECOVERY;
        }
        // 考前窗口 → 轻度补弱（RECOVERY 的 weak 权重最高 = 0.5）
        if (examIn >= 0 && examIn <= NpcPlanningConfig.EXAM_NEAR_WEEKS
                && style != NpcPlanningStyle.STRENGTH_FOCUS) {
            return Strategy.RECOVERY;
        }
        switch (style) {
            case STRENGTH_FOCUS:       return Strategy.AGGRESSIVE;
            case WEAKNESS_RECOVERY:    return Strategy.RECOVERY;
            case STABILITY:            return Strategy.STABLE;
            case BALANCED:
            default:                   return Strategy.STABLE;
        }
    }

    private static LifeMode chooseLifeMode(double fatigue, int examIn, NpcPlanningStyle style) {
        if (fatigue >= NpcPlanningConfig.HIGH_FATIGUE_THRESHOLD) {
            return LifeMode.LOW_POWER;
        }
        if (examIn >= 0 && examIn <= NpcPlanningConfig.EXAM_NEAR_WEEKS
                && style == NpcPlanningStyle.STRENGTH_FOCUS) {
            return LifeMode.SPRINT;
        }
        return LifeMode.STABLE_ROUTINE;
    }

    /**
     * weekend AI：高疲劳休息；明显薄弱/遗忘 → 深度练习；平稳 → 信息搜集。
     * 仅使用现有 WeekendAction 枚举，不再永远返回固定 ERROR_REVIEW。
     */
    private static WeekendAction chooseWeekendAction(Student npc, NpcPlanningStyle style, double fatigue) {
        if (fatigue >= NpcPlanningConfig.HIGH_FATIGUE_THRESHOLD) {
            return WeekendAction.FULL_REST;
        }
        double avg = NpcAcademicAssessmentResolver.averageAcademicIndex(npc);
        Subject weakest = NpcAcademicAssessmentResolver.weakestSubject(npc);
        Subject forgetting = NpcAcademicAssessmentResolver.mostForgettingSubject(npc);
        double weakIdx = weakest == null ? avg
            : NpcAcademicAssessmentResolver.academicIndex(npc, weakest);
        double forgettingIdx = forgetting == null ? avg
            : NpcAcademicAssessmentResolver.academicIndex(npc, forgetting);

        boolean clearWeak = (avg - weakIdx) >= NpcPlanningConfig.WEAK_GAP_THRESHOLD;
        if (clearWeak || forgettingIdx < avg - 4.0) {
            return WeekendAction.DEEP_PRACTICE;
        }
        return WeekendAction.INFO_SEARCH;
    }

    /** 保持原行为（副作用）：NPC 对玩家的关系反映，不影响 NPC 官方分数。 */
    public static void applyNpcReactionToPlayer(Student npc, Student player, int week, Random rng) {
        Identity playerIdentity = player.getIdentity();
        boolean isCrisis = player.isIdentityCrisis();
        String reaction = "";

        // 获取NPC的认知偏差状态
        BeliefEngine.BeliefState belief = npc.getBeliefState();

        // ==========================================
        // 关系驱动的NPC行为系统
        // ==========================================

        // 根据关系状态触发NPC行为
        boolean isFriendly = RelationshipEngine.isFriendly(npc);
        boolean isApproving = RelationshipEngine.isApproving(npc);
        boolean isCompetitive = RelationshipEngine.isCompetitive(npc);

        // 随机选择一个NPC触发关系事件
        if (rng.nextDouble() < 0.3) { // 30% chance per week per NPC
            EventPool.RelationshipEventType eventType = EventPool.rollRelationshipEventType(npc, rng);
            String eventDesc = EventPool.getRelationshipEventDescription(eventType, npc);
            reaction += eventDesc + "；";

            // 根据事件类型进一步影响NPC和玩家状态
            switch (eventType) {
                case FRIENDLY_POSITIVE:
                    // 友好NPC降低玩家疲劳，提升情绪
                    player.addEmotion(2);
                    player.addFatigue(-1);
                    break;
                case COMPETITIVE_NEGATIVE:
                    // 竞争NPC增加玩家压力，提升竞争意识
                    player.addEmotion(-1);
                    npc.addConfidence(1);
                    break;
                default:
                    // 中性事件无影响
                    break;
            }
        }

        if (isCrisis) {
            // 人格危机期间的特殊NPC反应
        }

        String log = player.getNpcReactionLog();
        if (log != null) {
            boolean logEmpty = log.isEmpty();
            if (logEmpty) {
                player.setNpcReactionLog(reaction);
            } else {
                player.setNpcReactionLog(log + reaction);
            }
        } else {
            player.setNpcReactionLog(reaction);
        }
    }
}