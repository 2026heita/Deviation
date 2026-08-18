package deviation.config;

/**
 * FinalNormalizationLayer 配置参数
 */
public final class FinalNormalizationConfig {
    
    /** 科目间差异放大系数 */
    public static final double SHAPE_AMPLIFIER = 0.04;
    
    /** SPECIAL 类型偏科额外增强系数 */
    public static final double SPECIAL_BIAS_AMPLIFIER = 1.5;
    
    /** 偏科效应缩放系数 */
    public static final double BIAS_EFFECT_SCALE = 0.015;
    
    /** 总分守恒容差 */
    public static final double TOTAL_CONSERVATION_EPSILON = 1e-4;
    
    private FinalNormalizationConfig() {}
}
