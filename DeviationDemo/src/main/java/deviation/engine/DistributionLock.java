package deviation.engine;

import deviation.config.DistributionConfig;
import deviation.model.*;
import deviation.util.ExamScoreRules;
import deviation.util.SubjectScoreBalancer;

import java.util.*;

/**
 * DistributionLock：分布锁定层（不生成分数，只修正分布结构）
 *
 * 数据流：
 *   ExamResult subject scores → originalTotal
 *   全班 total percentiles → tier total bounds
 *   originalTotal → total-level stability pressure → targetTotal
 *   原科目结构 → 调整到 targetTotal → hard cap → 得到新的 subject scores
 *
 * 接入位置：ExamEngine 最终阶段，ExamTopology.apply() 之后
 */
public final class DistributionLock {



    private DistributionLock() {}

    /**
     * 批量锁定：对全班考试成绩进行分布锁定
     */
    public static Map<Student, ExamResult> apply(Map<Student, ExamResult> rawResults, ExamType examType) {
        return apply(rawResults, examType, new Random());
    }

    public static Map<Student, ExamResult> apply(Map<Student, ExamResult> rawResults, ExamType examType, Random random) {
        return apply(rawResults, examType, random, null);
    }

    /**
     * 批量锁定：对全班考试成绩进行分布锁定。
     *
     * @param populationOrder 当前学生 population 的稳定 List 顺序（如 GameEngine 的 allStudents）。
     *                        为 null 时回退按学生姓名排序。
     *                        逐学生消费 {@code random} 的顺序必须依赖稳定 index / 姓名，
     *                        绝不能依赖 HashMap<Student,...> 的 identity hashCode 顺序（跨运行不可复现）。
     */
    public static Map<Student, ExamResult> apply(Map<Student, ExamResult> rawResults, ExamType examType,
                                                 Random random, List<Student> populationOrder) {
        if (rawResults == null || rawResults.isEmpty()) return rawResults;

        DriftContext drift = computeDrift(examType, random);
        DistributionStats stats = computeStats(rawResults);

        // 计算层级比例修正因子
        double correctionFactor = computeCorrectionFactor(rawResults);

        Map<Student, ExamResult> lockedResults = new HashMap<>();
        // 确定性顺序：优先按 population index ASC（身份唯一，重名也稳定），无 population 时按姓名。
        List<Map.Entry<Student, ExamResult>> ordered = new ArrayList<>(rawResults.entrySet());
        if (populationOrder != null) {
            IdentityHashMap<Student, Integer> idx = new IdentityHashMap<>();
            for (int i = 0; i < populationOrder.size(); i++) {
                Student s = populationOrder.get(i);
                if (s != null) idx.put(s, i);
            }
            ordered.sort(Comparator.comparingInt(e -> idx.getOrDefault(e.getKey(), Integer.MAX_VALUE)));
        } else {
            ordered.sort(Comparator.comparing(e -> e.getKey().getName()));
        }
        for (Map.Entry<Student, ExamResult> entry : ordered) {
            Student student = entry.getKey();
            ExamResult result = entry.getValue();
            ExamResult locked = lockStudent(result, student, stats, correctionFactor, drift, random);
            lockedResults.put(student, locked);
        }

        return lockedResults;
    }

    private static DistributionStats computeStats(Map<Student, ExamResult> rawResults) {
        int n = rawResults.size();
        double[] totals = new double[n];
        int i = 0;
        for (ExamResult result : rawResults.values()) {
            totals[i++] = result.getTotalScore();
        }
        Arrays.sort(totals);

        return new DistributionStats(
            percentile(totals, 0.05),
            percentile(totals, 0.20),
            percentile(totals, 0.80),
            percentile(totals, 0.95),
            ExamScoreRules.getMaxTotal(),
            n
        );
    }

    private static double computeCorrectionFactor(Map<Student, ExamResult> rawResults) {
        int n = rawResults.size();
        Map<StudentTier, Integer> actualCount = new EnumMap<>(StudentTier.class);
        for (StudentTier t : StudentTier.values()) actualCount.put(t, 0);
        
        for (Student s : rawResults.keySet()) {
            StudentTier t = EffectiveTierResolver.resolve(s);
            actualCount.put(t, actualCount.getOrDefault(t, 0) + 1);
        }

        double correctionFactor = 1.0;
        int lowCount = actualCount.getOrDefault(StudentTier.LOW, 0)
                     + actualCount.getOrDefault(StudentTier.SPECIAL, 0);
        double lowRatio = (double) lowCount / n;
        if (lowRatio > 0.25) correctionFactor = 1.3;
        
        int topCount = actualCount.getOrDefault(StudentTier.TOP, 0);
        double topRatio = (double) topCount / n;
        if (topRatio > 0.15) correctionFactor *= 0.85;

        return correctionFactor;
    }

    private static ExamResult lockStudent(ExamResult result, Student student,
                                          DistributionStats stats,
                                          double correctionFactor,
                                          DriftContext drift,
                                          Random random) {
        StudentTier tier = EffectiveTierResolver.resolve(student);

        double originalTotal = result.getTotalScore();
        
        // 在总分层面施加稳定性压力
        double targetTotal = applyTotalStabilityPressure(originalTotal, tier, stats, drift, correctionFactor, random);
        
        // 使用 SubjectScoreBalancer 保持科目结构
        Map<Subject, Double> rebalancedScores = SubjectScoreBalancer.rebalanceToTotal(
            result.getSubjectScores(), targetTotal);
        
        // 应用天花板软化
        rebalancedScores = applyCeilingSoftening(rebalancedScores);
        
        // 最终 clamp 确保合法
        rebalancedScores = clampSubjectScores(rebalancedScores);

        return new ExamResult(
            result.getExamWeek(),
            rebalancedScores,
            result.getExpectedTotal(),  // 保持 expectedTotal 不变
            result.getDifficultyLabel()
        );
    }

