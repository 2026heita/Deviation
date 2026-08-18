package deviation.config;

import deviation.engine.UnlockCondition;
import deviation.engine.UnlockRuleSet;
import deviation.model.ResearchNodeData;

import java.util.*;

/**
 * 观察节点唯一定义（Immutable Single Source of Truth）
 *
 * 职责：仅描述 "节点是什么"
 * 约束：
 * - 所有字段 final
 * - 集合返回 unmodifiable 视图
 * - 无任何 setter / 可变方法 / clone()
 * - 仅 Builder 可构造
 *
 * 运行时状态请见 ObservationNodeRuntimeState
 * Modifier 效果栈请见 ModifierEffectStack
 */
public final class ObservationNodeDefinition {

    // ==================== 基础标识 ====================
    private final String nodeId;

    // ==================== Narrative 层 ====================
    private final String title;
    private final String description;          // 简介（克制、可感知）
    private final String shortHint;            // 短提示（卡片预览用）
    private final String unlockHint;           // 解锁提示
    private final String functionType;         // 功能类型描述
    private final String coreRole;             // 核心角色
    private final String tierName;             // 阶位名称
    private final List<String> behaviorTendencies;

    // ==================== Gameplay 层 ====================
    private final int researchTime;            // 研发周期（周数）
    private final float complexity;            // 复杂度（影响系统压力）
    private final UnlockRuleSet unlockRules;   // 解锁规则
    private final List<String> unlockedFeatures;
    private final Map<String, Double> modifiers;

    // ==================== Bonus 层（被 ObservationBonusRegistry 读取） ====================
    private final double observationSensitivityBonus;
    private final double hiddenEventChanceBonus;
    private final double confidenceBonus;
    private final List<String> relatedEventTags;
    private final boolean unlockSemanticConflict;

    // ==================== UI 展示层（8 段固定模板） ====================
    private final String category;             // observation / structure / dynamic
    private final int requiredProgress;
    private final String prerequisitesText;
    private final String unlockedFeaturesText;
    private final String modifiersText;
    private final String effectDescription;
    private final String researchTimeText;
    private final String costText;
    private final String lockoutText;

    // ==================== 私有构造（仅 Builder 调用） ====================

    private ObservationNodeDefinition(
            String nodeId,
            String title, String description, String shortHint, String unlockHint,
            String functionType, String coreRole, String tierName, List<String> behaviorTendencies,
            int researchTime, float complexity, UnlockRuleSet unlockRules,
            List<String> unlockedFeatures, Map<String, Double> modifiers,
            double observationSensitivityBonus, double hiddenEventChanceBonus,
            double confidenceBonus, List<String> relatedEventTags, boolean unlockSemanticConflict,
            String category, int requiredProgress, String prerequisitesText,
            String unlockedFeaturesText, String modifiersText, String effectDescription,
            String researchTimeText, String costText, String lockoutText
    ) {
        this.nodeId = nodeId;
        this.title = title;
        this.description = description;
        this.shortHint = shortHint;
        this.unlockHint = unlockHint;
        this.functionType = functionType;
        this.coreRole = coreRole;
        this.tierName = tierName;
        this.behaviorTendencies = Collections.unmodifiableList(new ArrayList<>(behaviorTendencies));
        this.researchTime = researchTime;
        this.complexity = complexity;
        this.unlockRules = unlockRules;
        this.unlockedFeatures = Collections.unmodifiableList(new ArrayList<>(unlockedFeatures));
        this.modifiers = Collections.unmodifiableMap(new HashMap<>(modifiers));
        this.observationSensitivityBonus = observationSensitivityBonus;
        this.hiddenEventChanceBonus = hiddenEventChanceBonus;
        this.confidenceBonus = confidenceBonus;
        this.relatedEventTags = Collections.unmodifiableList(new ArrayList<>(relatedEventTags));
        this.unlockSemanticConflict = unlockSemanticConflict;
        this.category = category;
        this.requiredProgress = requiredProgress;
        this.prerequisitesText = prerequisitesText;
        this.unlockedFeaturesText = unlockedFeaturesText;
        this.modifiersText = modifiersText;
        this.effectDescription = effectDescription;
        this.researchTimeText = researchTimeText;
        this.costText = costText;
        this.lockoutText = lockoutText;
    }

