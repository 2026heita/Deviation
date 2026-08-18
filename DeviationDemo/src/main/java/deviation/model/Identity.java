package deviation.model;

public enum Identity {
    NONE("人格未固化", "无长期稳定行为模式"),
    EXTREME_EXECUTOR("极限执行者", "长期冲分形成的高压适应人格"),
    STEADY_MANAGER("稳态管理者", "长期稳定形成的平衡发展人格"),
    RECOVERY_PLANNER("恢复规划者", "长期修复形成的状态管理人格"),
    INFO_HUNTER("信息猎手", "长期探索形成的信息收集人格");

    private final String name;
    private final String description;

    Identity(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }

    // 获取人格效果（根据强度调整）
    public double getEfficiencyBonus(double strength, boolean isCrisis) {
        double multiplier = 0.5 + (strength / 100.0) * 0.5; // 强度0~100对应乘数0.5~1.0
        if (isCrisis) multiplier *= 0.5; // 危机期效果减半
        
        switch(this) {
            case EXTREME_EXECUTOR: return 0.10 * multiplier; // 冲分效率 +10%（最高）
            case STEADY_MANAGER: return 0.0 * multiplier; // 效率中性
            case RECOVERY_PLANNER: return -0.05 * multiplier; // 效率略降
            case INFO_HUNTER: return 0.05 * multiplier; // 信息效率略高
            default: return 0.0;
        }
    }

    public double getFatigueRecoveryModifier(double strength, boolean isCrisis) {
        double multiplier = 0.5 + (strength / 100.0) * 0.5;
        if (isCrisis) multiplier *= 0.5;
        
        switch(this) {
            case EXTREME_EXECUTOR: return -0.15 * multiplier; // 疲劳恢复 -15%
            case STEADY_MANAGER: return 0.10 * multiplier; // 恢复 +10%
            case RECOVERY_PLANNER: return 0.30 * multiplier; // 恢复 +30%
            case INFO_HUNTER: return 0.05 * multiplier; // 恢复 +5%
            default: return 0.0;
        }
    }

    public double getEmotionStabilityModifier(double strength, boolean isCrisis) {
        double multiplier = 0.5 + (strength / 100.0) * 0.5;
        if (isCrisis) multiplier *= -1.0; // 危机期情绪更不稳定！
        
        switch(this) {
            case EXTREME_EXECUTOR: return -0.05 * multiplier; // 情绪波动略增
            case STEADY_MANAGER: return 0.20 * multiplier; // 情绪稳定 +20%
            case RECOVERY_PLANNER: return 0.10 * multiplier; // 情绪稳定 +10%
            case INFO_HUNTER: return -0.10 * multiplier; // 情绪波动略大
            default: return 0.0;
        }
    }

    public double getInfoGainBonus(double strength, boolean isCrisis) {
        double multiplier = 0.5 + (strength / 100.0) * 0.5;
        if (isCrisis) multiplier *= 0.5;
        
        switch(this) {
            case INFO_HUNTER: return 0.25 * multiplier; // 信息收益 +25%
            case STEADY_MANAGER: return 0.05 * multiplier; // 信息收益 +5%
            case EXTREME_EXECUTOR: return -0.05 * multiplier; // 信息收益 -5%
            case RECOVERY_PLANNER: return 0.0 * multiplier;
            default: return 0.0;
        }
    }
    
    // 获取考试波动修正
    public double getExamVolatilityModifier(double strength, boolean isCrisis) {
        if (isCrisis) return 2.0; // 危机期波动大增！
        
        double multiplier = 0.5 + (strength / 100.0) * 0.5;
        switch(this) {
            case EXTREME_EXECUTOR: return 1.4 * multiplier; // 波动放大40%
            case STEADY_MANAGER: return 0.6 * multiplier; // 波动缩小40%
            case RECOVERY_PLANNER: return 0.9 * multiplier; // 波动略小
            case INFO_HUNTER: return 1.1 * multiplier; // 波动略大
            default: return 1.0;
        }
    }
}
