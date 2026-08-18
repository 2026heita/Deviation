package deviation.model;

public class WeeklyPlan {
    private Strategy strategy;
    private Subject mainSubject;
    private Subject keepSubject;
    private Subject weakSubject;
    private LifeMode lifeMode;
    private WeekendAction weekendAction;
    private String growthNodeId;

    public WeeklyPlan() {}

    public Strategy getStrategy() { return strategy; }
    public void setStrategy(Strategy strategy) { this.strategy = strategy; }
    public Subject getMainSubject() { return mainSubject; }
    public void setMainSubject(Subject mainSubject) { this.mainSubject = mainSubject; }
    public Subject getKeepSubject() { return keepSubject; }
    public void setKeepSubject(Subject keepSubject) { this.keepSubject = keepSubject; }
    public Subject getWeakSubject() { return weakSubject; }
    public void setWeakSubject(Subject weakSubject) { this.weakSubject = weakSubject; }
    public LifeMode getLifeMode() { return lifeMode; }
    public void setLifeMode(LifeMode lifeMode) { this.lifeMode = lifeMode; }
    public WeekendAction getWeekendAction() { return weekendAction; }
    public void setWeekendAction(WeekendAction weekendAction) { this.weekendAction = weekendAction; }
    public String getGrowthNodeId() { return growthNodeId; }
    public void setGrowthNodeId(String growthNodeId) { this.growthNodeId = growthNodeId; }

    // 判断两个计划是否相似（用于策略惯性计算）
    public boolean isSimilarTo(WeeklyPlan other) {
        if (other == null) return false;
        // 比较战略
        if (this.strategy != other.strategy) return false;
        // 比较生活模式（核心）
        if (this.lifeMode != other.lifeMode) return false;
        // 比较主科是否一致
        if (this.mainSubject != other.mainSubject) return false;
        return true;
    }
}
