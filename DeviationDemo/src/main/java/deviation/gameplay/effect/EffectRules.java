package deviation.gameplay.effect;

import java.util.EnumMap;
import java.util.Map;

/**
 * 效果规则：统一限制每种 EffectType 的取值范围（软限制）。
 *
 * 目的：
 * - 防止无限叠加（+300% 学习效率 / -200 fatigue）
 * - getFinalValue() 最后统一 clamp，不要每个系统自己限制
 * - 方便后续平衡性调整
 */
public final class EffectRules {

    private EffectRules() {}

    /** 每种 effect 的 [min, max] 范围 */
    private static final Map<EffectType, double[]> LIMITS = new EnumMap<>(EffectType.class);

    static {
        // cognitive
        LIMITS.put(EffectType.LEARNING_EFFICIENCY,     new double[] {-0.8,  1.5});
        LIMITS.put(EffectType.LOGIC_THINKING,          new double[] {-1.0,  1.0});
        LIMITS.put(EffectType.LANGUAGE_PERCEPTION,     new double[] {-1.0,  1.0});
        LIMITS.put(EffectType.MEMORY_STABILITY,        new double[] {-1.0,  1.0});
        LIMITS.put(EffectType.OBSERVATION_SENSITIVITY, new double[] {-1.0,  1.0});

        // energy
        LIMITS.put(EffectType.FATIGUE,         new double[] {0.0, 1.0});
        LIMITS.put(EffectType.FOCUS,           new double[] {-1.0, 1.0});
        LIMITS.put(EffectType.SOCIAL_ENERGY,   new double[] {-1.0, 1.0});
        LIMITS.put(EffectType.RECOVERY_RATE,   new double[] {-1.0, 1.0});

        // psychology
        LIMITS.put(EffectType.CONFIDENCE,           new double[] {-1.0, 1.0});
        LIMITS.put(EffectType.MENTAL_PRESSURE,      new double[] {0.0, 1.0});
        LIMITS.put(EffectType.EMOTION_STABILITY,    new double[] {-1.0, 1.0});
        LIMITS.put(EffectType.EXPLORATION_TENDENCY, new double[] {-1.0, 1.0});

        // hidden
        LIMITS.put(EffectType.COGNITIVE_BIAS,       new double[] {-1.0, 1.0});
        LIMITS.put(EffectType.SELF_CONSISTENCY,     new double[] {-1.0, 1.0});
        LIMITS.put(EffectType.STRATEGY_INERTIA,     new double[] {0.0, 1.0});
    }

    /** 获取某类型的限制范围，未定义则返回无限制 */
    public static double[] getLimit(EffectType type) {
        return LIMITS.get(type);
    }

    /** clamp 到合法范围 */
    public static double clamp(EffectType type, double value) {
        double[] limit = LIMITS.get(type);
        if (limit == null) return value;
        return Math.max(limit[0], Math.min(limit[1], value));
    }

    /** 获取某类型的最小值 */
    public static double getMin(EffectType type) {
        double[] limit = LIMITS.get(type);
        return limit != null ? limit[0] : Double.NEGATIVE_INFINITY;
    }

    /** 获取某类型的最大值 */
    public static double getMax(EffectType type) {
        double[] limit = LIMITS.get(type);
        return limit != null ? limit[1] : Double.POSITIVE_INFINITY;
    }
}
