
package deviation.data;

import deviation.model.ExamType;
import deviation.model.WeekType;

public class WeekCalendar {

    public static WeekType getWeekType(int week) {
        switch (week) {
            case 1: return WeekType.BASELINE;
            case 4: return WeekType.MONTHLY;
            case 8: return WeekType.MIDTERM;
            case 12: return WeekType.MONTHLY;
            case 16: return WeekType.MONTHLY;
            case 20: return WeekType.MIDTERM; // 期末
            default: return WeekType.NORMAL;
        }
    }

    public static ExamType getExamType(int week) {
        switch (week) {
            case 1: return ExamType.BASELINE;
            case 4: return ExamType.MONTHLY;
            case 8: return ExamType.MIDTERM;
            case 12: return ExamType.MONTHLY;
            case 16: return ExamType.MONTHLY;
            case 20: return ExamType.MIDTERM; // 期末
            default: return ExamType.NONE;
        }
    }

    public static String getWeekDescription(int week) {
        return getWeekType(week).getDescription();
    }
    
    public static int getTotalWeeks() {
        return 20;
    }
}
