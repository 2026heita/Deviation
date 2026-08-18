package deviation.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * 研发持久化数据对象（Gameplay Schema v1.0 — Runtime Persistence Layer）
 *
 * 职责：
 * - 纯数据载体，可序列化
 * - 不包含任何 Runtime 引用
 * - 不包含任何 Modifier 对象
 */
public class ResearchSaveData {

    private int maxResearchSlots;
    private float timeScale;
    private List<String> completedNodes;
    private List<ResearchTaskSnapshot> activeTasks;

    public ResearchSaveData() {
        this.maxResearchSlots = 1;
        this.timeScale = 1.0f;
        this.completedNodes = new ArrayList<>();
        this.activeTasks = new ArrayList<>();
    }

    // Getters / Setters
    public int getMaxResearchSlots() { return maxResearchSlots; }
    public void setMaxResearchSlots(int maxResearchSlots) { this.maxResearchSlots = maxResearchSlots; }

    public float getTimeScale() { return timeScale; }
    public void setTimeScale(float timeScale) { this.timeScale = timeScale; }

    public List<String> getCompletedNodes() { return completedNodes; }
    public void setCompletedNodes(List<String> completedNodes) { this.completedNodes = completedNodes; }

    public List<ResearchTaskSnapshot> getActiveTasks() { return activeTasks; }
    public void setActiveTasks(List<ResearchTaskSnapshot> activeTasks) { this.activeTasks = activeTasks; }
}
