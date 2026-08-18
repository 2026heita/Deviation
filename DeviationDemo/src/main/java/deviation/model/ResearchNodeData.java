package deviation.model;

import deviation.engine.UnlockRuleSet;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 研发数据类（Gameplay Schema v1.0 — Unified Unlock Rule System）
 * 挂载到每个节点的研发配置信息，静态定义，不可运行时修改。
 */
public class ResearchNodeData {
    private int researchTime;                 // 研发时长（抽象时间单位）
    private float complexity;                 // 复杂度（0.0 ~ 1.0）
    private UnlockRuleSet unlockRules;        // 统一解锁规则集
    private List<String> unlockedFeatures;    // 完成后解锁的系统功能
    private Map<String, Double> modifiers;    // 系统修改器

    public ResearchNodeData(int researchTime, float complexity,
                            UnlockRuleSet unlockRules,
                            List<String> unlockedFeatures,
                            Map<String, Double> modifiers) {
        this.researchTime = researchTime;
        this.complexity = complexity;
        this.unlockRules = unlockRules;
        this.unlockedFeatures = unlockedFeatures;
        this.modifiers = modifiers != null ? modifiers : new HashMap<>();
    }

    public int getResearchTime() { return researchTime; }
    public float getComplexity() { return complexity; }
    public UnlockRuleSet getUnlockRules() { return unlockRules; }
    public List<String> getUnlockedFeatures() { return unlockedFeatures; }
    public Map<String, Double> getModifiers() { return modifiers; }
}
