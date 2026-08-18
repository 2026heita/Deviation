
package deviation.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GrowthNode {
    private String id;
    private String name;
    private String displayName;
    private String description;
    private int progressWeeks;
    private int requiredWeeks;
    private boolean completed;
    private List<String> prerequisites;
    private int layer;
    private String effectDescription;
    
    // 状态Modifier系统 - 明确的数值效果
    private Map<String, Double> modifiers;
    
    // 可视化解锁特征（用于UI显示哪些功能已解锁）
    private List<String> unlockedFeatures;

    public GrowthNode(String id, String name, String description, int requiredWeeks,
                      double modifier, List<String> prerequisites, int layer) {
        this(id, name, name, description, "", requiredWeeks,
              new HashMap<>(), Arrays.asList(), prerequisites, layer);
    }

    public GrowthNode(String id, String name, String displayName, String description, int requiredWeeks,
                      List<String> prerequisites, int layer) {
        this(id, name, displayName, description, "", requiredWeeks,
              new HashMap<>(), Arrays.asList(), prerequisites, layer);
    }

    public GrowthNode(String id, String name, String displayName, String description, int requiredWeeks,
                      Map<String, Double> modifiers, List<String> unlockedFeatures,
                      List<String> prerequisites, int layer) {
        this(id, name, displayName, description, "", requiredWeeks, modifiers, unlockedFeatures, prerequisites, layer);
    }

    public GrowthNode(String id, String name, String displayName, String description, String effectDesc,
                      int requiredWeeks, Map<String, Double> modifiers, List<String> unlockedFeatures,
                      List<String> prerequisites, int layer) {
        this.id = id;
        this.name = name;
        this.displayName = displayName;
        this.description = description;
        this.effectDescription = effectDesc;
        this.progressWeeks = 0;
        this.requiredWeeks = requiredWeeks;
        this.completed = false;
        this.modifiers = modifiers;
        this.unlockedFeatures = unlockedFeatures;
        this.prerequisites = prerequisites;
        this.layer = layer;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public int getProgressWeeks() { return progressWeeks; }
    public int getRequiredWeeks() { return requiredWeeks; }
    public boolean isCompleted() { return completed; }
    public List<String> getPrerequisites() { return prerequisites; }
    public int getLayer() { return layer; }
    public Map<String, Double> getModifiers() { return modifiers; }
    public List<String> getUnlockedFeatures() { return unlockedFeatures; }
    public String getEffectDescription() { return effectDescription; }

    public void addProgress() {
        progressWeeks++;
        if (progressWeeks >= requiredWeeks) {
            completed = true;
        }
    }

    /** Snapshot 恢复专用：直接还原进度（不触发任何回调 / 奖励 / 事件）。 */
    public void restoreProgress(int weeks) {
        this.progressWeeks = Math.max(0, weeks);
        this.completed = this.progressWeeks >= this.requiredWeeks;
    }

    // 获取当前进度下的Modifier值（按进度百分比计算）
    public double getModifier(String key) {
        if (!modifiers.containsKey(key)) return 0.0;
        double progress = isCompleted() ? 1.0 : (double) progressWeeks / requiredWeeks;
        return modifiers.get(key) * progress;
    }

    public boolean arePrerequisitesMet(Map<String, GrowthNode> allNodes) {
        if (prerequisites == null || prerequisites.isEmpty()) return true;
        for (String prereqId : prerequisites) {
            GrowthNode prereq = allNodes.get(prereqId);
            if (prereq == null || !prereq.isCompleted()) return false;
        }
        return true;
    }

    public boolean isUnlocked(Map<String, GrowthNode> allNodes) {
        return progressWeeks > 0 || arePrerequisitesMet(allNodes);
    }
}

