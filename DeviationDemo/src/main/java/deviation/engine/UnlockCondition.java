package deviation.engine;

/**
 * 解锁条件（Gameplay Schema v1.0 — Unified Unlock Rule System）
 */
public class UnlockCondition {
    private final UnlockRuleType type;
    private final String targetId;   // 节点ID / 阶段名等

    public UnlockCondition(UnlockRuleType type, String targetId) {
        this.type = type;
        this.targetId = targetId;
    }

    public UnlockRuleType getType() { return type; }
    public String getTargetId() { return targetId; }

    /** 检查条件是否满足 */
    public boolean isMet(RuntimeStateProvider state) {
        switch (type) {
            case NODE_COMPLETED: return state.isNodeCompleted(targetId);
            case NODE_ACTIVE: return state.isNodeResearching(targetId);
            case SLOT_AVAILABLE: return state.getActiveResearchSlots() < state.getMaxResearchSlots();
            default: return false;
        }
    }

    @Override
    public String toString() {
        return "UnlockCondition{" + type + " -> " + targetId + "}";
    }
}
