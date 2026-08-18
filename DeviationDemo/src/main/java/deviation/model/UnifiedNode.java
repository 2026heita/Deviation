package deviation.model;

import deviation.core.GameContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统一节点模型
 * 用于观察树、方法树、自我系、阴影系的统一数据结构
 */
public class UnifiedNode {

    // 核心字段
    private String id;                          // 唯一标识
    private String name;                        // 节点名称
    private String displayName;                 // 显示名称
    private int layer;                          // 层级
    private List<String> prerequisites;         // 前置节点ID
    private boolean unlocked;                   // 是否解锁
    private boolean completed;                  // 是否已完成

    // 进度相关
    private int progress;                       // 进度（0-100）
    private int requiredProgress;              // 解锁阈值

    // 树类型标识
    private String treeType;                    // observation / method / identity / shadow

    // 描述和效果
    private String description;                 // 描述
    private String effectDescription;           // 效果描述

    // 数值效果（通用结构）
    private Map<String, Integer> effects;

    // 扩展字段（用于未来功能）
    private Map<String, Object> metadata;

    // 可见性等级（0未知 / 1部分 / 2完整）
    private int visibilityLevel;

    // 节点行为系统
    private NodeAction action;

    // 构造函数
    public UnifiedNode(String id, String name, int layer, String treeType) {
        this.id = id;
        this.name = name;
        this.displayName = name;
        this.layer = layer;
        this.treeType = treeType;
        this.prerequisites = new ArrayList<>();
        this.unlocked = false;
        this.completed = false;
        this.progress = 0;
        this.requiredProgress = 100;
        this.effects = new HashMap<>();
        this.metadata = new HashMap<>();
        this.visibilityLevel = 0; // 默认未知
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public int getLayer() {
        return layer;
    }

    public void setLayer(int layer) {
        this.layer = layer;
    }

    public List<String> getPrerequisites() {
        return prerequisites;
    }

    public void setPrerequisites(List<String> prerequisites) {
        this.prerequisites = prerequisites;
    }

    public void addPrerequisite(String prerequisiteId) {
        this.prerequisites.add(prerequisiteId);
    }

    public boolean isUnlocked() {
        return unlocked;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress, GameContext context) {
        boolean wasCompleted = this.completed;
        this.progress = Math.max(0, Math.min(100, progress)); // 限制在0-100之间
        if (this.progress >= this.requiredProgress) {
            this.completed = true;
            // 如果之前未完成，现在完成了，触发 onComplete
            if (!wasCompleted && this.action != null) {
                this.action.onComplete(this, context);
            }
        }
    }
    
    // 保持向后兼容的方法
    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
        if (this.progress >= this.requiredProgress) {
            this.completed = true;
        }
    }

    public void setUnlocked(boolean unlocked, GameContext context) {
        boolean wasUnlocked = this.unlocked;
        this.unlocked = unlocked;
        // 如果之前未解锁，现在解锁了，触发 onUnlock
        if (!wasUnlocked && unlocked && this.action != null) {
            this.action.onUnlock(this, context);
        }
    }
    
    // 保持向后兼容的方法
    public void setUnlocked(boolean unlocked) {
        this.unlocked = unlocked;
    }

    public NodeAction getAction() {
        return action;
    }

    public void setAction(NodeAction action) {
        this.action = action;
    }

    public void addProgress() {
        this.setProgress(this.progress + 1);
    }

    public int getRequiredProgress() {
        return requiredProgress;
    }

    public void setRequiredProgress(int requiredProgress) {
        this.requiredProgress = requiredProgress;
    }

    public String getTreeType() {
        return treeType;
    }

    public void setTreeType(String treeType) {
        this.treeType = treeType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getEffectDescription() {
        return effectDescription;
    }

    public void setEffectDescription(String effectDescription) {
        this.effectDescription = effectDescription;
    }

    public Map<String, Integer> getEffects() {
        return effects;
    }

    public void setEffects(Map<String, Integer> effects) {
        this.effects = effects;
    }

    public void addEffect(String key, int value) {
        this.effects.put(key, value);
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public void addMetadata(String key, Object value) {
        this.metadata.put(key, value);
    }

    public int getVisibilityLevel() {
        return visibilityLevel;
    }

    public void setVisibilityLevel(int visibilityLevel) {
        this.visibilityLevel = visibilityLevel;
    }

    /**
     * 检查节点是否可以解锁（基于前置节点）
     */
    public boolean canUnlock(Map<String, UnifiedNode> allNodes) {
        if (prerequisites.isEmpty()) {
            return true; // 没有前置条件
        }
        for (String prereqId : prerequisites) {
            UnifiedNode prereqNode = allNodes.get(prereqId);
            if (prereqNode == null || !prereqNode.isCompleted()) {
                return false;
            }
        }
        return true;
    }
}
