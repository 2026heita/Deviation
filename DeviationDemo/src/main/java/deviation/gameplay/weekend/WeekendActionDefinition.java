package deviation.gameplay.weekend;

import deviation.gameplay.effect.EffectLayer;
import deviation.gameplay.effect.EffectModifier;
import deviation.gameplay.effect.EffectType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 周末行动定义：不 enum 写死逻辑，而是数据驱动。
 *
 * 字段：
 * - id/actionType: 行动类型
 * - displayName: 显示名称
 * - description: 倾向描述（模糊，不显示数值）
 * - effectTemplates: 效果模板列表
 * - aiTags: NPC 决策标签
 * - hiddenRequirements: 隐藏解锁条件（暂未实现）
 */
public final class WeekendActionDefinition {

    private final WeekendActionType actionType;
    private final String displayName;
    private final String description;
    private final List<EffectTemplate> effectTemplates;
    private final List<String> aiTags;
    private final List<String> hiddenRequirements;

    public WeekendActionDefinition(WeekendActionType actionType, String displayName, String description,
                                   List<EffectTemplate> effectTemplates, List<String> aiTags,
                                   List<String> hiddenRequirements) {
        this.actionType = actionType;
        this.displayName = displayName;
        this.description = description;
        this.effectTemplates = List.copyOf(effectTemplates);
        this.aiTags = List.copyOf(aiTags);
        this.hiddenRequirements = List.copyOf(hiddenRequirements);
    }

    public WeekendActionType getActionType() { return actionType; }
    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public List<EffectTemplate> getEffectTemplates() { return effectTemplates; }
    public List<String> getAiTags() { return aiTags; }
    public List<String> getHiddenRequirements() { return hiddenRequirements; }

    /**
     * 效果模板：定义行动产生的 effect（不直接创建 Modifier，而是模板）。
     */
    public static final class EffectTemplate {
        private final EffectType type;
        private final double value;
        private final int duration;
        private final EffectLayer layer;

        public EffectTemplate(EffectType type, double value, int duration, EffectLayer layer) {
            this.type = type;
            this.value = value;
            this.duration = duration;
            this.layer = layer;
        }

        public static EffectTemplate temp(EffectType type, double value) {
            return new EffectTemplate(type, value, 1, EffectLayer.TEMPORARY);
        }

        public static EffectTemplate lasting(EffectType type, double value, int weeks) {
            return new EffectTemplate(type, value, weeks, EffectLayer.TEMPORARY);
        }

        public static EffectTemplate mental(EffectType type, double value, int weeks) {
            return new EffectTemplate(type, value, weeks, EffectLayer.MENTAL);
        }

        public EffectType getType() { return type; }
        public double getValue() { return value; }
        public int getDuration() { return duration; }
        public EffectLayer getLayer() { return layer; }
    }

    /** 便捷构造器 */
    public static Builder builder(WeekendActionType type, String displayName, String description) {
        return new Builder(type, displayName, description);
    }

    public static final class Builder {
        private final WeekendActionType actionType;
        private final String displayName;
        private final String description;
        private final List<EffectTemplate> effectTemplates = new ArrayList<>();
        private final List<String> aiTags = new ArrayList<>();
        private final List<String> hiddenRequirements = new ArrayList<>();

        private Builder(WeekendActionType type, String displayName, String description) {
            this.actionType = type;
            this.displayName = displayName;
            this.description = description;
        }

        public Builder effect(EffectType type, double value, int duration, EffectLayer layer) {
            effectTemplates.add(new EffectTemplate(type, value, duration, layer));
            return this;
        }

        public Builder effect(EffectType type, double value) {
            effectTemplates.add(EffectTemplate.temp(type, value));
            return this;
        }

        public Builder aiTag(String tag) {
            aiTags.add(tag);
            return this;
        }

        public WeekendActionDefinition build() {
            return new WeekendActionDefinition(actionType, displayName, description,
                effectTemplates, aiTags, hiddenRequirements);
        }
    }
}
