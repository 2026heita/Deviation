package deviation.model;

public enum WeekendAction {
    DEEP_PRACTICE("深度刷题", 0.1, 10, -5),
    ERROR_REVIEW("错题复盘", 0.05, 5, 5),
    FULL_REST("完全休息", -0.1, -15, 15),
    INFO_SEARCH("信息搜索", 0.0, 0, 5),
    OBSERVE_CLASSMATE("观察同学", 0.0, 0, 10),
    FAMILY_HANDLE("家庭处理", -0.05, 5, -10),
    FREE_ENTERTAINMENT("自由娱乐", -0.08, 5, 10);

    private final String name;
    private final double efficiencyBonus;
    private final int fatigueChange;
    private final int emotionChange;

    WeekendAction(String name, double efficiencyBonus, int fatigueChange, int emotionChange) {
        this.name = name;
        this.efficiencyBonus = efficiencyBonus;
        this.fatigueChange = fatigueChange;
        this.emotionChange = emotionChange;
    }

    public String getName() { return name; }
    public double getEfficiencyBonus() { return efficiencyBonus; }
    public int getFatigueChange() { return fatigueChange; }
    public int getEmotionChange() { return emotionChange; }
}
