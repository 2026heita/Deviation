package deviation.ui;

import deviation.gameplay.effect.EffectContainer;
import deviation.gameplay.effect.EffectType;
import deviation.gameplay.effect.StateReason;

import java.util.List;

/**
 * Effect → UI 中文语义映射层。
 *
 * 职责：
 * - EffectType → 中文描述
 * - Effect 值 → 趋势描述（非数值）
 * - StateReason → 可读解释
 *
 * 原则：
 * - 禁止输出数值
 * - 禁止输出英文 enum
 * - 禁止输出原始 reasonId
 */
public final class EffectUIAdapter {

    private EffectUIAdapter() {}

    // ==================== EffectType → 中文 ====================

    public static String effectTypeName(EffectType type) {
        switch (type) {
            case LEARNING_EFFICIENCY: return "学习效率";
            case LOGIC_THINKING: return "逻辑思维";
            case LANGUAGE_PERCEPTION: return "语言感知";
            case MEMORY_STABILITY: return "记忆稳定";
            case OBSERVATION_SENSITIVITY: return "观察敏感";
            case FATIGUE: return "疲劳";
            case FOCUS: return "专注";
            case SOCIAL_ENERGY: return "社交能量";
            case RECOVERY_RATE: return "恢复速率";
            case CONFIDENCE: return "自信";
            case MENTAL_PRESSURE: return "精神压力";
            case EMOTION_STABILITY: return "情绪稳定";
            case EXPLORATION_TENDENCY: return "探索倾向";
            case COGNITIVE_BIAS: return "认知偏移";
            case SELF_CONSISTENCY: return "自我一致";
            case STRATEGY_INERTIA: return "策略惯性";
            default: return type.name();
        }
    }

    // ==================== 值 → 趋势描述 ====================

    public static String describeTrend(double value, EffectType type) {
        if (type == EffectType.FATIGUE || type == EffectType.MENTAL_PRESSURE) {
            // 越高越负面
            if (value > 0.35) return "持续上升";
            if (value > 0.15) return "缓慢上升";
            if (value > 0.03) return "轻微波动";
            if (value < -0.15) return "明显恢复";
            if (value < -0.03) return "正在缓解";
            return "平稳";
        }

        if (type == EffectType.CONFIDENCE || type == EffectType.SOCIAL_ENERGY
                || type == EffectType.FOCUS || type == EffectType.RECOVERY_RATE) {
            // 越高越正面
            if (value > 0.25) return "明显增强";
            if (value > 0.08) return "持续增强";
            if (value > 0.02) return "缓慢提升";
            if (value < -0.25) return "明显下降";
            if (value < -0.08) return "持续下降";
            if (value < -0.02) return "轻微下滑";
            return "平稳";
        }

        // 通用（观察敏感、认知偏移等）
        if (value > 0.25) return "显著增强";
        if (value > 0.1) return "逐渐增强";
        if (value > 0.02) return "微弱变化";
        if (value < -0.25) return "明显减弱";
        if (value < -0.1) return "逐渐减弱";
        if (value < -0.02) return "微弱减弱";
        return "平稳";
    }

    // ==================== 状态倾向描述 ====================

    /** 根据 effect 状态生成人类可读倾向描述 */
    public static String describeStateTendency(EffectContainer container) {
        if (container == null) return "暂无状态数据";

        double fatigue = container.getModifierSum(EffectType.FATIGUE);
        double social = container.getModifierSum(EffectType.SOCIAL_ENERGY);
        double observation = container.getModifierSum(EffectType.OBSERVATION_SENSITIVITY);
        double pressure = container.getModifierSum(EffectType.MENTAL_PRESSURE);
        double learning = container.getModifierSum(EffectType.LEARNING_EFFICIENCY);
        double confidence = container.getModifierSum(EffectType.CONFIDENCE);

        // 多条件组合描述
        if (fatigue > 0.25 && social < -0.1)
            return "你最近更倾向独处，社交意愿持续下降。";
        if (observation > 0.15 && pressure > 0.2)
            return "你对细节越来越敏感，但同时也承受着某种无形压力。";
        if (observation > 0.15)
            return "你开始注意到一些平时被忽略的细节。";
        if (pressure > 0.25)
            return "即使安静下来，也感觉有什么事情没做完。";
        if (learning > 0.2)
            return "你的注意力变得集中，但容易陷入单一模式。";
        if (social > 0.15 && confidence > 0.1)
            return "你越来越习惯在人群中找到自己的位置。";
        if (fatigue > 0.2)
            return "身体的疲惫感正在积累，需要注意休息。";
        if (confidence < -0.1)
            return "你对自己的判断产生了一些动摇。";
        return "一切处于平稳状态。";
    }

    // ==================== 状态指标结构化 ====================

    /**
     * 获取右侧面板的结构化状态行。
     * 返回格式：[[指标名, 趋势], ...]
     */
    public static String[][] getStatusRows(EffectContainer container) {
        if (container == null) return new String[0][0];

        EffectType[] monitored = {
            EffectType.FATIGUE,
            EffectType.MENTAL_PRESSURE,
            EffectType.OBSERVATION_SENSITIVITY,
            EffectType.SOCIAL_ENERGY,
            EffectType.LEARNING_EFFICIENCY,
            EffectType.CONFIDENCE,
        };

        String[][] rows = new String[monitored.length][2];
        for (int i = 0; i < monitored.length; i++) {
            rows[i][0] = effectTypeName(monitored[i]);
            rows[i][1] = describeTrend(container.getModifierSum(monitored[i]), monitored[i]);
        }
        return rows;
    }

    // ==================== StateReason → 中文解释 ====================

    public static String reasonToReadable(StateReason reason) {
        if (reason == null) return "";
        StringBuilder sb = new StringBuilder();
        sb.append(reason.getReasonText() != null ? reason.getReasonText() : reason.getSourceName());
        sb.append(" → ");
        sb.append(effectTypeName(reason.getEffectType()));
        sb.append(" ");
        sb.append(reason.getDelta() >= 0 ? "↑" : "↓");
        return sb.toString();
    }
}
