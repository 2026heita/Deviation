package deviation.util;

import deviation.model.Subject;

/**
 * 考试分数规则工具类
 * 提供统一的满分计算和分数验证
 */
public final class ExamScoreRules {
    
    private ExamScoreRules() {}
    
    /**
     * 计算所有核心科目的满分总分
     */
    public static double getMaxTotal() {
        double total = 0;
        for (Subject subject : Subject.coreSubjects()) {
            total += subject.getMaxScore();
        }
        return total;
    }
    
    /**
     * 验证分数是否在合法范围内
     */
    public static boolean isValidScore(Subject subject, double score) {
        return score >= 0 && score <= subject.getMaxScore();
    }
    
    /**
     * 将分数限制在合法范围内
     */
    public static double clampScore(Subject subject, double score) {
        return Math.max(0, Math.min(subject.getMaxScore(), score));
    }
}
