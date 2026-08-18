package deviation.gameplay.effect;

/**
 * 状态来源解释：记录“为什么某个 effect 会变化”。
 *
 * 用途：
 * - 玩家端：“你最近长期处于高疲劳+高观察敏感，因此更容易注意异常细节”
 * - NPC 端：林越 MentalPressure↑ 的原因 = 月考失利 + 连续被观察 + 周末家庭冲突
 * - debug：快速定位状态变化来源
 * - balance：分析哪些 source 对数值影响最大
 *
 * 这是“长期状态游戏”必须有的系统。
 */
public final class StateReason {

    private final String sourceId;
    private final String sourceName;        // 人类可读的原因描述
    private final int week;                 // 产生周
    private final EffectType effectType;
    private final double delta;             // 变化量
    private final String reasonText;        // 详细说明
    private final boolean hidden;           // 是否对玩家隐藏
    private final int priority;             // 优先级（越高越重要，用于 UI 排序）

    public StateReason(String sourceId, String sourceName, int week, EffectType effectType,
                       double delta, String reasonText, boolean hidden, int priority) {
        this.sourceId = sourceId;
        this.sourceName = sourceName;
        this.week = week;
        this.effectType = effectType;
        this.delta = delta;
        this.reasonText = reasonText;
        this.hidden = hidden;
        this.priority = priority;
    }

    /** 快速构造（默认 hidden=false, priority=0） */
    public static StateReason simple(String sourceId, String sourceName, int week,
                                     EffectType effectType, double delta) {
        return new StateReason(sourceId, sourceName, week, effectType, delta, "", false, 0);
    }

    public String getSourceId() { return sourceId; }
    public String getSourceName() { return sourceName; }
    public int getWeek() { return week; }
    public EffectType getEffectType() { return effectType; }
    public double getDelta() { return delta; }
    public String getReasonText() { return reasonText; }
    public boolean isHidden() { return hidden; }
    public int getPriority() { return priority; }

    @Override
    public String toString() {
        String sign = delta >= 0 ? "+" : "";
        return sourceName + " → " + effectType.getDisplayName()
            + sign + String.format("%.3f", delta)
            + " (第" + week + "周)";
    }
}
