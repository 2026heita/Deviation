package deviation.state;

public enum SystemState {

    STABLE,                 // 稳定状态
    HIGH_CONFIDENCE,       // 高信心
    LOW_CONFIDENCE,        // 低信心
    HIGH_RISK,             // 高风险
    BLOCKED,               // 行为被阻断
    WARNING,               // 警告状态
    RECOVERY               // 恢复中状态
}
