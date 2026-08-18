package deviation.engine;

import deviation.config.FinalNormalizationConfig;
import deviation.model.*;
import deviation.util.SubjectScoreBalancer;

import java.util.*;

/**
 * FinalNormalizationLayer：最终归一化层
 *
 * 作用：在 DistributionLock / HardCap 之后重塑科目间差异，防止分布塌缩
 *
 * 守门规则：
 *   - 严格保持总分不变（允许浮点误差 < 1e-4）
 *   - 使用得分率（score/maxScore）确保不同满分科目可比
 *   - 通过 SubjectScoreBalancer 实现零和调整
 *
 * 数据流：
 *   原分 + shape/bias adjustment → desired shape → clamp → 
 *   SubjectScoreBalancer.rebalanceToTotal(desired shape, originalTotal)
 *
 * 接入位置：ExamEngine 最终阶段，DistributionLock.apply() 之后
 */
public final class FinalNormalizationLayer {

    /** 各层级的差异放大系数 */
    private static final Map<StudentTier, Double> DIFFUSION_SCALE = Map.of(
        StudentTier.TOP,      0.8,   // TOP 中等差异放大
        StudentTier.MID_HIGH, 0.5,
        StudentTier.MID,      0.3,
        StudentTier.LOW,      0.5,
        StudentTier.SPECIAL,  1.2    // SPECIAL 需要最强的偏科放大
    );

    private FinalNormalizationLayer() {}

    /**
     * 最终归一化：保留差异，严格保持总分不变
     */
    public static Map<Student, ExamResult> apply(Map<Student, ExamResult> lockedResults) {
        if (lockedResults == null || lockedResults.isEmpty()) return lockedResults;

        Map<Student, ExamResult> finalResults = new HashMap<>();

        for (Map.Entry<Student, ExamResult> entry : lockedResults.entrySet()) {
            Student student = entry.getKey();
            ExamResult result = entry.getValue();

            StudentTier tier = EffectiveTierResolver.resolve(student);
            double diffusionScale = DIFFUSION_SCALE.getOrDefault(tier, 0.5);

            Map<Subject, Double> originalScores = result.getSubjectScores();
            double originalTotal = result.getTotalScore();

            // 第一步：计算平均得分率（确保不同满分科目可比）
            double sumRatio = 0;
            int count = 0;
            for (Subject sb : Subject.coreSubjects()) {
                double score = originalScores.getOrDefault(sb, 0.0);
                double maxScore = sb.getMaxScore();
                sumRatio += score / maxScore;
                count++;
            }
            double meanRatio = count > 0 ? sumRatio / count : 0.5;

            // 第二步：计算每个科目的形状调整和偏科调整
            Map<Subject, Double> desiredScores = new HashMap<>();
            
            for (Subject sb : Subject.coreSubjects()) {
                double score = originalScores.getOrDefault(sb, 0.0);
                double maxScore = sb.getMaxScore();
                double ratio = score / maxScore;

                // 形状差异：偏离平均得分率的科目被增强/削弱
                double deviation = ratio - meanRatio;
                double shapeEffect = deviation * FinalNormalizationConfig.SHAPE_AMPLIFIER * diffusionScale;

                // SPECIAL 类型额外增强偏科
                double biasAmplifier = (tier == StudentTier.SPECIAL) 
                    ? FinalNormalizationConfig.SPECIAL_BIAS_AMPLIFIER 
                    : 1.0;
                double bias = student.getExamProfile() != null ? student.getExamProfile().getBias(sb) : 0;
                double biasEffect = (bias / 100.0) * FinalNormalizationConfig.BIAS_EFFECT_SCALE * biasAmplifier;

                // 综合调整（基于原始分数）
                double adjustment = score * (shapeEffect + biasEffect);
                double desiredScore = score + adjustment;
                
                // 先 clamp 到合法范围
                desiredScore = Math.max(0, Math.min(maxScore, desiredScore));
                desiredScores.put(sb, desiredScore);
            }

            // 第三步：使用 SubjectScoreBalancer 严格保持总分不变
            Map<Subject, Double> normalizedScores = SubjectScoreBalancer.rebalanceToTotal(
                desiredScores, originalTotal);

            // 后置不变量检查：总分守恒是核心算法不变量，不是玩家输入
            double normalizedTotal = normalizedScores.values().stream()
                .mapToDouble(Double::doubleValue).sum();
            double conservationError = Math.abs(normalizedTotal - originalTotal);
            if (conservationError > FinalNormalizationConfig.TOTAL_CONSERVATION_EPSILON) {
                throw new IllegalStateException(
                    "FinalNormalization 总分守恒不变量失败: student=" + student.getName() +
                    ", originalTotal=" + originalTotal +
                    ", normalizedTotal=" + normalizedTotal +
                    ", error=" + conservationError +
                    ", epsilon=" + FinalNormalizationConfig.TOTAL_CONSERVATION_EPSILON);
            }

            finalResults.put(student, new ExamResult(
                result.getExamWeek(),
                normalizedScores,
                result.getExpectedTotal(),
                result.getDifficultyLabel()
            ));
        }

        return finalResults;
    }
}
