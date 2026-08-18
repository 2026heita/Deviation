package deviation.engine;

import deviation.config.WeeklyLearningConfig;

/**
 * WeeklyLearningModifiers：本周学习效率的不可变值对象。
 *
 * 唯一公式：
 *   finalEfficiency = baseEfficiency × effectMultiplier × perturbationMultiplier
 *   然后 clamp 到 WeeklyLearningConfig 定义的合法范围。
 *
 * 用途：
 *   Engine（非 GrowthEngine）负责把 active effects 与 perturbation 解析成 multiplier，
 *   组装本对象后，将 finalEfficiency 单独传给 GrowthEngine。
 *   GrowthEngine 不再自行遍历 EffectContainer（避免二次 apply）。
 */
public final class WeeklyLearningModifiers {

    private final double baseEfficiency;
    private final double effectMultiplier;
    private final double perturbationMultiplier;
    private final double finalEfficiency;

    private WeeklyLearningModifiers(double baseEfficiency, double effectMultiplier,
                                    double perturbationMultiplier, double finalEfficiency) {
        this.baseEfficiency = baseEfficiency;
        this.effectMultiplier = effectMultiplier;
        this.perturbationMultiplier = perturbationMultiplier;
        this.finalEfficiency = finalEfficiency;
    }

    /**
     * 组装：finalEfficiency = base × effect × perturbation，clamp 后返回不可变对象。
     */
    public static WeeklyLearningModifiers compose(double baseEfficiency,
                                                  double effectMultiplier,
                                                  double perturbationMultiplier) {
        double raw = baseEfficiency * effectMultiplier * perturbationMultiplier;
        double finalEfficiency = clamp(raw,
            WeeklyLearningConfig.MIN_LEARNING_EFFICIENCY,
            WeeklyLearningConfig.MAX_LEARNING_EFFICIENCY);
        return new WeeklyLearningModifiers(baseEfficiency, effectMultiplier,
            perturbationMultiplier, finalEfficiency);
    }

    public double getBaseEfficiency() { return baseEfficiency; }
    public double getEffectMultiplier() { return effectMultiplier; }
    public double getPerturbationMultiplier() { return perturbationMultiplier; }
    public double getFinalEfficiency() { return finalEfficiency; }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public String toString() {
        return "WeeklyLearningModifiers(base=" + baseEfficiency
            + ", effect=" + effectMultiplier
            + ", perturb=" + perturbationMultiplier
            + ", final=" + finalEfficiency + ")";
    }
}