package deviation.engine;

/**
 * 系统压力状态（Gameplay Schema v1.0 — Pressure System）
 *
 * 职责：
 * - 追踪系统整体负载（globalPressure）
 * - 追踪并行研发压力（slotPressure）
 * - 追踪当前研发强度（researchLoad）
 * - 追踪系统波动值（instability）
 *
 * 压力来源：
 * - RESEARCH_STARTED → researchLoad ↑
 * - ACTIVE_TASKS → slotPressure ↑
 * - HIGH_COMPLEXITY_NODE → globalPressure ↑
 * - MODIFIER_STACKING → instability ↑
 *
 * 压力影响：
 * - effectiveSpeed = baseSpeed * (1 - globalPressure)
 * - effectiveEfficiency = baseEfficiency * (1 - instability)
 */
public class SystemPressureState {

    private float globalPressure;       // 系统整体负载 [0.0 ~ 1.0]
    private float slotPressure;         // 并行研发压力 [0.0 ~ 1.0]
    private float researchLoad;         // 当前研发强度 [0.0 ~ 1.0]
    private float instability;          // 系统波动值 [0.0 ~ 1.0]

    // 阈值常量
    private static final float PRESSURE_CRITICAL_THRESHOLD = 0.8f;
    private static final float PRESSURE_WARNING_THRESHOLD = 0.5f;

    // Static getters for threshold access
    public static float getPressureCriticalThreshold() { return PRESSURE_CRITICAL_THRESHOLD; }
    public static float getPressureWarningThreshold() { return PRESSURE_WARNING_THRESHOLD; }

    public SystemPressureState() {
        this.globalPressure = 0.0f;
        this.slotPressure = 0.0f;
        this.researchLoad = 0.0f;
        this.instability = 0.0f;
    }

    /**
     * 更新系统压力（由 ResearchManager 在关键操作后调用）
     *
     * @param activeTasks  正在进行的任务数
     * @param maxSlots     最大槽位数
     * @param totalComplexity 所有活跃任务的复杂度总和
     * @param modifierCount   活跃修改器数量
     */
    public void update(int activeTasks, int maxSlots, float totalComplexity, int modifierCount) {
        // Slot Pressure：占用槽位比例
        this.slotPressure = (maxSlots > 0) ? (float) activeTasks / maxSlots : 0.0f;

        // Research Load：基于活跃任务复杂度
        this.researchLoad = Math.min(1.0f, totalComplexity / 2.0f); // 2.0 为基准满载

        // Instability：基于 modifier 堆叠
        this.instability = Math.min(1.0f, modifierCount * 0.1f); // 每个 modifier +0.1

        // Global Pressure：综合计算
        this.globalPressure = clamp(0.3f * slotPressure + 0.4f * researchLoad + 0.3f * instability);
    }

    /** 衰减（压力自然消退，tick 调用） */
    public void decay(float factor) {
        this.researchLoad = Math.max(0, this.researchLoad - factor);
        this.globalPressure = clamp(this.globalPressure - factor * 0.5f);
        this.instability = clamp(this.instability - factor * 0.2f);
    }

    // ==================== 查询接口 ====================

    public float getGlobalPressure() { return globalPressure; }
    public float getSlotPressure() { return slotPressure; }
    public float getResearchLoad() { return researchLoad; }
    public float getInstability() { return instability; }

    /** 系统是否处于危险压力状态 */
    public boolean isCritical() {
        return globalPressure >= PRESSURE_CRITICAL_THRESHOLD;
    }

    /** 系统是否处于警告压力状态 */
    public boolean isWarning() {
        return globalPressure >= PRESSURE_WARNING_THRESHOLD && !isCritical();
    }

    /** 系统是否稳定 */
    public boolean isStable() {
        return globalPressure < 0.3f;
    }

    // ==================== 内部工具 ====================

    private float clamp(float v) {
        return Math.max(0.0f, Math.min(1.0f, v));
    }
}
