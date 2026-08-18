package deviation.config;

/**
 * 学业进度计算配置
 * 集中管理所有与 effectiveAbility 相关的参数
 */
public final class AcademicProgressConfig {
    
    // ========== AcademicIndex 权重 ==========
    public static final double ACADEMIC_MASTERY_WEIGHT = 0.35;
    public static final double ACADEMIC_PROFICIENCY_WEIGHT = 0.30;
    public static final double ACADEMIC_CONFIDENCE_WEIGHT = 0.15;
    public static final double ACADEMIC_FORGETTING_WEIGHT = 0.10;
    public static final double ACADEMIC_TREND_WEIGHT = 0.10;
    
    // ========== effectiveAbility 缩放参数 ==========
    public static final double PROGRESS_TO_ABILITY_SCALE = 0.5;
    public static final double MIN_EFFECTIVE_ABILITY = 0.0;
    public static final double MAX_EFFECTIVE_ABILITY = 100.0;
    
    // ========== StudyAllocation 加成参数 ==========
    public static final double STUDY_MAX_BONUS = 0.15;
    public static final double MASTERY_STUDY_WEIGHT = 1.0;
    public static final double PROFICIENCY_STUDY_WEIGHT = 1.0;
    
    // ========== StudyAllocation 负增长 microGain 参数 ==========
    // 当基础 gain <= 0 时，自习分配提供的正向 microGain 缩放因子
    public static final double MASTERY_MICRO_GAIN_SCALE = 2.0;
    public static final double PROFICIENCY_MICRO_GAIN_SCALE = 2.0;
    
    private AcademicProgressConfig() {
        // 防止实例化
    }
}
