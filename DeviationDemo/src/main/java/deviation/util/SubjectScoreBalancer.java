package deviation.util;

import deviation.model.Subject;

import java.util.HashMap;
import java.util.Map;

/**
 * 科目分数平衡器
 * 用于在保持科目结构的前提下调整总分到目标值
 */
public final class SubjectScoreBalancer {
    
    private static final double EPSILON = 1e-6;
    private static final int MAX_ITERATIONS = 100;
    
    private SubjectScoreBalancer() {}
    
    /**
     * 将科目分数调整到目标总分，保持科目结构比例
     * 
     * @param scores 原始科目分数（不会被修改）
     * @param targetTotal 目标总分
     * @return 调整后的科目分数
     */
    public static Map<Subject, Double> rebalanceToTotal(Map<Subject, Double> scores, double targetTotal) {
        // 计算满分总分
        double maxTotal = ExamScoreRules.getMaxTotal();
        
        // 限制目标总分在合法范围内
        targetTotal = Math.max(0, Math.min(maxTotal, targetTotal));
        
        // 复制输入（defensive copy）
        Map<Subject, Double> result = new HashMap<>();
        for (Subject subject : Subject.coreSubjects()) {
            double score = scores.getOrDefault(subject, 0.0);
            result.put(subject, ExamScoreRules.clampScore(subject, score));
        }
        
        // 计算当前总分
        double currentTotal = 0;
        for (double score : result.values()) {
            currentTotal += score;
        }
        
        double delta = targetTotal - currentTotal;
        
        // 如果已经接近目标，直接返回
        if (Math.abs(delta) < EPSILON) {
            return result;
        }
        
        // 迭代调整
        for (int iter = 0; iter < MAX_ITERATIONS && Math.abs(delta) > EPSILON; iter++) {
            if (delta > 0) {
                // 需要增加分数：按当前分数比例分配给有空间的科目
                delta -= distributeIncrease(result, delta);
            } else {
                // 需要减少分数：按当前分数比例从有分数的科目扣除
                delta -= distributeDecrease(result, delta);
            }
            
            // 重新计算总分
            currentTotal = 0;
            for (double score : result.values()) {
                currentTotal += score;
            }
            delta = targetTotal - currentTotal;
        }
        
        return result;
    }
    
    /**
     * 分配正增量到各科目
     * @return 实际分配的增量
     */
    private static double distributeIncrease(Map<Subject, Double> scores, double delta) {
        // 计算每个科目的可用空间
        Map<Subject, Double> headroom = new HashMap<>();
        double totalHeadroom = 0;
        
        for (Subject subject : Subject.coreSubjects()) {
            double current = scores.get(subject);
            double max = subject.getMaxScore();
            double space = max - current;
            if (space > EPSILON) {
                headroom.put(subject, space);
                totalHeadroom += space;
            }
        }
        
        if (totalHeadroom < EPSILON) {
            return 0; // 所有科目都已满分
        }
        
        // 按可用空间比例分配增量
        double distributed = 0;
        for (Map.Entry<Subject, Double> entry : headroom.entrySet()) {
            Subject subject = entry.getKey();
            double space = entry.getValue();
            double proportion = space / totalHeadroom;
            double increase = delta * proportion;
            
            // 不超过可用空间
            increase = Math.min(increase, space);
            
            scores.put(subject, scores.get(subject) + increase);
            distributed += increase;
        }
        
        return distributed;
    }
    
    /**
     * 分配负增量到各科目
     * @return 实际分配的增量（负值）
     */
    private static double distributeDecrease(Map<Subject, Double> scores, double delta) {
        // 计算每个科目的可减空间
        Map<Subject, Double> reducible = new HashMap<>();
        double totalReducible = 0;
        
        for (Subject subject : Subject.coreSubjects()) {
            double current = scores.get(subject);
            if (current > EPSILON) {
                reducible.put(subject, current);
                totalReducible += current;
            }
        }
        
        if (totalReducible < EPSILON) {
            return 0; // 所有科目都已为0
        }
        
        // 按当前分数比例分配减量
        double distributed = 0;
        for (Map.Entry<Subject, Double> entry : reducible.entrySet()) {
            Subject subject = entry.getKey();
            double current = entry.getValue();
            double proportion = current / totalReducible;
            double decrease = delta * proportion; // delta 是负值
            
            // 不超过当前分数
            decrease = Math.max(decrease, -current);
            
            scores.put(subject, scores.get(subject) + decrease);
            distributed += decrease;
        }
        
        return distributed;
    }
}