    /**
     * 在总分层面施加稳定性压力
     */
    private static double applyTotalStabilityPressure(double originalTotal, StudentTier tier,
                                                       DistributionStats stats,
                                                       DriftContext drift,
                                                       double correctionFactor,
                                                       Random random) {
        double lowerBound, upperBound;
        switch (tier) {
            case TOP:
                lowerBound = stats.p80;
                upperBound = stats.p95 + (stats.p95 - stats.p80) * 0.5;
                break;
            case MID_HIGH:
                lowerBound = stats.p20 + (stats.p80 - stats.p20) * 0.4;
                upperBound = stats.p95;
                break;
            case MID:
                lowerBound = stats.p20;
                upperBound = stats.p80;
                break;
            case LOW:
                lowerBound = stats.p05;
                upperBound = stats.p20 + (stats.p80 - stats.p20) * 0.15;
                break;
            case SPECIAL:
                lowerBound = stats.p05;
                upperBound = stats.p95;
                break;
            default:
                lowerBound = stats.p20;
                upperBound = stats.p80;
        }

        // 应用漂移（使用 varianceScale）
        double driftNoise = drift.driftFactor * stats.maxTotal * 0.5 * drift.varianceScale;
        double tierScale = tier.getNoiseScale();
        driftNoise *= tierScale;
        driftNoise *= (0.7 + random.nextDouble() * 0.6);
        
        double adjustedTotal = originalTotal + driftNoise;

        // 计算惩罚
        double penalty = 0;
        if (adjustedTotal < lowerBound) {
            double gap = lowerBound - adjustedTotal;
            penalty = gap * DistributionConfig.CROSS_TIER_PENALTY * correctionFactor;
        } else if (adjustedTotal > upperBound) {
            double gap = adjustedTotal - upperBound;
            penalty = -gap * DistributionConfig.CROSS_TIER_PENALTY * correctionFactor;
        }

        // 限制最大修正幅度
        double maxAdj = stats.maxTotal * DistributionConfig.MAX_TOTAL_CORRECTION_RATIO;
        penalty = Math.max(-maxAdj, Math.min(maxAdj, penalty));

        double targetTotal = adjustedTotal + penalty;
        
        // 确保在合法范围内
        return Math.max(0, Math.min(stats.maxTotal, targetTotal));
    }

    /**
     * 天花板软化：避免贴顶
     */
    private static Map<Subject, Double> applyCeilingSoftening(Map<Subject, Double> scores) {
        Map<Subject, Double> softened = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            double score = scores.getOrDefault(sb, 0.0);
            double maxScore = sb.getMaxScore();
            
            if (score > maxScore * DistributionConfig.CEILING_SOFTEN_THRESHOLD) {
                double gap = (score - maxScore * DistributionConfig.CEILING_SOFTEN_THRESHOLD) 
                           / (maxScore * (1 - DistributionConfig.CEILING_SOFTEN_THRESHOLD));
                score = score * (1.0 - gap * DistributionConfig.CEILING_SOFTEN_STRENGTH);
            }
            
            softened.put(sb, score);
        }
        return softened;
    }

    /**
     * 确保所有科目分数在合法范围内
     */
    private static Map<Subject, Double> clampSubjectScores(Map<Subject, Double> scores) {
        Map<Subject, Double> clamped = new HashMap<>();
        for (Subject sb : Subject.coreSubjects()) {
            double score = scores.getOrDefault(sb, 0.0);
            clamped.put(sb, ExamScoreRules.clampScore(sb, score));
        }
        return clamped;
    }

    /**
     * 分布统计信息（不可变值对象）
     */
    static class DistributionStats {
        final double p05;
        final double p20;
        final double p80;
        final double p95;
        final double maxTotal;
        final int populationSize;

        DistributionStats(double p05, double p20, double p80, double p95, 
                         double maxTotal, int populationSize) {
            this.p05 = p05;
            this.p20 = p20;
            this.p80 = p80;
            this.p95 = p95;
            this.maxTotal = maxTotal;
            this.populationSize = populationSize;
        }
    }

    /**
     * 漂移上下文
     */
    static class DriftContext {
        final double driftFactor;
        final double varianceScale;

        DriftContext(double drift, double varScale) {
            this.driftFactor = drift;
            this.varianceScale = varScale;
        }
    }

    private static DriftContext computeDrift(ExamType examType, Random random) {
        double baseDrift = (random.nextDouble() - 0.5) * DistributionConfig.BASE_DRIFT_RANGE;
        double typeMod = DistributionConfig.EXAM_TYPE_DRIFT.getOrDefault(examType, 0.0);
        double varScale = DistributionConfig.EXAM_TYPE_VARIANCE_SCALE.getOrDefault(examType, 1.0);
        
        return new DriftContext(baseDrift + typeMod, varScale);
    }

    private static double percentile(double[] sorted, double p) {
        if (sorted.length == 0) return 0;
        if (sorted.length == 1) return sorted[0];
        double idx = p * (sorted.length - 1);
        int lo = (int) Math.floor(idx);
        int hi = (int) Math.ceil(idx);
        if (lo == hi) return sorted[lo];
        double frac = idx - lo;
        return sorted[lo] * (1 - frac) + sorted[hi] * frac;
    }
}
