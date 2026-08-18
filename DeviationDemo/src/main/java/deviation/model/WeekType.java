package deviation.model;

public enum WeekType {
    BASELINE("入学适应+基础测评"),
    QUIZ("小测"),
    NORMAL("正常调整"),
    MONTHLY("月考"),
    FLUCTUATION("月考后波动"),
    QUIZ2("第二次小测"),
    PRESSURE("期中前压力周"),
    MIDTERM("期中考试+阶段结算");

    private final String description;

    WeekType(String description) {
        this.description = description;
    }

    public String getDescription() { return description; }
}
