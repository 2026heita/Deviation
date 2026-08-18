package deviation.model;

public enum NpcProfile {
    STABLE_TOP("稳定第一", 0.8, 0.7, 0.9, 0.6),
    MATH_MONSTER("数学怪物", 0.6, 1.0, 0.5, 0.7),
    ENGLISH_STABLE("英语稳定", 0.7, 0.6, 0.8, 0.8),
    PHYSICS_TALENT("物理天赋", 0.5, 0.8, 0.9, 0.6),
    HISTORY_LATE_BLOOMER("历史后劲", 0.4, 0.5, 0.7, 0.9),
    HIGH_PRESSURE_SPRINTER("高压冲刺", 0.9, 0.9, 0.4, 0.5),
    HIDDEN_WORKER("隐性努力", 0.7, 0.8, 0.7, 0.7),
    SLACKER_SWING("摆烂波动", 0.3, 0.4, 0.6, 0.6),
    FAMILY_PRESSURE("家庭压力", 0.6, 0.6, 0.5, 0.8),
    LATE_RISER("后期上浮", 0.5, 0.5, 0.6, 0.9),
    
    EXTREME_PERFORMER("极限执行者", 0.9, 0.9, 0.3, 0.9),
    STEADY_MANAGER("稳态管理者", 0.5, 0.5, 0.95, 0.4),
    INFO_HUNTER("信息猎手", 0.7, 0.7, 0.5, 0.95);

    private final String name;
    private final double mathBias;
    private final double physicsBias;
    private final double stabilityBias;
    private final double recoveryBias;

    NpcProfile(String name, double mathBias, double physicsBias, double stabilityBias, double recoveryBias) {
        this.name = name;
        this.mathBias = mathBias;
        this.physicsBias = physicsBias;
        this.stabilityBias = stabilityBias;
        this.recoveryBias = recoveryBias;
    }

    public String getName() { return name; }
    public double getMathBias() { return mathBias; }
    public double getPhysicsBias() { return physicsBias; }
    public double getStabilityBias() { return stabilityBias; }
    public double getRecoveryBias() { return recoveryBias; }
}