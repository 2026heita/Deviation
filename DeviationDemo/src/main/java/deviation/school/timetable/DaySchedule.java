package deviation.school.timetable;

import java.util.List;
import java.util.ArrayList;
import java.util.Collections;

/**
 * 日程表 - 表示一天的课程安排
 */
public class DaySchedule {
    private final String dayName;  // 如 "周一"
    private final List<ClassBlock> blocks;

    public DaySchedule(String dayName, List<ClassBlock> blocks) {
        this.dayName = dayName;
        this.blocks = blocks != null ? new ArrayList<>(blocks) : new ArrayList<>();
    }

    public String getDayName() { return dayName; }
    public List<ClassBlock> getBlocks() { return Collections.unmodifiableList(blocks); }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(dayName).append(" ===\n");
        for (ClassBlock block : blocks) {
            sb.append("  ").append(block).append("\n");
        }
        return sb.toString();
    }
}
