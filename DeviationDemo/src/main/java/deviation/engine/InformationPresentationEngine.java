
package deviation.engine;

import deviation.model.Student;
import deviation.model.Subject;

public class InformationPresentationEngine {
    
    private PredictionEngine predictionEngine;
    private BeliefEngine beliefEngine;
    
    public InformationPresentationEngine(PredictionEngine pred, BeliefEngine bel) {
        this.predictionEngine = pred;
        this.beliefEngine = bel;
    }
    
    public String getTotalScoreDisplay() {
        return beliefEngine.getPlayerScoreDisplay();
    }
    
    public String getTotalScoreDisplay(Student student) {
        if (student == null) {
            return getTotalScoreDisplay();
        }
        return beliefEngine.getStudentScoreDisplay(student);
    }
    
    public String getSubjectScoreDisplay(Student student, Subject subject) {
        PredictionEngine.PredictionResult pred = predictionEngine.predictSubjectScore(student, subject);
        return pred.getDisplayString();
    }
    
    public String getRankDisplay(Student student) {
        if (student.isPlayer()) {
            // 问题1：只有考试确认过才显示真实排名，否则显示预测范围！
            // 这里我们暂时默认用置信度35%的方案！
            if (student.hasConfirmedRank(student.getClassRank())) {
                return "第" + student.getConfirmedClassRank() + "名";
            } else {
                // 显示方案A：预计4~8名（以真实rank为中心上下浮动）
                int baseRank = student.getClassRank();
                int low = Math.max(1, baseRank - 3);
                int high = Math.min(40, baseRank + 3);
                return "预计：" + low + "~" + high + "名";
            }
        } else {
            // NPC 根据信息解锁阶段显示
            int phase = student.getInfoUnlockPhase();
            if (phase >= 3) {
                return "第" + student.getClassRank() + "名";
            } else if (phase >= 2) {
                int baseRank = student.getClassRank();
                int low = Math.max(1, baseRank - 5);
                int high = Math.min(40, baseRank + 5);
                return low + "~" + high + "名";
            } else {
                return "？？？";
            }
        }
    }
    
    public String getConfidenceDisplay() {
        return String.format("%.0f%%", beliefEngine.getPlayerConfidence() * 100);
    }
    
    public String getConfidenceDisplay(Student student) {
        if (student == null) {
            return getConfidenceDisplay();
        }
        return String.format("%.0f%%", beliefEngine.getStudentConfidence(student) * 100);
    }
    
    public String getUncertaintyLevel() {
        return beliefEngine.getUncertaintyLevel();
    }
    
    public String getUncertaintyLevel(Student student) {
        if (student == null) {
            return getUncertaintyLevel();
        }
        return beliefEngine.getStudentUncertaintyLevel(student);
    }
    
    public String getBiasType(Student student) {
        return "";
    }
    
    public String getScoreRange(Student student) {
        return beliefEngine.getStudentScoreDisplay(student);
    }
    
    public double getEstimatedMean(Student student) {
        BeliefEngine.BeliefState belief = beliefEngine.getBeliefState(student);
        if (belief == null) {
            return 500;
        }
        return belief.estimatedMean;
    }
    
    public double getEstimatedVariance(Student student) {
        BeliefEngine.BeliefState belief = beliefEngine.getBeliefState(student);
        if (belief == null) {
            return 100;
        }
        return belief.estimatedVariance;
    }
}
