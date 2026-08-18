package deviation.school.timetable;

/**
 * 时间段块类型枚举
 */
public enum BlockType {
    /** 正常上课 */
    CLASS,
    /** 自习课 */
    STUDY,
    /** 休息 */
    BREAK,
    /** 测验 */
    QUIZ,
    /** 自由时间 */
    FREE_TIME;

    public String getDisplayName() {
        switch (this) {
            case CLASS: return "上课";
            case STUDY: return "自习";
            case BREAK: return "休息";
            case QUIZ: return "测验";
            case FREE_TIME: return "自由";
            default: return name();
        }
    }
}
