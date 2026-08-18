package deviation.engine;

/**
 * 解锁规则类型（Gameplay Schema v1.0 — Unified Unlock Rule System）
 */
public enum UnlockRuleType {
    NODE_COMPLETED,    // 指定节点已完成
    NODE_ACTIVE,       // 指定节点正在研发
    SLOT_AVAILABLE,    // 有可用槽位
    STAGE_REACHED      // 达到指定阶段
}
