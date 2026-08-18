package deviation.engine;

/**
 * 游戏事件类型（Gameplay Schema v1.0 — Minimal Event System）
 * 仅作为 Runtime 信号类型，不绑定 UI。
 */
public enum GameEventType {
    // 研发事件
    RESEARCH_STARTED,
    RESEARCH_COMPLETED,
    RESEARCH_CANCELLED,

    // 解锁事件
    NODE_UNLOCKED,

    // 系统状态事件
    SLOT_CHANGED,
    MODIFIER_APPLIED,

    // 进度事件
    RESEARCH_PROGRESS,

    // 压力事件
    PRESSURE_INCREASED,
    PRESSURE_CRITICAL,
    SYSTEM_STABILIZED,

    // 数据源事件
    DATABASE_RELOADED
}
