package deviation.gameplay.effect;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 效果快照：记录某一时刻所有 effect 的最终值。
 *
 * 用途：
 * - debug：查看某周所有 effect 状态
 * - 平衡性分析：统计长期趋势
 * - NPC 行为分析：对比 NPC 与玩家的 effect 差异
 * - replay：回放某一周的状态
 */
public final class EffectSnapshot {

    private final int week;
    private final String entityName;
    private final Map<EffectType, Double> finalValues;
    private final long timestamp;

    public EffectSnapshot(int week, String entityName, Map<EffectType, Double> finalValues) {
        this.week = week;
        this.entityName = entityName;
        this.finalValues = Collections.unmodifiableMap(new LinkedHashMap<>(finalValues));
        this.timestamp = System.currentTimeMillis();
    }

    /** 从 EffectContainer 快速生成 */
    public static EffectSnapshot fromContainer(int week, String entityName, EffectContainer container) {
        Map<EffectType, Double> values = new LinkedHashMap<>();
        for (EffectType type : EffectType.values()) {
            double modifierSum = container.getModifierSum(type);
            if (Math.abs(modifierSum) > 0.0001) {
                values.put(type, EffectRules.clamp(type, modifierSum));
            }
        }
        return new EffectSnapshot(week, entityName, values);
    }

    public int getWeek() { return week; }
    public String getEntityName() { return entityName; }
    public long getTimestamp() { return timestamp; }

    /** 获取某类型的最终修正量（已 clamp） */
    public double getValue(EffectType type) {
        return finalValues.getOrDefault(type, 0.0);
    }

    /** 所有有效值（只读） */
    public Map<EffectType, Double> getFinalValues() {
        return finalValues;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("[Snapshot] week=").append(week).append(" entity=").append(entityName);
        for (Map.Entry<EffectType, Double> e : finalValues.entrySet()) {
            double v = e.getValue();
            sb.append("\n  ").append(e.getKey().getDisplayName())
              .append("=").append(v >= 0 ? "+" : "").append(String.format("%.3f", v));
        }
        return sb.toString();
    }
}
