package deviation.engine;

import deviation.model.*;

import java.util.HashMap;
import java.util.Map;

/**
 * ExamConstraintSystem：考试环境约束层（最小侵入，纯修正，不生成）
 *
 * 职责：对 ExamGenerator 产出的 rawResult 施加非线性考试压制，
 *       使分数分布从"平滑数值模拟"转为"考试筛选模拟"。
 *
 * 三条规则：
 *   1. Difficulty Compression — 难度 ↑ 压缩均值 + 拉开方差
 *   2. Time Loss — 低能力学生做不完题（非线性掉分）
 *   3. Skill Gate — 能力低于阈值直接丢失大题（断崖式差距）
 *
 * 接入位置：仅 ExamEngine.processExam()
 * 禁止修改：StudentTier / ExamGenerator / UI / Ranking / latent
 */
public final class ExamConstraintSystem {

    private static final double SKILL_GATE_THRESHOLD = 35.0;
    private static final double SKILL_GATE_PENALTY_RATIO = 0.35;

    public static ExamResult apply(ExamResult rawResult, ExamType examType, Student student) {
        StudentTier tier = EffectiveTierResolver.resolve(student);
        ExamProfile profile = student.getExamProfile();

        // 方案A语义：difficultyMultiplier 为得分倍率，multiplier 越低 = 考试越难。
        double difficulty = examType.getDifficultyMultiplier();

        Map<Subject, Double> constrainedScores = new HashMap<>();
        double newTotal = 0;

        for (Subject sb : Subject.coreSubjects()) {
            double score = rawResult.getSubjectScore(sb);
            double maxScore = sb.getMaxScore();
            
            // 使用 effectiveAbility 替代静态 ability
            double effectiveAbility = AcademicAbilityResolver.resolve(student, sb, examType);

            // 1) Difficulty Compression
            score = applyDifficultyCompression(score, maxScore, difficulty, profile, sb);

            // 2) Time Loss - 使用 effectiveAbility
            score = applyTimeLoss(score, maxScore, effectiveAbility, difficulty);

            // 3) Skill Gate - 使用 effectiveAbility
            score = applySkillGate(score, maxScore, effectiveAbility);

            score = Math.max(0, Math.min(maxScore, score));
            constrainedScores.put(sb, score);
            newTotal += score;
        }

        return new ExamResult(
            rawResult.getExamWeek(),
            constrainedScores,
            rawResult.getExpectedTotal(),
            rawResult.getDifficultyLabel()
        );
    }

    private static double applyDifficultyCompression(double score, double maxScore,
                                                     double difficulty, ExamProfile profile, Subject sb) {
        // 方案A：multiplier 越低 = 考试越难 → 压低低于均值的科目（压缩均值+拉开方差）；
        // multiplier 越高 = 越容易 → 微抬高于均值的科目。与 ExamGenerator 的得分倍率方向一致。
        double halfMax = maxScore / 2.0;
        double compressionFactor;

        if (difficulty < 1.0) {
            double diffDelta = 1.0 - difficulty;
            double belowHalf = Math.max(0, halfMax - score) / halfMax;
            compressionFactor = 1.0 - diffDelta * 0.8 * belowHalf;
        } else if (difficulty > 1.0) {
            double diffDelta = difficulty - 1.0;
            double aboveHalf = Math.max(0, score - halfMax) / halfMax;
            compressionFactor = 1.0 + diffDelta * 0.5 * (1.0 - aboveHalf * 0.6);
        } else {
            compressionFactor = 1.0;
        }

        return score * compressionFactor;
    }

    private static double applyTimeLoss(double score, double maxScore,
                                        double effectiveAbility, double difficulty) {
        // 方案A：multiplier 越低 = 考试越难 → 时间压力越大（做不完）。对称取 2.0 - multiplier：1.0 中性。
        double effectiveDifficulty = 2.0 - difficulty;

        if (effectiveAbility < 30.0) {
            double gap = (30.0 - effectiveAbility) / 30.0;
            double lossRatio = gap * gap * 0.4 * effectiveDifficulty;
            score *= (1.0 - lossRatio);
        } else if (effectiveAbility < 50.0) {
            double gap = (50.0 - effectiveAbility) / 50.0;
            double lossRatio = gap * 0.15 * effectiveDifficulty;
            score *= (1.0 - lossRatio);
        }

        return score;
    }

    private static double applySkillGate(double score, double maxScore,
                                         double effectiveAbility) {
        if (effectiveAbility < SKILL_GATE_THRESHOLD) {
            double penaltyRatio = (SKILL_GATE_THRESHOLD - effectiveAbility) / SKILL_GATE_THRESHOLD;
            double penalty = maxScore * SKILL_GATE_PENALTY_RATIO * penaltyRatio;
            score -= penalty;
        }

        return score;
    }
}