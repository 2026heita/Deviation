package deviation.school.timetable;

/**
 * 周末日期枚举
 */
public enum WeekendDay {
    SATURDAY("周六"),
    SUNDAY("周日");

    private final String displayName;

    WeekendDay(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
