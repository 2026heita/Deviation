package deviation.engine;

/**
 * 研发运行时修改器（Gameplay Schema v1.0 — Effect Propagation + Pressure Layer）
 *
 * 职责：
 * - 聚合来自 ResearchEffectRuntime 的所有活跃修改器
 * - 结合手动设置的倍率（pause / slowdown / acceleration）
 * - 结合 SystemPressureState 对 speed/efficiency 的压制
 * - 提供最终有效倍率
 */
public class ResearchRuntimeModifier {

    private final ResearchEffectRuntime effectRuntime;   // 效果运行时
    private final SystemPressureState pressureState;      // 系统压力状态
    private float manualSpeedMultiplier;                  // 手动速度倍率（默认 1.0）
    private float manualEfficiencyMultiplier;             // 手动效率倍率（默认 1.0）
    private boolean paused;                               // 是否暂停

    public ResearchRuntimeModifier(ResearchEffectRuntime effectRuntime, SystemPressureState pressureState) {
        this.effectRuntime = effectRuntime;
        this.pressureState = pressureState;
        this.manualSpeedMultiplier = 1.0f;
        this.manualEfficiencyMultiplier = 1.0f;
        this.paused = false;
    }

    /** 设置手动全局速度倍率 */
    public void setManualSpeedMultiplier(float multiplier) {
        this.manualSpeedMultiplier = Math.max(0.0f, multiplier);
    }

    /** 设置手动效率倍率 */
    public void setManualEfficiencyMultiplier(float multiplier) {
        this.manualEfficiencyMultiplier = Math.max(0.0f, multiplier);
    }

    /** 暂停 */
    public void pause() { this.paused = true; }

    /** 恢复 */
    public void resume() { this.paused = false; }

    /**
     * 获取最终全局速度倍率
     * = manualSpeed * effectSpeed * (1 - globalPressure)
     */
    public float getEffectiveSpeedMultiplier() {
        if (paused) return 0.0f;
        float base = manualSpeedMultiplier * effectRuntime.getGlobalSpeedMultiplier();
        float pressureFactor = 1.0f - pressureState.getGlobalPressure();
        return base * Math.max(0.05f, pressureFactor); // 最低 5% 保底
    }

    /**
     * 获取最终任务效率倍率
     * = manualEfficiency * effectEfficiency * (1 - instability)
     */
    public float getEffectiveEfficiencyMultiplier() {
        if (paused) return 0.0f;
        float base = manualEfficiencyMultiplier * effectRuntime.getTaskEfficiencyMultiplier();
        float instabilityFactor = 1.0f - pressureState.getInstability();
        return base * Math.max(0.05f, instabilityFactor); // 最低 5% 保底
    }

    /** 获取有效倍率（speed * efficiency） */
    public float getEffectiveMultiplier() {
        return getEffectiveSpeedMultiplier() * getEffectiveEfficiencyMultiplier();
    }

    /** 获取额外槽位数量 */
    public int getBonusSlots() {
        return effectRuntime.getBonusSlots();
    }

    /** 获取压力状态（只读） */
    public SystemPressureState getPressureState() { return pressureState; }

    public ResearchEffectRuntime getEffectRuntime() { return effectRuntime; }
    public boolean isPaused() { return paused; }
}
