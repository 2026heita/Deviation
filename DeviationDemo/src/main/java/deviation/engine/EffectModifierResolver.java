package deviation.engine;

import deviation.gameplay.effect.EffectContainer;
import deviation.gameplay.effect.EffectType;
import deviation.model.Student;

/**
 * EffectModifierResolver：把 active Effects 解析为统一学习倍率的单一入口。
 *
 * 语义：
 *   learningMultiplier = 1.0 + EffectRules.clamp(LEARNING_EFFICIENCY, Σ value)
 *
 * 聚合只在本类定义一次（复用 EffectContainer 的 clamp 聚合）。
 * 不在此消费的其他 EffectType（MOOD/SOCIAL/LUCK 等）保持原样，不臆造学习倍率。
 * GrowthEngine 不遍历 EffectContainer，只接收最终 multiplier。
 */
public final class EffectModifierResolver {

    private EffectModifierResolver() {}

    /**
     * 计算某学生的学习效率倍率（来自 active LEARNING_EFFICIENCY effects）。
     * 单位语义：value 为小数倍率增量，1.0 表示无影响。
     */
    public static double learningMultiplier(Student student) {
        if (student == null) return 1.0;
        EffectContainer container = student.getEffectContainer();
        if (container == null) return 1.0;
        double sum = container.getModifierSum(EffectType.LEARNING_EFFICIENCY);
        return 1.0 + sum;
    }
}