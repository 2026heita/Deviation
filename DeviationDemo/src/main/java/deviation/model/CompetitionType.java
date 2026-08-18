package deviation.model;

public enum CompetitionType {
    STABLE_TOP("稳定第一", "成绩一直稳定在前列"),
    MATH_MONSTER("数学怪物", "理科碾压型选手"),
    ENGLISH_STABLE("英语稳定", "文科发挥很稳"),
    PHYSICS_TALENT("物理天赋", "理科思维突出"),
    HISTORY_LATE_BLOOMER("历史后劲", "最近进步很快"),
    HIGH_PRESSURE_SPRINTER("高压冲刺", "压力下爆发型"),
    HIDDEN_WORKER("隐性努力", "暗中很努力"),
    SLACKER_SWING("摆烂波动", "状态起伏不定"),
    FAMILY_PRESSURE("家庭压力", "被家庭推着走"),
    LATE_RISER("后期上浮", "后程发力型"),
    EXTREME_PERFORMER("极限执行者", "执行力极强"),
    STEADY_MANAGER("稳态管理者", "节奏控制得很好"),
    INFO_HUNTER("信息猎手", "消息很灵通"),
    RIVAL("竞争对手", "直接竞争对手"),
    OBSERVER("观察者", "默默关注一切"),
    STRUGGLER("挣扎者", "在及格线徘徊"),
    DEFAULT_STUDENT("同学", "普通同学");

    private final String displayName;
    private final String description;

    CompetitionType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }

    public static CompetitionType fromProfile(NpcProfile profile) {
        if (profile == null) return DEFAULT_STUDENT;
        switch (profile) {
            case STABLE_TOP: return STABLE_TOP;
            case MATH_MONSTER: return MATH_MONSTER;
            case ENGLISH_STABLE: return ENGLISH_STABLE;
            case PHYSICS_TALENT: return PHYSICS_TALENT;
            case HISTORY_LATE_BLOOMER: return HISTORY_LATE_BLOOMER;
            case HIGH_PRESSURE_SPRINTER: return HIGH_PRESSURE_SPRINTER;
            case HIDDEN_WORKER: return HIDDEN_WORKER;
            case SLACKER_SWING: return SLACKER_SWING;
            case FAMILY_PRESSURE: return FAMILY_PRESSURE;
            case LATE_RISER: return LATE_RISER;
            case EXTREME_PERFORMER: return EXTREME_PERFORMER;
            case STEADY_MANAGER: return STEADY_MANAGER;
            case INFO_HUNTER: return INFO_HUNTER;
            default: return DEFAULT_STUDENT;
        }
    }
}
