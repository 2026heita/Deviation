package deviation.model;

/**
 * 节点研发状态枚举（Gameplay Schema v1.0）
 */
public enum ResearchStatus {
    LOCKED,        // 前置条件未满足，不可研发
    AVAILABLE,     // 前置条件已满足，可开始研发
    RESEARCHING,   // 正在研发中
    COMPLETED      // 研发已完成
}