    // ==================== Fluent Builder ====================

    public static Builder builder(String nodeId) {
        return new Builder(nodeId);
    }

    public static class Builder {
        private String nodeId;
        // Narrative
        private String title;
        private String description;
        private String shortHint;
        private String unlockHint;
        private String functionType;
        private String coreRole;
        private String tierName;
        private List<String> behaviorTendencies = new ArrayList<>();
        // Gameplay
        private int researchTime;
        private float complexity;
        private UnlockRuleSet unlockRules;
        private List<String> unlockedFeatures = new ArrayList<>();
        private Map<String, Double> modifiers = new HashMap<>();
        // Bonus
        private double observationSensitivityBonus;
        private double hiddenEventChanceBonus;
        private double confidenceBonus;
        private List<String> relatedEventTags = new ArrayList<>();
        private boolean unlockSemanticConflict;
        // UI
        private String category;
        private int requiredProgress;
        private String prerequisitesText;
        private String unlockedFeaturesText;
        private String modifiersText;
        private String effectDescription;
        private String researchTimeText;
        private String costText;
        private String lockoutText;

        public Builder(String nodeId) { this.nodeId = nodeId; }

        // Narrative
        public Builder title(String v) { title = v; return this; }
        public Builder description(String v) { description = v; return this; }
        public Builder shortHint(String v) { shortHint = v; return this; }
        public Builder unlockHint(String v) { unlockHint = v; return this; }
        public Builder functionType(String v) { functionType = v; return this; }
        public Builder coreRole(String v) { coreRole = v; return this; }
        public Builder tierName(String v) { tierName = v; return this; }
        public Builder behaviorTendencies(List<String> v) { behaviorTendencies = new ArrayList<>(v); return this; }

        // Gameplay
        public Builder researchTime(int v) { researchTime = v; return this; }
        public Builder complexity(float v) { complexity = v; return this; }
        public Builder unlockRules(UnlockRuleSet v) { unlockRules = v; return this; }
        public Builder unlockedFeatures(List<String> v) { unlockedFeatures = new ArrayList<>(v); return this; }
        public Builder modifiers(Map<String, Double> v) { modifiers = new HashMap<>(v); return this; }

        // Bonus
        public Builder observationSensitivityBonus(double v) { observationSensitivityBonus = v; return this; }
        public Builder hiddenEventChanceBonus(double v) { hiddenEventChanceBonus = v; return this; }
        public Builder confidenceBonus(double v) { confidenceBonus = v; return this; }
        public Builder relatedEventTags(List<String> v) { relatedEventTags = new ArrayList<>(v); return this; }
        public Builder relatedEventTag(String v) { relatedEventTags.add(v); return this; }
        public Builder unlockSemanticConflict(boolean v) { unlockSemanticConflict = v; return this; }

        // UI
        public Builder category(String v) { category = v; return this; }
        public Builder requiredProgress(int v) { requiredProgress = v; return this; }
        public Builder prerequisitesText(String v) { prerequisitesText = v; return this; }
        public Builder unlockedFeaturesText(String v) { unlockedFeaturesText = v; return this; }
        public Builder modifiersText(String v) { modifiersText = v; return this; }
        public Builder effectDescription(String v) { effectDescription = v; return this; }
        public Builder researchTimeText(String v) { researchTimeText = v; return this; }
        public Builder costText(String v) { costText = v; return this; }
        public Builder lockoutText(String v) { lockoutText = v; return this; }

        public ObservationNodeDefinition build() {
            return new ObservationNodeDefinition(
                    nodeId, title, description, shortHint, unlockHint,
                    functionType, coreRole, tierName, behaviorTendencies,
                    researchTime, complexity, unlockRules,
                    unlockedFeatures, modifiers,
                    observationSensitivityBonus, hiddenEventChanceBonus,
                    confidenceBonus, relatedEventTags, unlockSemanticConflict,
                    category, requiredProgress, prerequisitesText,
                    unlockedFeaturesText, modifiersText, effectDescription,
                    researchTimeText, costText, lockoutText
            );
        }
    }

