package deviation.model;

/**
 * 解锁规则类型（Gameplay Schema v1.0 — Unified Unlock Rule System）
 */
public enum UnlockRuleType {
    NODE_COMPLETED,         // 完成指定节点
    EVENT_TRIGGERED,        // 触发特殊事件（预留）
    ACHIEVEMENT_UNLOCKED,   // 获得指定成就（预留）
    RUNTIME_THRESHOLD,      // 运行时数值条件
    CUSTOM_FLAG             // 隐藏状态 / 阴影状态
}
