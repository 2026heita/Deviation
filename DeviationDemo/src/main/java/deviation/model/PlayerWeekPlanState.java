package deviation.model;

import deviation.school.timetable.WeekTimetable;

/**
 * 玩家周课表计划（自习课/自由时间行为输入）
 */
public class PlayerWeekPlanState {

    private int weekIndex;
    /** key: "dayIndex-blockIndex" → 玩家选择的科目 ID */
    private java.util.Map<String, String> studyChoices;
    /** key: "dayIndex-period" (dayIndex=5 for Sat, 6 for Sun; period="morning"/"afternoon"/"evening") → 周末行动 */
    private java.util.Map<String, String> weekendActions;

    public PlayerWeekPlanState(int weekIndex) {
        this.weekIndex = weekIndex;
        this.studyChoices = new java.util.HashMap<>();
        this.weekendActions = new java.util.HashMap<>();
    }

    public int getWeekIndex() { return weekIndex; }
    public java.util.Map<String, String> getStudyChoices() { return studyChoices; }

    public void setStudyChoice(int dayIndex, int blockIndex, String subjectId) {
        studyChoices.put(dayIndex + "-" + blockIndex, subjectId);
    }

    public String getStudyChoice(int dayIndex, int blockIndex) {
        return studyChoices.getOrDefault(dayIndex + "-" + blockIndex, null);
    }

    public int getStudyBlockCount() {
        return studyChoices.size();
    }

    // === 周末行动（周六 dayIndex=5, 周日 dayIndex=6） ===
    public void setWeekendAction(int dayIndex, String period, String action) {
        weekendActions.put(dayIndex + "-" + period, action);
    }

    public String getWeekendAction(int dayIndex, String period) {
        return weekendActions.getOrDefault(dayIndex + "-" + period, null);
    }

    /** 返回周末行动表（只读视图，key: "dayIndex-period"） */
    public java.util.Map<String, String> getWeekendActions() {
        return weekendActions;
    }

    public void copyWeekendActionsFrom(PlayerWeekPlanState other) {
        if (other == null) return;
        this.weekendActions.putAll(other.weekendActions);
    }
}
