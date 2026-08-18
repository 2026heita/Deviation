package deviation.gameplay.weekend;

import deviation.gameplay.effect.EffectModifier;
import deviation.gameplay.effect.StateReason;
import deviation.school.timetable.WeekendDay;
import deviation.school.timetable.WeekendTimeSlot;

import java.util.Collections;
import java.util.List;

/**
 * 周末行动结果：记录一次行动的完整产出。
 *
 * 用途：
 * - replay/debug
 * - NPC 行为分析
 * - 事件触发判断
 */
public final class WeekendActionResult {

    private final int week;
    private final WeekendDay day;
    private final WeekendTimeSlot slot;
    private final WeekendActionType actionType;
    private final List<EffectModifier> generatedEffects;
    private final List<StateReason> generatedReasons;
    private final List<String> specialEvents; // 触发的特殊事件标识

    public WeekendActionResult(int week, WeekendDay day, WeekendTimeSlot slot,
                               WeekendActionType actionType, List<EffectModifier> generatedEffects,
                               List<StateReason> generatedReasons, List<String> specialEvents) {
        this.week = week;
        this.day = day;
        this.slot = slot;
        this.actionType = actionType;
        this.generatedEffects = List.copyOf(generatedEffects);
        this.generatedReasons = List.copyOf(generatedReasons);
        this.specialEvents = List.copyOf(specialEvents);
    }

    public int getWeek() { return week; }
    public WeekendDay getDay() { return day; }
    public WeekendTimeSlot getSlot() { return slot; }
    public WeekendActionType getActionType() { return actionType; }
    public List<EffectModifier> getGeneratedEffects() { return generatedEffects; }
    public List<StateReason> getGeneratedReasons() { return generatedReasons; }
    public List<String> getSpecialEvents() { return specialEvents; }

    @Override
    public String toString() {
        return "[WeekendResult] week=" + week + " " + day + "/" + slot
            + " → " + actionType + " (" + generatedEffects.size() + " effects)";
    }
}
