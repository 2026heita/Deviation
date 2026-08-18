package deviation.config;

import deviation.model.ExamType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * DistributionLock 配置参数
 */
public final class DistributionConfig {
    
    /** 跨层边界惩罚阈值 */
    public static final double CROSS_TIER_PENALTY = 0.08;
    
    /** 最大总分修正比例 */
    public static final double MAX_TOTAL_CORRECTION_RATIO = 0.06;
    
    /** 基础漂移范围 (±3%) */
    public static final double BASE_DRIFT_RANGE = 0.06;
    
    /** 天花板软化阈值 (97%) */
    public static final double CEILING_SOFTEN_THRESHOLD = 0.97;
    
    /** 天花板软化强度 */
    public static final double CEILING_SOFTEN_STRENGTH = 0.015;
    
    /** 考试类型漂移系数（不可修改） */
    public static final Map<ExamType, Double> EXAM_TYPE_DRIFT;
    
    /** 考试类型方差缩放系数（不可修改） */
    public static final Map<ExamType, Double> EXAM_TYPE_VARIANCE_SCALE;
    
    static {
        EnumMap<ExamType, Double> driftMap = new EnumMap<>(ExamType.class);
        driftMap.put(ExamType.NONE, 0.0);
        driftMap.put(ExamType.BASELINE, 0.0);
        driftMap.put(ExamType.QUIZ, -0.02);
        driftMap.put(ExamType.MONTHLY, 0.0);
        driftMap.put(ExamType.MIDTERM, 0.01);
        EXAM_TYPE_DRIFT = Collections.unmodifiableMap(driftMap);
        
        EnumMap<ExamType, Double> varianceMap = new EnumMap<>(ExamType.class);
        varianceMap.put(ExamType.NONE, 1.0);
        varianceMap.put(ExamType.BASELINE, 1.0);
        varianceMap.put(ExamType.QUIZ, 0.8);
        varianceMap.put(ExamType.MONTHLY, 1.0);
        varianceMap.put(ExamType.MIDTERM, 1.0);
        EXAM_TYPE_VARIANCE_SCALE = Collections.unmodifiableMap(varianceMap);
    }
    
    private DistributionConfig() {}
}
