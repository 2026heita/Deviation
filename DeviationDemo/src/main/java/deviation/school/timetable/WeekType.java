package deviation.school.timetable;

/**
 * 周类型枚举 - 定义一周课程表的主题和分布特征
 */
public enum WeekType {
    /** 数理化占比高 - 理科强化周 */
    SCIENCE_WEEK("数理化占比高"),

    /** 文史政占比高 - 文科强化周 */
    ARTS_WEEK("文史政占比高"),

    /** 自习课占比最高 60%+ */
    SELF_STUDY_WEEK("自习课为主"),

    /** 科目顺序随机 - 干扰周 */
    DISTURBANCE_WEEK("科目顺序随机"),

    /** 高频早测 - 测验周 */
    QUIZ_WEEK("高频早测"),

    /** 完全随机 - 混沌周 */
    RANDOM_WEEK("完全随机"),

    /** 所有科目均匀分布 */
    BALANCED_WEEK("均匀分布");

    private final String description;

    WeekType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public String getDisplayName() {
        switch (this) {
            case SCIENCE_WEEK: return "理科强化周";
            case ARTS_WEEK: return "文科强化周";
            case SELF_STUDY_WEEK: return "自习周";
            case DISTURBANCE_WEEK: return "干扰周";
            case QUIZ_WEEK: return "测验周";
            case RANDOM_WEEK: return "混沌周";
            case BALANCED_WEEK: return "均衡周";
            default: return name();
        }
    }

    @Override
    public String toString() {
        return name() + "(" + description + ")";
    }
}
