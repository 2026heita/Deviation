package deviation.gameplay.perception;

import deviation.gameplay.effect.EffectType;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 感知碎片：玩家"感受到自己正在慢慢变成某种人"的文本片段。
 *
 * 核心原则：
 * - 不弹数值，而是氛围变化
 * - 低频出现，偶尔只出现一句
 * - 不要全部出现，基于条件触发
 * - 让玩家自己意识到"我已经连续8周没主动和别人说话了"
 *
 * 输出位置：课表下方"思绪片段"小字区域
 */
public final class PerceptionFragment {

    private final String id;
    private final String text;
    private final int priority;       // 优先级（高的优先展示）
    private final int cooldownWeeks;  // 冷却周数（展示后多久不再出现）
    private final boolean hidden;     // 是否隐藏（NPC感知/背景暗示）

    public PerceptionFragment(String id, String text, int priority, int cooldownWeeks, boolean hidden) {
        this.id = id;
        this.text = text;
        this.priority = priority;
        this.cooldownWeeks = cooldownWeeks;
        this.hidden = hidden;
    }

    public String getId() { return id; }
    public String getText() { return text; }
    public int getPriority() { return priority; }
    public int getCooldownWeeks() { return cooldownWeeks; }
    public boolean isHidden() { return hidden; }

    /** 便捷构造 */
    public static PerceptionFragment normal(String id, String text, int priority) {
        return new PerceptionFragment(id, text, priority, 4, false);
    }

    public static PerceptionFragment rare(String id, String text, int priority) {
        return new PerceptionFragment(id, text, priority, 8, false);
    }

    public static PerceptionFragment hidden(String id, String text, int priority) {
        return new PerceptionFragment(id, text, priority, 12, true);
    }
}