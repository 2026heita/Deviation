package deviation.model;

import java.util.EnumMap;
import java.util.Map;

/**
 * ExamProfile：每个学生独立考试结构参数（最小必要）
 * 
 * - abilityVector：各科能力倾向（0~100）
 * - consistency：稳定性（越高考试波动越小）
 * - biasProfile：偏科倾向（科目间相对差异）
 */
public final class ExamProfile {

    private final Map<Subject, Double> abilityVector;
    private final double consistency;       // 0~1，越高波动越小
    private final Map<Subject, Double> biasProfile; // 科目偏科倾向

    public ExamProfile(Map<Subject, Double> abilityVector, double consistency,
                       Map<Subject, Double> biasProfile) {
        this.abilityVector = new EnumMap<>(abilityVector);
        this.consistency = Math.max(0.0, Math.min(1.0, consistency));
        this.biasProfile = new EnumMap<>(biasProfile);
    }

    public double getAbility(Subject sb) {
        Double v = abilityVector.get(sb);
        return v != null ? v : 50.0;
    }

    public double getConsistency() { return consistency; }

    public double getBias(Subject sb) {
        Double v = biasProfile.get(sb);
        return v != null ? v : 0.0;
    }

    /** 获取科目专属波动系数：强项低波动，弱项高波动 */
    public double getVarianceMultiplier(Subject sb) {
        double ability = getAbility(sb);
        // ability 越高 → 波动越小，但 consistency 越高也降低波动
        return 1.5 - (ability / 100.0) * 0.8 - consistency * 0.7;
    }
}