    // ==================== Getters（返回不可变视图） ====================

    public String getNodeId() { return nodeId; }

    // Narrative
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getShortHint() { return shortHint; }
    public String getUnlockHint() { return unlockHint; }
    public String getFunctionType() { return functionType; }
    public String getCoreRole() { return coreRole; }
    public String getTierName() { return tierName; }
    public List<String> getBehaviorTendencies() { return behaviorTendencies; }

    // Gameplay
    public int getResearchTime() { return researchTime; }
    public float getComplexity() { return complexity; }
    public UnlockRuleSet getUnlockRules() { return unlockRules; }
    public List<String> getUnlockedFeatures() { return unlockedFeatures; }
    public Map<String, Double> getModifiers() { return modifiers; }

    // Bonus
    public double getObservationSensitivityBonus() { return observationSensitivityBonus; }
    public double getHiddenEventChanceBonus() { return hiddenEventChanceBonus; }
    public double getConfidenceBonus() { return confidenceBonus; }
    public List<String> getRelatedEventTags() { return relatedEventTags; }
    public boolean isUnlockSemanticConflict() { return unlockSemanticConflict; }

    // UI
    public String getCategory() { return category; }
    public int getRequiredProgress() { return requiredProgress; }
    public String getPrerequisitesText() { return prerequisitesText; }
    public String getUnlockedFeaturesText() { return unlockedFeaturesText; }
    public String getModifiersText() { return modifiersText; }
    public String getEffectDescription() { return effectDescription; }
    public String getResearchTimeText() { return researchTimeText; }
    public String getCostText() { return costText; }
    public String getLockoutText() { return lockoutText; }

    // ==================== 兼容方法（返回可变副本供旧接口使用） ====================

    /** 转为旧版 ObservationNodeConfig 格式（仅用于 UI 层逐步迁移过渡） */
    public ObservationNodeConfig toLegacyConfig() {
        ObservationNodeConfig cfg = new ObservationNodeConfig();
        cfg.setNodeId(nodeId);
        cfg.setTitle(title);
        cfg.setDescription(description);
        cfg.setShortHint(shortHint);
        cfg.setUnlockHint(unlockHint);
        cfg.setCategory(category);
        cfg.setRequiredProgress(requiredProgress);
        cfg.setConfidenceBonus(confidenceBonus);
        cfg.setObservationSensitivityBonus(observationSensitivityBonus);
        cfg.setHiddenEventChanceBonus(hiddenEventChanceBonus);
        cfg.setUnlockSemanticConflict(unlockSemanticConflict);
        cfg.setRelatedEventTags(new ArrayList<>(relatedEventTags));
        cfg.setEffectDescription(effectDescription);
        cfg.setFunctionType(functionType);
        cfg.setCoreRole(coreRole);
        cfg.setTierName(tierName);
        cfg.setBehaviorTendencies(new ArrayList<>(behaviorTendencies));
        cfg.setPrerequisitesText(prerequisitesText);
        cfg.setUnlockedFeaturesText(unlockedFeaturesText);
        cfg.setModifiersText(modifiersText);
        cfg.setResearchTimeText(researchTimeText);
        cfg.setCostText(costText);
        cfg.setLockoutText(lockoutText);
        return cfg;
    }

    /** 转为 ResearchNodeData（ResearchManager 使用，返回可变副本） */
    public ResearchNodeData toResearchNodeData() {
        return new ResearchNodeData(
                researchTime,
                complexity,
                unlockRules,
                new ArrayList<>(unlockedFeatures),
                new HashMap<>(modifiers)
        );
    }

    @Override
    public String toString() {
        return "ObservationNodeDefinition{nodeId='" + nodeId + "', title='" + title + "'}";
    }
}
