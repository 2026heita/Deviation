package deviation.engine;

/**
 * 研发任务快照（Gameplay Schema v1.0 — 周驱动模型持久化）
 *
 * 职责：
 * - 只保存 ResearchTask 的运行时状态
 * - 不保存任何 Runtime 引用
 * - 不保存 Modifier 对象
 */
public class ResearchTaskSnapshot {

    private final String nodeId;
    private final int remainingWeeks;
    private final int totalWeeks;
    private final float weekEfficiency;
    private final boolean paused;

    public ResearchTaskSnapshot(String nodeId, int remainingWeeks, int totalWeeks,
                                float weekEfficiency, boolean paused) {
        this.nodeId = nodeId;
        this.remainingWeeks = remainingWeeks;
        this.totalWeeks = totalWeeks;
        this.weekEfficiency = weekEfficiency;
        this.paused = paused;
    }

    /** 从 ResearchTask 创建快照 */
    public static ResearchTaskSnapshot from(ResearchTask task) {
        return new ResearchTaskSnapshot(
                task.getNodeId(),
                task.getRemainingWeeks(),
                task.getTotalWeeks(),
                task.getWeekEfficiency(),
                task.isPaused()
        );
    }

    /** 从快照重建 ResearchTask */
    public ResearchTask toTask() {
        ResearchTask task = new ResearchTask(nodeId, totalWeeks);
        task.restoreRemainingWeeks(remainingWeeks);
        task.markInitialized();          // ✅ 快照恢复的任务已存在，允许推进
        task.setWeekEfficiency(weekEfficiency);
        task.setPaused(paused);
        return task;
    }

    public String getNodeId() { return nodeId; }
    public int getRemainingWeeks() { return remainingWeeks; }
    public int getTotalWeeks() { return totalWeeks; }
    public float getWeekEfficiency() { return weekEfficiency; }
    public boolean isPaused() { return paused; }
}
