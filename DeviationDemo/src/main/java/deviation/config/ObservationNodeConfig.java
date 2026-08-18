package deviation.config;

import java.util.ArrayList;
import java.util.List;

public class ObservationNodeConfig {

    private String nodeId;
    private String title;
    private String description;
    private String shortHint;
    private String unlockHint;
    private String category; // observation / structure / dynamic
    private int requiredProgress;
    private double confidenceBonus;
    private double observationSensitivityBonus;
    private double hiddenEventChanceBonus;
    private boolean unlockSemanticConflict;
    private List<String> relatedEventTags;
    private String effectDescription;
    private String functionType;        // 功能类型描述
    private String coreRole;            // 核心作用描述
    private String tierName;            // 阶数名称
    private List<String> behaviorTendencies; // 行为倾向列表

    // UI展示字段（严格对应8段模板）
    private String prerequisitesText;   // 前置条件展示文本
    private String unlockedFeaturesText; // 解锁功能展示文本
    private String modifiersText;       // 数值效果展示文本
    private String researchTimeText;    // 研发周期展示文本
    private String costText;            // 代价展示文本
    private String lockoutText;         // 未研发限制展示文本

    public ObservationNodeConfig() {
        this.relatedEventTags = new ArrayList<>();
        this.behaviorTendencies = new ArrayList<>();
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getShortHint() {
        return shortHint;
    }

    public void setShortHint(String shortHint) {
        this.shortHint = shortHint;
    }

    public String getUnlockHint() {
        return unlockHint;
    }

    public void setUnlockHint(String unlockHint) {
        this.unlockHint = unlockHint;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getRequiredProgress() {
        return requiredProgress;
    }

    public void setRequiredProgress(int requiredProgress) {
        this.requiredProgress = requiredProgress;
    }

    public double getConfidenceBonus() {
        return confidenceBonus;
    }

    public void setConfidenceBonus(double confidenceBonus) {
        this.confidenceBonus = confidenceBonus;
    }

    public double getObservationSensitivityBonus() {
        return observationSensitivityBonus;
    }

    public void setObservationSensitivityBonus(double observationSensitivityBonus) {
        this.observationSensitivityBonus = observationSensitivityBonus;
    }

    public double getHiddenEventChanceBonus() {
        return hiddenEventChanceBonus;
    }

    public void setHiddenEventChanceBonus(double hiddenEventChanceBonus) {
        this.hiddenEventChanceBonus = hiddenEventChanceBonus;
    }

    public boolean isUnlockSemanticConflict() {
        return unlockSemanticConflict;
    }

    public void setUnlockSemanticConflict(boolean unlockSemanticConflict) {
        this.unlockSemanticConflict = unlockSemanticConflict;
    }

    public List<String> getRelatedEventTags() {
        return relatedEventTags;
    }

    public void setRelatedEventTags(List<String> relatedEventTags) {
        this.relatedEventTags = relatedEventTags;
    }

    public String getEffectDescription() {
        return effectDescription;
    }

    public void setEffectDescription(String effectDescription) {
        this.effectDescription = effectDescription;
    }

    public void addRelatedEventTag(String tag) {
        this.relatedEventTags.add(tag);
    }

    // 新增字段 getter/setter
    public String getFunctionType() { return functionType; }
    public void setFunctionType(String functionType) { this.functionType = functionType; }

    public String getCoreRole() { return coreRole; }
    public void setCoreRole(String coreRole) { this.coreRole = coreRole; }

    public String getTierName() { return tierName; }
    public void setTierName(String tierName) { this.tierName = tierName; }

    public List<String> getBehaviorTendencies() { return behaviorTendencies; }
    public void setBehaviorTendencies(List<String> behaviorTendencies) { this.behaviorTendencies = behaviorTendencies; }
    public void addBehaviorTendency(String tendency) { this.behaviorTendencies.add(tendency); }

    // UI展示字段 getter/setter
    public String getPrerequisitesText() { return prerequisitesText; }
    public void setPrerequisitesText(String text) { this.prerequisitesText = text; }

    public String getUnlockedFeaturesText() { return unlockedFeaturesText; }
    public void setUnlockedFeaturesText(String text) { this.unlockedFeaturesText = text; }

    public String getModifiersText() { return modifiersText; }
    public void setModifiersText(String text) { this.modifiersText = text; }

    public String getResearchTimeText() { return researchTimeText; }
    public void setResearchTimeText(String text) { this.researchTimeText = text; }

    public String getCostText() { return costText; }
    public void setCostText(String text) { this.costText = text; }

    public String getLockoutText() { return lockoutText; }
    public void setLockoutText(String text) { this.lockoutText = text; }

    @Override
    public String toString() {
        return "ObservationNodeConfig{" +
                "nodeId='" + nodeId + '\'' +
                ", title='" + title + '\'' +
                '}';
    }

    /** 深拷贝（用于运行时实例重建） */
    public ObservationNodeConfig clone() {
        ObservationNodeConfig copy = new ObservationNodeConfig();
        copy.nodeId = this.nodeId;
        copy.title = this.title;
        copy.description = this.description;
        copy.shortHint = this.shortHint;
        copy.unlockHint = this.unlockHint;
        copy.category = this.category;
        copy.requiredProgress = this.requiredProgress;
        copy.confidenceBonus = this.confidenceBonus;
        copy.observationSensitivityBonus = this.observationSensitivityBonus;
        copy.hiddenEventChanceBonus = this.hiddenEventChanceBonus;
        copy.unlockSemanticConflict = this.unlockSemanticConflict;
        copy.relatedEventTags = new ArrayList<>(this.relatedEventTags);
        copy.effectDescription = this.effectDescription;
        copy.functionType = this.functionType;
        copy.coreRole = this.coreRole;
        copy.tierName = this.tierName;
        copy.behaviorTendencies = new ArrayList<>(this.behaviorTendencies);
        copy.prerequisitesText = this.prerequisitesText;
        copy.unlockedFeaturesText = this.unlockedFeaturesText;
        copy.modifiersText = this.modifiersText;
        copy.researchTimeText = this.researchTimeText;
        copy.costText = this.costText;
        copy.lockoutText = this.lockoutText;
        return copy;
    }
}
