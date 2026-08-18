package deviation.model;

public enum LifeMode {
    STABLE_ROUTINE("稳定作息", 0.0),
    SPRINT("冲刺模式", 0.15),
    OBSERVATION("观察模式", 0.0),
    SOCIAL("社交模式", -0.05),
    LOW_POWER("低耗维持", -0.1);

    private final String name;
    private final double modifier;

    LifeMode(String name, double modifier) {
        this.name = name;
        this.modifier = modifier;
    }

    public String getName() { return name; }
    public double getModifier() { return modifier; }
}
