package deviation.gameplay.effect;

/**
 * 不可变效果修饰器。
 *
 * 规则：
 * - 所有字段 final，创建后不可修改
 * - 更新只能 replace（新实例替换旧实例）
 * - sourceId 用于溯源（哪个系统/事件产生）
 * - sourceCategory 用于分类过滤（weekend / npc / class / event）
 *
 * value 规则：
 * - 正 = 增益，负 = 衰减
 * - 单位由 EffectType 定义，EffectContainer 负责归一化
 */
public final class EffectModifier {

    private final String sourceId;
    private final EffectType effectType;
    private final double value;
    private final int duration;       // 持续周数，-1 = 永久
    private final boolean stackable;  // 是否可叠加（同 sourceId + type）
    private final String sourceCategory;
    private final EffectLayer layer;  // K.1: 效果层级
    private final String reasonId;    // Phase L: 对应 StateReason 的 sourceId

    public EffectModifier(String sourceId, EffectType effectType, double value,
                          int duration, boolean stackable, String sourceCategory, EffectLayer layer) {
        this(sourceId, effectType, value, duration, stackable, sourceCategory, layer, sourceId);
    }

    public EffectModifier(String sourceId, EffectType effectType, double value,
                          int duration, boolean stackable, String sourceCategory, EffectLayer layer,
                          String reasonId) {
        this.sourceId = sourceId;
        this.effectType = effectType;
        this.value = value;
        this.duration = duration;
        this.stackable = stackable;
        this.sourceCategory = sourceCategory;
        this.layer = layer;
        this.reasonId = reasonId;
    }

    /** 快速构造：持续 1 周，不可叠加，category = "default", layer = TEMPORARY */
    public static EffectModifier oneShot(String sourceId, EffectType type, double value) {
        return new EffectModifier(sourceId, type, value, 1, false, "default", EffectLayer.TEMPORARY);
    }

    /** 快速构造：持续 N 周，不可叠加 */
    public static EffectModifier lasting(String sourceId, EffectType type, double value, int weeks) {
        return new EffectModifier(sourceId, type, value, weeks, false, "default", EffectLayer.TEMPORARY);
    }

    /** 快速构造：永久效果 */
    public static EffectModifier permanent(String sourceId, EffectType type, double value) {
        return new EffectModifier(sourceId, type, value, -1, false, "permanent", EffectLayer.BASE);
    }

    public String getSourceId() { return sourceId; }
    public EffectType getEffectType() { return effectType; }
    public double getValue() { return value; }
    public int getDuration() { return duration; }
    public boolean isStackable() { return stackable; }
    public String getSourceCategory() { return sourceCategory; }
    public EffectLayer getLayer() { return layer; }
    public String getReasonId() { return reasonId; }

    /** 返回剩余周数（-1 仍为永久） */
    public int getRemainingDuration() { return duration; }

    /** 衰减一周后返回新实例（原始不变） */
    public EffectModifier tickDown() {
        if (duration == -1) return this;
        if (duration <= 1) return null; // 过期
        return new EffectModifier(sourceId, effectType, value, duration - 1, stackable, sourceCategory, layer, reasonId);
    }

    @Override
    public String toString() {
        String dur = duration == -1 ? "永久" : duration + "周";
        return "[Effect] " + effectType.getDisplayName() + " " + (value >= 0 ? "+" : "") + value
            + " 来源=" + sourceId + " 持续=" + dur + " 类别=" + sourceCategory;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EffectModifier)) return false;
        EffectModifier m = (EffectModifier) o;
        return sourceId.equals(m.sourceId) && effectType == m.effectType;
    }

    @Override
    public int hashCode() {
        return 31 * sourceId.hashCode() + effectType.hashCode();
    }
}
