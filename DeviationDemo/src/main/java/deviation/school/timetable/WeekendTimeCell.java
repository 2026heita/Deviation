package deviation.school.timetable;

/**
 * 周末课表单元格（Phase 1：空占位，Phase 2 填充内容）
 */
public class WeekendTimeCell {
    private final WeekendDay day;
    private final WeekendTimeSlot timeSlot;

    public WeekendTimeCell(WeekendDay day, WeekendTimeSlot timeSlot) {
        this.day = day;
        this.timeSlot = timeSlot;
    }

    public WeekendDay getDay() { return day; }
    public WeekendTimeSlot getTimeSlot() { return timeSlot; }

    @Override
    public String toString() {
        return "[" + day.getDisplayName() + " " + timeSlot.getDisplayName() + "]";
    }
}
