package deviation.school.timetable;

import deviation.model.Subject;

import java.util.*;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 周课程表 - 包含一周(周一~周五)的所有日程安排
 */
public class WeekTimetable {
    private final WeekType type;
    private final int weekIndex;
    private final List<DaySchedule> days;
    private final Map<Subject, Float> efficiencyModifier;
    private final Map<Subject, Float> moodImpact;
    private final Map<Subject, Float> fatigueImpact;

    public WeekTimetable(WeekType type, int weekIndex, List<DaySchedule> days,
                         Map<Subject, Float> efficiencyModifier,
                         Map<Subject, Float> moodImpact,
                         Map<Subject, Float> fatigueImpact) {
        this.type = type;
        this.weekIndex = weekIndex;
        this.days = days != null ? new ArrayList<>(days) : new ArrayList<>();
        this.efficiencyModifier = efficiencyModifier != null ? new HashMap<>(efficiencyModifier) : new HashMap<>();
        this.moodImpact = moodImpact != null ? new HashMap<>(moodImpact) : new HashMap<>();
        this.fatigueImpact = fatigueImpact != null ? new HashMap<>(fatigueImpact) : new HashMap<>();
    }

    public WeekType getType() { return type; }
    public int getWeekIndex() { return weekIndex; }
    public List<DaySchedule> getDays() { return Collections.unmodifiableList(days); }
    public Map<Subject, Float> getEfficiencyModifier() { return Collections.unmodifiableMap(efficiencyModifier); }
    public Map<Subject, Float> getMoodImpact() { return Collections.unmodifiableMap(moodImpact); }
    public Map<Subject, Float> getFatigueImpact() { return Collections.unmodifiableMap(fatigueImpact); }

    /**
     * 获取指定日子的日程
     */
    public DaySchedule getDay(int dayIndex) {
        if (dayIndex >= 0 && dayIndex < days.size()) {
            return days.get(dayIndex);
        }
        return null;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("========== 第").append(weekIndex).append("周 课程表 [").append(type).append("] ==========\n");
        for (DaySchedule day : days) {
            sb.append(day.toString());
        }
        sb.append("\n--- 效率修正 ---\n");
        for (Map.Entry<Subject, Float> e : efficiencyModifier.entrySet()) {
            sb.append("  ").append(e.getKey().getChineseName()).append(": ").append(String.format("%.2f", e.getValue())).append("\n");
        }
        sb.append("\n--- 情绪影响 ---\n");
        for (Map.Entry<Subject, Float> e : moodImpact.entrySet()) {
            sb.append("  ").append(e.getKey().getChineseName()).append(": ").append(String.format("%.2f", e.getValue())).append("\n");
        }
        sb.append("\n--- 疲劳影响 ---\n");
        for (Map.Entry<Subject, Float> e : fatigueImpact.entrySet()) {
            sb.append("  ").append(e.getKey().getChineseName()).append(": ").append(String.format("%.2f", e.getValue())).append("\n");
        }
        return sb.toString();
    }
}
