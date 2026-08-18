package deviation.school.timetable;

import deviation.model.Subject;

/**
 * 课程块 - 表示一个时间段内的课程安排
 */
public class ClassBlock {
    private final TimeSlot slot;
    private final Subject subject;
    private final BlockType type;

    public ClassBlock(TimeSlot slot, Subject subject, BlockType type) {
        this.slot = slot;
        this.subject = subject;
        this.type = type;
    }

    public TimeSlot getSlot() { return slot; }
    public Subject getSubject() { return subject; }
    public BlockType getType() { return type; }

    @Override
    public String toString() {
        return slot + " | " + type + " | " + (subject != null ? subject.getChineseName() : "无科目");
    }
}
