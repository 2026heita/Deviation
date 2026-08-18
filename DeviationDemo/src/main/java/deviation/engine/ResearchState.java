package deviation.engine;

import java.util.*;

/**
 * 研发调度状态（Scheduler State）
 * 
 * 职责：仅管理研发调度缓存。
 * - active tasks（正在进行的任务）
 * - remaining weeks（任务剩余周数）
 * - paused / priority（任务调度属性）
 * - slot management（槽位管理）
 * 
 * 禁止：
 * - completed / unlocked 状态（属于 RuntimeState）
 * - progress 计算（属于 ResearchTask）
 * - effect / feature 状态（属于 Derived Layer）
 * 
 * Scheduler Layer 只负责：时间推进。
 */
public class ResearchState {
    private int maxResearchSlots;
    private Map<String, ResearchTask> activeResearchTasks;   // nodeId → ResearchTask

    public ResearchState() {
        maxResearchSlots = 1;
        activeResearchTasks = new HashMap<>();
    }

    // ==================== 槽位管理 ====================

    public int getMaxResearchSlots() { return maxResearchSlots; }

    public void increaseSlots(int amount) {
        maxResearchSlots += amount;
    }

    public int getAvailableSlots() {
        return maxResearchSlots - activeResearchTasks.size();
    }

    // ==================== 任务查询 ====================

    public boolean isResearching(String nodeId) {
        return activeResearchTasks.containsKey(nodeId);
    }

    public float getProgress(String nodeId) {
        ResearchTask task = activeResearchTasks.get(nodeId);
        return task != null ? task.getProgress() : 0f;
    }

    public int getRemainingWeeks(String nodeId) {
        ResearchTask task = activeResearchTasks.get(nodeId);
        return task != null ? task.getRemainingWeeks() : 0;
    }

    public List<String> getActiveNodeIds() {
        return new ArrayList<>(activeResearchTasks.keySet());
    }

    public int getActiveCount() {
        return activeResearchTasks.size();
    }

    // ==================== 内部操作（仅 ResearchManager 调用） ====================

    void addTask(String nodeId, ResearchTask task) {
        activeResearchTasks.put(nodeId, task);
    }

    void removeTask(String nodeId) {
        activeResearchTasks.remove(nodeId);
    }

    Map<String, ResearchTask> getAllTasks() {
        return activeResearchTasks;
    }

    /** 清空所有状态（用于 import 前重置） */
    void clear() {
        activeResearchTasks.clear();
        maxResearchSlots = 1;
    }

    void setMaxResearchSlots(int slots) {
        maxResearchSlots = Math.max(1, slots);
    }
}
