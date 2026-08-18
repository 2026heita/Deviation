package deviation.school.timetable;

/**
 * 时间段 - 表示一天中的一个具体时间区间
 */
public class TimeSlot {
    private final String startTime;  // 如 "07:00"
    private final String endTime;    // 如 "07:15"
    private final String label;      // 如 "晨读"
    private final BlockType inherentType; // 时间段固有类型

    public TimeSlot(String startTime, String endTime, String label, BlockType inherentType) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.label = label;
        this.inherentType = inherentType;
    }

    // 向后兼容构造器
    public TimeSlot(String startTime, String endTime, String label) {
        this(startTime, endTime, label, BlockType.CLASS);
    }

    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public String getLabel() { return label; }
    public BlockType getInherentType() { return inherentType; }

    @Override
    public String toString() {
        return label + "(" + startTime + "-" + endTime + ")";
    }

    // ===== 静态工厂方法 - 创建标准时间段 =====

    public static TimeSlot morningReading() {
        return new TimeSlot("07:00", "07:15", "晨读");
    }

    public static TimeSlot morningQuiz() {
        return new TimeSlot("07:15", "07:50", "早测");
    }

    public static TimeSlot period1() {
        return new TimeSlot("07:50", "08:30", "第1节");
    }

    public static TimeSlot bigBreak() {
        return new TimeSlot("08:30", "09:00", "大课间");
    }

    public static TimeSlot period2() {
        return new TimeSlot("09:00", "09:40", "第2节");
    }

    public static TimeSlot period3() {
        return new TimeSlot("09:50", "10:30", "第3节");
    }

    public static TimeSlot period4() {
        return new TimeSlot("10:40", "11:20", "第4节");
    }

    public static TimeSlot period5() {
        return new TimeSlot("11:30", "12:05", "第5节");
    }

    public static TimeSlot freeTime() {
        return new TimeSlot("12:05", "12:45", "自由时间");
    }

    public static TimeSlot afternoon1() {
        return new TimeSlot("14:20", "15:00", "下午第1节");
    }

    public static TimeSlot afternoon2() {
        return new TimeSlot("15:10", "15:50", "下午第2节");
    }

    public static TimeSlot afternoon3() {
        return new TimeSlot("16:00", "16:40", "下午第3节");
    }

    public static TimeSlot afternoon4() {
        return new TimeSlot("16:50", "17:35", "下午第4节");
    }

    public static TimeSlot eveningReading() {
        return new TimeSlot("18:50", "19:05", "晚读");
    }

    public static TimeSlot eveningStudy1() {
        return new TimeSlot("19:00", "19:55", "晚自习1", BlockType.STUDY);
    }

    public static TimeSlot eveningStudy2() {
        return new TimeSlot("20:05", "21:00", "晚自习2", BlockType.STUDY);
    }

    public static TimeSlot eveningStudy3() {
        return new TimeSlot("21:10", "22:05", "晚自习3", BlockType.STUDY);
    }
}
