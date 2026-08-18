package deviation.model;

/**
 * 解锁条件（Gameplay Schema v1.0 — Unified Unlock Rule System）
 *
 * 单个判断条件，与规则类型配对。
 */
public class UnlockCondition {

    private final UnlockRuleType type;
    private final String targetId;        // 节点ID / 事件ID / 成就ID / flagID
    private final float thresholdValue;   // 用于 RUNTIME_THRESHOLD
    private final boolean requiredState;  // 是否必须成立（默认 true）

    /** 节点/事件/成就完成条件 */
    public UnlockCondition(UnlockRuleType type, String targetId) {
        this(type, targetId, 0f, true);
    }

    /** 运行时阈值条件 */
    public UnlockCondition(UnlockRuleType type, float thresholdValue, boolean requiredState) {
        this(type, null, thresholdValue, requiredState);
    }

    private UnlockCondition(UnlockRuleType type, String targetId,
                            float thresholdValue, boolean requiredState) {
        this.type = type;
        this.targetId = targetId;
        this.thresholdValue = thresholdValue;
        this.requiredState = requiredState;
    }

    public UnlockRuleType getType() { return type; }
    public String getTargetId() { return targetId; }
    public float getThresholdValue() { return thresholdValue; }
    public boolean isRequiredState() { return requiredState; }
}
