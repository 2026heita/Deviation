package deviation.engine;

import deviation.model.*;

import java.util.List;
import java.util.Random;

/**
 * NPC 每周学业推进结算
 * 
 * 唯一职责：为所有非玩家 NPC 计算每周成绩变化
 * 玩家不在此处理（由玩家专属系统处理）
 */
public final class NpcAcademicSimulator {

    /** 基础能力带来的周推进分 */
    private static double baseAbilityProgress(NpcProfile profile) {
        switch (profile) {
            case STABLE_TOP: return 8.0;
            case MATH_MONSTER: return 6.0;
            case ENGLISH_STABLE: return 5.0;
            case PHYSICS_TALENT: return 6.5;
            case HISTORY_LATE_BLOOMER: return 4.0;
            case HIGH_PRESSURE_SPRINTER: return 9.0;
            case HIDDEN_WORKER: return 5.5;
            case SLACKER_SWING: return 2.0;
            case FAMILY_PRESSURE: return 4.5;
            case LATE_RISER: return 3.0;
            case EXTREME_PERFORMER: return 10.0;
            case STEADY_MANAGER: return 5.0;
            case INFO_HUNTER: return 4.0;
            default: return 3.0;
        }
    }

    /** NpcProfile 倾向加成 */
    private static double profileBiasBonus(NpcProfile profile) {
        if (profile == null) return 0;
        double bias = (profile.getMathBias() + profile.getPhysicsBias()
                     + profile.getStabilityBias() + profile.getRecoveryBias()) / 4.0;
        return bias * 3.0;
    }

    /** 周数修正：前期波动大，后期趋于稳定 */
    private static double weekFactor(int week) {
        if (week <= 2) return 1.2;
        if (week <= 5) return 1.0;
        if (week <= 10) return 0.9;
        return 0.85;
    }

    /** 模拟所有 NPC 本周推进 */
    public static void simulateAll(List<Student> students, int week) {
        simulateAll(students, week, new Random());
    }

    /** 注入 Random 版（NPC_ACADEMIC 通道）：只写趋势/类型，不写 official totalScore。 */
    public static void simulateAll(List<Student> students, int week, Random random) {
        for (Student student : students) {
            if (student.isPlayer()) continue;

            NpcProfile profile = student.getNpcProfile();

            // Week 1 初始化已由 ExamEngine 处理，此处不再写 totalScore
            // 保留 weeklyDelta 计算作为 NPC 状态趋势数据，但不修改官方总分

            double weeklyDelta = calculateWeeklyDelta(student, profile, week, random);

            CompetitionTrend trend = CompetitionTrend.fromWeeklyDelta(weeklyDelta);
            CompetitionType type = CompetitionType.fromProfile(profile);

            student.setWeeklyDelta(weeklyDelta);
            student.setTrend(trend);
            student.setType(type);

            student.setNpcReactionLog(String.format("Δ%.1f | %s | %s", weeklyDelta, trend.getLabel(), type.getDisplayName()));
        }
    }

    /** Week 1 初始分数生成（基于 profile） */
    private static double generateInitialScore(NpcProfile profile) {
        switch (profile) {
            case STABLE_TOP: return 480.0;
            case EXTREME_PERFORMER: return 520.0;
            case MATH_MONSTER: return 460.0;
            case ENGLISH_STABLE: return 450.0;
            case PHYSICS_TALENT: return 455.0;
            case HISTORY_LATE_BLOOMER: return 420.0;
            case HIGH_PRESSURE_SPRINTER: return 470.0;
            case HIDDEN_WORKER: return 440.0;
            case SLACKER_SWING: return 400.0;
            case FAMILY_PRESSURE: return 430.0;
            case LATE_RISER: return 410.0;
            case STEADY_MANAGER: return 450.0;
            case INFO_HUNTER: return 435.0;
            default: return 420.0;
        }
    }

    private static double calculateWeeklyDelta(Student npc, NpcProfile profile, int week, Random random) {
        double baseAbility = baseAbilityProgress(profile);
        double biasBonus = profileBiasBonus(profile);
        double effort = random.nextDouble() * 4.0;
        double randomNoise = (random.nextDouble() - 0.5) * 6.0;

        double weeklyDelta = baseAbility + biasBonus + effort + randomNoise;
        weeklyDelta *= weekFactor(week);

        double clampMin = profile == NpcProfile.SLACKER_SWING ? -8.0 : -3.0;
        double clampMax = profile == NpcProfile.EXTREME_PERFORMER ? 18.0 : 12.0;
        weeklyDelta = Math.max(clampMin, Math.min(clampMax, weeklyDelta));

        return weeklyDelta;
    }
}
