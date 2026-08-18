package deviation.engine;

import deviation.model.Student;
import deviation.model.Subject;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class PredictionEngine {
    private static final Random random = new Random();
    
    // 玩家预测精度（0~1，越高越准）
    private double playerPredictionAccuracy;
    
    public PredictionEngine() {
        this.playerPredictionAccuracy = 0.4; // 初始中等精度
    }
    
    // 预测分数区间
    public static class PredictionResult {
        public final double minScore;
        public final double maxScore;
        public final double confidence; // 0~1
        
        public PredictionResult(double min, double max, double conf) {
            this.minScore = Math.max(0, min);
            this.maxScore = Math.min(100, max);
            this.confidence = Math.max(0, Math.min(1, conf));
        }
        
        public String getDisplayString() {
            return String.format("[%.0f~%.0f]", 
                minScore, maxScore);
        }
        
        public String getConfidenceString() {
            return String.format("可信度：%.0f%%", confidence * 100);
        }
    }
    
    // 预测单个科目的分数
    public PredictionResult predictSubjectScore(Student student, Subject subject) {
        double baseline = student.getPerformanceBaseline() / 6; // 总分到单科
        double variance = 20 * (1 - playerPredictionAccuracy);
        double error = variance * (0.6 + random.nextDouble() * 0.8);
        
        double min = Math.max(0, baseline - error);
        double max = Math.min(100, baseline + error);
        
        // 置信度基于准确率和稳定性
        double confidence = playerPredictionAccuracy * (0.6 + student.getStabilityMemory() * 0.4);
        
        return new PredictionResult(min, max, confidence);
    }
    
    // 预测总分
    public PredictionResult predictTotalScore(Student student) {
        double baseline = student.getPerformanceBaseline();
        double variance = 100 * (1 - playerPredictionAccuracy);
        double error = variance * (0.6 + random.nextDouble() * 0.8);
        
        double min = Math.max(0, baseline - error);
        double max = Math.min(600, baseline + error);
        
        double confidence = playerPredictionAccuracy * (0.5 + student.getStabilityMemory() * 0.5);
        
        return new PredictionResult(min, max, confidence);
    }
    
    // 预测排名（仅粗略等级）
    public static enum RankTier {
        TOP("Top层"), MIDDLE("中层"), BOTTOM("底层"), UNKNOWN("未知");
        
        public final String description;
        RankTier(String desc) { this.description = desc; }
    }
    
    public RankTier predictClassRank(Student student) {
        int trueRank = student.getClassRank();
        double tierCutoff = (1 - playerPredictionAccuracy) * 5; // 误差范围
        
        if (trueRank <= 3 + tierCutoff) {
            return RankTier.TOP;
        } else if (trueRank >= 15 - tierCutoff) {
            return RankTier.BOTTOM;
        } else {
            return RankTier.MIDDLE;
        }
    }
    
    // 获取预测准确率
    public double getPredictionAccuracy() { return playerPredictionAccuracy; }
    
    // 更新预测准确率（通过考试获取真实数据提升）
    public void updateAccuracyFromExam(double improvement) {
        this.playerPredictionAccuracy = Math.min(0.95, 
            this.playerPredictionAccuracy + improvement);
    }
}
