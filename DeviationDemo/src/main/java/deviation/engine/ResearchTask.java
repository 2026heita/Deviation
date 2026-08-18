package deviation.engine;

/**
 * 运行时研发任务（Gameplay Schema v1.0 — 周驱动模型）
 * 每个正在研发的节点对应一个 ResearchTask。
 *
 * 设计原则：
 * - 按"游戏周数"推进，非实时推进
 * - 每过一周：remainingWeeks -= 1
 * - remainingWeeks <= 0 时完成
 */
public class ResearchTask {
    private final String nodeId;
    private final int totalWeeks;        // 总需周数（来自 ResearchNodeData.researchTime）
    private int remainingWeeks;          // 剩余周数
    private boolean initialized;         // 是否已初始化完成（防御隐式首次触发）
    private boolean paused;              // 是否暂停
    private float weekEfficiency;        // 每周效率系数（默认 1.0，表示每周减 1 周）

    public ResearchTask(String nodeId, int totalWeeks) {
        this.nodeId = nodeId;
        this.totalWeeks = totalWeeks;
        this.remainingWeeks = totalWeeks;
        this.initialized = false;        // 创建时未初始化，等待显式确认
        this.paused = false;
        this.weekEfficiency = 1.0f;
    }

    /** 显式标记任务已初始化完成（仅 ResearchManager.startResearch 调用） */
    public void markInitialized() {
        this.initialized = true;
    }

    /**
     * 推进一周 — 仅在游戏过周时调用（GameEngine.processWeek → ResearchManager.onWeekPassed）
     * 防御：未初始化的任务不会被推进，防止渲染前隐式触发
     */
    public void onWeekPassed() {
        if (!initialized) return;        // ❌ 防御：初始化前禁止推进
        if (paused) return;
        remainingWeeks -= (int) Math.ceil(weekEfficiency);
        if (remainingWeeks < 0) remainingWeeks = 0;
    }

    /** 获取研发进度 [0.0 ~ 1.0] */
    public float getProgress() {
        if (totalWeeks <= 0) return 1.0f;
        return Math.min(1.0f, (float) (totalWeeks - remainingWeeks) / totalWeeks);
    }

    /** 是否已完成 */
    public boolean isComplete() {
        return remainingWeeks <= 0;
    }

    /** 剩余周数 */
    public int getRemainingWeeks() {
        return remainingWeeks;
    }

    /** 总需周数 */
    public int getTotalWeeks() {
        return totalWeeks;
    }

    // Runtime state
    public String getNodeId() { return nodeId; }
    public boolean isPaused() { return paused; }
    public void setPaused(boolean paused) { this.paused = paused; }
    public void setWeekEfficiency(float efficiency) { this.weekEfficiency = efficiency; }
    public float getWeekEfficiency() { return weekEfficiency; }

    /** 直接恢复剩余周数（用于持久化重建） */
    public void restoreRemainingWeeks(int weeks) {
        this.remainingWeeks = Math.max(0, Math.min(weeks, totalWeeks));
    }
}
