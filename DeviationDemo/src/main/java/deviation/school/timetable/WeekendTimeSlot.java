package deviation.school.timetable;

/**
 * 周末时段枚举（三时段结构）
 */
public enum WeekendTimeSlot {
    MORNING("上午"),
    AFTERNOON("下午"),
    NIGHT("晚自习");

    private final String displayName;

    WeekendTimeSlot(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
