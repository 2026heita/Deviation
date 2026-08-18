package deviation.model;

public enum Strategy {
    AGGRESSIVE("冲分型", "高风险高收益，追求快速涨分", 0.7, 0.2, 0.1, 1.3, 1.2, 0.8),
    STABLE("稳定型", "均衡发展，稳中求进", 0.4, 0.4, 0.2, 1.0, 1.0, 1.0),
    RECOVERY("修复型", "降低疲劳，恢复状态", 0.2, 0.3, 0.5, 0.8, 1.1, 1.3),
    EXPLORATORY("探索型", "信息收集，观察NPC", 0.3, 0.3, 0.4, 0.9, 1.0, 1.1);

    private final String name;
    private final String description;
    private final double mainWeight;
    private final double keepWeight;
    private final double weakWeight;
    private final double efficiencyModifier;
    private final double fatigueModifier;
    private final double recoveryModifier;

    Strategy(String name, String description, double mainWeight, double keepWeight, double weakWeight, double efficiencyModifier, double fatigueModifier, double recoveryModifier) {
        this.name = name;
        this.description = description;
        this.mainWeight = mainWeight;
        this.keepWeight = keepWeight;
        this.weakWeight = weakWeight;
        this.efficiencyModifier = efficiencyModifier;
        this.fatigueModifier = fatigueModifier;
        this.recoveryModifier = recoveryModifier;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public double getMainWeight() { return mainWeight; }
    public double getKeepWeight() { return keepWeight; }
    public double getWeakWeight() { return weakWeight; }
    public double getEfficiencyModifier() { return efficiencyModifier; }
    public double getFatigueModifier() { return fatigueModifier; }
    public double getRecoveryModifier() { return recoveryModifier; }
}
