package deviation.school.timetable;

/**
 * 时间段工厂 - 集中管理所有标准时间段的创建
 * 
 * 提供静态工厂方法,用于创建学校日常的标准时间段.
 * 与 TimeSlot.java 中的静态方法功能相同,但作为独立的工厂类存在,
 * 方便扩展和统一管理.
 */
public class TimeSlotFactory {

    // ===== 私有构造函数,防止实例化 =====
    private TimeSlotFactory() {
        throw new UnsupportedOperationException("工具类不允许实例化");
    }

    // ===== 早晨时段 =====

    /** 晨读 07:00-07:15 */
    public static TimeSlot morningReading() {
        return TimeSlot.morningReading();
    }

    /** 早测 07:15-07:50 */
    public static TimeSlot morningQuiz() {
        return TimeSlot.morningQuiz();
    }

    /** 第1节课 07:50-08:30 */
    public static TimeSlot period1() {
        return TimeSlot.period1();
    }

    /** 大课间 08:30-09:00 (MANDATORY - 不可跳过) */
    public static TimeSlot bigBreak() {
        return TimeSlot.bigBreak();
    }

    /** 第2节课 09:00-09:40 */
    public static TimeSlot period2() {
        return TimeSlot.period2();
    }

    /** 第3节课 09:50-10:30 */
    public static TimeSlot period3() {
        return TimeSlot.period3();
    }

    /** 第4节课 10:40-11:20 */
    public static TimeSlot period4() {
        return TimeSlot.period4();
    }

    /** 第5节课 11:30-12:05 */
    public static TimeSlot period5() {
        return TimeSlot.period5();
    }

    // ===== 午间时段 =====

    /** 自由时间 12:05-12:45 (PLAYER BEHAVIOR INPUT - 玩家行为输入) */
    public static TimeSlot freeTime() {
        return TimeSlot.freeTime();
    }

    // ===== 下午时段 =====

    /** 下午第1节 14:20-15:00 */
    public static TimeSlot afternoon1() {
        return TimeSlot.afternoon1();
    }

    /** 下午第2节 15:10-15:50 */
    public static TimeSlot afternoon2() {
        return TimeSlot.afternoon2();
    }

    /** 下午第3节 16:00-16:40 */
    public static TimeSlot afternoon3() {
        return TimeSlot.afternoon3();
    }

    /** 下午第4节 16:50-17:35 */
    public static TimeSlot afternoon4() {
        return TimeSlot.afternoon4();
    }

    // ===== 晚间时段 =====

    /** 晚读 18:50-19:05 */
    public static TimeSlot eveningReading() {
        return TimeSlot.eveningReading();
    }

    /** 晚自习1 19:00-19:55 */
    public static TimeSlot eveningStudy1() {
        return TimeSlot.eveningStudy1();
    }

    /** 晚自习2 20:05-21:00 */
    public static TimeSlot eveningStudy2() {
        return TimeSlot.eveningStudy2();
    }

    /** 晚自习3 21:10-22:05 */
    public static TimeSlot eveningStudy3() {
        return TimeSlot.eveningStudy3();
    }

    /**
     * 获取所有标准时间段(按时间顺序)
     */
    public static TimeSlot[] allSlots() {
        return new TimeSlot[]{
            morningReading(),
            morningQuiz(),
            period1(),
            bigBreak(),
            period2(),
            period3(),
            period4(),
            period5(),
            freeTime(),
            afternoon1(),
            afternoon2(),
            afternoon3(),
            afternoon4(),
            eveningReading(),
            eveningStudy1(),
            eveningStudy2(),
            eveningStudy3()
        };
    }

    /**
     * 获取所有上课时间段(排除休息和自由时间)
     */
    public static TimeSlot[] classSlots() {
        return new TimeSlot[]{
            morningReading(),
            morningQuiz(),
            period1(),
            period2(),
            period3(),
            period4(),
            period5(),
            afternoon1(),
            afternoon2(),
            afternoon3(),
            afternoon4(),
            eveningReading(),
            eveningStudy1(),
            eveningStudy2(),
            eveningStudy3()
        };
    }
}
