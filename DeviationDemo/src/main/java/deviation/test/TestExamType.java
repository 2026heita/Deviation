package deviation.test;

import deviation.data.WeekCalendar;
import deviation.model.*;

public class TestExamType {
    public static void main(String[] args) {
        ExamType t = WeekCalendar.getExamType(1);
        System.out.println("Week 1 exam type: " + t + " isNone=" + (t == ExamType.NONE));
        System.out.println("Week 4: " + WeekCalendar.getExamType(4));
        System.out.println("Week 2: " + WeekCalendar.getExamType(2));
    }
}
