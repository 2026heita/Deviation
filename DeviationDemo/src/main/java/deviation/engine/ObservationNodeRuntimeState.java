package deviation.engine;

/**
 * 观察节点运行时状态（Runtime State）
 *
 * 职责：仅描述 "节点当前发生了什么"
 * 约束：
 * - 与 ObservationNodeDefinition 完全解耦
 * - Definition 不可变，RuntimeState 可变
 * - Modifier 回写不影响 Definition
 *
 * 适用场景：
 * - 研发进度追踪
 * - 临时 buff 附加
 * - save/load 状态序列化
 * - event rollback / timeline rewind / simulation replay
 */
public class ObservationNodeRuntimeState {

    private final String nodeId;

    // --- 进度与状态 ---
    private int currentProgress;
    private boolean unlocked;
    private boolean researching;
    private boolean completed;

    // --- 临时效果（不影响 Definition） ---
    private boolean temporaryDebuff;
    private double temporarySpeedMultiplier = 1.0;

    public ObservationNodeRuntimeState(String nodeId) {
        this.nodeId = nodeId;
        this.currentProgress = 0;
        this.unlocked = false;
        this.researching = false;
        this.completed = false;
        this.temporaryDebuff = false;
        this.temporarySpeedMultiplier = 1.0;
    }

    // ==================== Getters / Setters ====================

    public String getNodeId() { return nodeId; }

    public int getCurrentProgress() { return currentProgress; }
    public void setCurrentProgress(int progress) { this.currentProgress = Math.max(0, progress); }
    public void addProgress() { this.currentProgress++; }

    public boolean isUnlocked() { return unlocked; }
    public void setUnlocked(boolean unlocked) { this.unlocked = unlocked; }

    public boolean isResearching() { return researching; }
    public void setResearching(boolean researching) { this.researching = researching; }

    public boolean isCompleted() { return completed; }
    public void setCompleted(boolean completed) { this.completed = completed; }

    // --- 临时效果 ---

    public boolean isTemporaryDebuff() { return temporaryDebuff; }
    public void setTemporaryDebuff(boolean debuff) { this.temporaryDebuff = debuff; }

    public double getTemporarySpeedMultiplier() { return temporarySpeedMultiplier; }
    public void setTemporarySpeedMultiplier(double multiplier) { this.temporarySpeedMultiplier = multiplier; }

    // ==================== 状态重置（用于 rollback / replay） ====================

    public void reset() {
        currentProgress = 0;
        unlocked = false;
        researching = false;
        completed = false;
        temporaryDebuff = false;
        temporarySpeedMultiplier = 1.0;
    }

    @Override
    public String toString() {
        return "ObservationNodeRuntimeState{nodeId='" + nodeId +
                "', progress=" + currentProgress +
                ", unlocked=" + unlocked +
                ", researching=" + researching +
                ", completed=" + completed + "}";
    }
}
