package deviation.engine;

import deviation.model.ExamResult;
import deviation.model.ExamProfile;
import deviation.model.ExamType;
import deviation.model.Student;
import deviation.model.StudentTier;
import deviation.model.Subject;
import deviation.model.SubjectCorrelationMatrix;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * ExamGenerator：考试结果生成器（结构化 + 社会结构分布）
 *
 * 输入：Student（latent state + ExamProfile + StudentTier）+ ExamType + Random
 * 输出：ExamResult（独立快照，不参与 ranking）
 *
 * 公式：
 *   subjectScore = baseAbility(subject)
 *                + tier.meanShift
 *                + correlatedInfluence(subject) * tier.correlationScale
 *                + personalBias(subject)
 *                + structuredNoise(subject, student) * tier.noiseScale
 *
 * 禁止：统一 noiseRange、所有科目独立随机、仅依赖 totalScore
 */
public final class ExamGenerator {

    public static ExamResult generate(Student student, ExamType examType, Random random, int week) {
        ExamProfile profile = student.getExamProfile();
        if (profile == null) {
            return generateFallback(student, examType, random, week);
        }

        StudentTier tier = EffectiveTierResolver.resolve(student);
        boolean auditEnabled = false; // 统一审计开关，不再按人物名判断

        Map<Subject, Double> subjectScores = new HashMap<>();
        double expectedTotal = 0;

        if (auditEnabled) {
            System.out.println("========== [GEN-AUDIT] " + student.getName() + " Tier=" + tier + " week=" + week + " ==========");
        }

        for (Subject sb : Subject.coreSubjects()) {
            double maxScore = sb.getMaxScore();

            // 1) effective ability from AcademicAbilityResolver (0~100)
            double effectiveAbility = AcademicAbilityResolver.resolve(student, sb, examType);

            // 2) tier mean shift
            double tierMeanShift = tier.getMeanShift();

            // 3) correlated influence (scaled by tier) - 基于 ExamProfile 静态结构
            double correlatedInfluence = SubjectCorrelationMatrix.getCorrelatedInfluence(sb, profile) * tier.getCorrelationScale();

            // 4) personal bias
            double personalBias = profile.getBias(sb);

            // 5) structured noise (scaled by tier) - varianceMultiplier 基于 ExamProfile 静态能力
            double varianceMult = profile.getVarianceMultiplier(sb);
            double noiseRange = examType.getNoiseRange() * varianceMult * tier.getNoiseScale();
            double noise = random.nextGaussian() * noiseRange * 0.5;

            // 压力科目（偏科负值大的）增加非对称波动：更容易偏低
            // SPECIAL 层级下非对称波动加倍
            double asymmetryFactor = (tier == StudentTier.SPECIAL) ? 0.5 : 0.2;
            if (personalBias < -5) {
                double asymmetry = random.nextDouble() * Math.abs(personalBias) * asymmetryFactor;
                noise -= asymmetry;
            }

            // SPECIAL 层级：对极强/极弱科目额外放大 bias 效应
            double tierBiasAmplifier = (tier == StudentTier.SPECIAL) ? 1.3 : 1.0;
            double adjustedBias = personalBias * tierBiasAmplifier;

            // expected = (effective + meanShift + correlated + adjustedBias) / 100 * maxScore * difficulty
            // 方案A语义：difficultyMultiplier 为得分倍率，multiplier 越低 = 考试越难（expected 越低）。这是全链路唯一的全局难度倍率。
            double compositeAbility = Math.max(0, Math.min(100,
                effectiveAbility + tierMeanShift + correlatedInfluence + adjustedBias));
            double expectedScore = (compositeAbility / 100.0) * maxScore * examType.getDifficultyMultiplier();
            expectedTotal += expectedScore;

            // examScore = expected + structured noise
            double examScore = Math.max(0, Math.min(maxScore, expectedScore + noise));

            if (auditEnabled) {
                System.out.printf("  %-8s: difficulty=%.2f  effective=%.0f  meanShift=%.1f  correlated=%.1f  bias=%.1f  adjustedBias=%.1f  composite=%.0f  expected=%.1f  noise=%.1f  generator=%.1f%n",
                    sb.getName(), examType.getDifficultyMultiplier(), effectiveAbility, tierMeanShift,
                    correlatedInfluence, personalBias, adjustedBias, compositeAbility,
                    expectedScore, noise, examScore);
            }

            subjectScores.put(sb, examScore);
        }

        if (auditEnabled) {
            System.out.println("========== [GEN-AUDIT] expectedTotal=" + expectedTotal + " ==========");
        }

        String diffLabel = examType.getDifficultyMultiplier() >= 1.05 ? "B"
            : (examType.getDifficultyMultiplier() <= 0.95 ? "A" : "C");

        return new ExamResult(week, subjectScores, expectedTotal, diffLabel);
    }

    /** 兜底方案：无 ExamProfile 时使用原逻辑（仅用于玩家未初始化情况） */
    private static ExamResult generateFallback(Student student, ExamType examType, Random random, int week) {
        Map<Subject, Double> subjectScores = new HashMap<>();
        double expectedTotal = 0;

        for (Subject sb : Subject.coreSubjects()) {
            double latent = student.getSubjectState(sb).getCurrentScore();
            double maxScore = sb.getMaxScore();

            double expectedScore = (latent / 100.0) * maxScore * examType.getDifficultyMultiplier();
            expectedTotal += expectedScore;

            double noise = (random.nextDouble() - 0.5) * 2.0 * examType.getNoiseRange();
            double examScore = Math.max(0, Math.min(maxScore, expectedScore + noise));

            subjectScores.put(sb, examScore);
        }

        String diffLabel = examType.getDifficultyMultiplier() >= 1.05 ? "B"
            : (examType.getDifficultyMultiplier() <= 0.95 ? "A" : "C");

        return new ExamResult(week, subjectScores, expectedTotal, diffLabel);
    }
}
