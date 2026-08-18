package deviation.engine;

/**
 * 解锁规则引擎（Gameplay Schema v1.0 — Unified Unlock Rule System）
 * 统一判断节点是否可以解锁（替代原有 canResearch 逻辑）。
 */
public class UnlockRuleEngine {

    private final RuntimeStateProvider state;

    public UnlockRuleEngine(RuntimeStateProvider state) {
        this.state = state;
    }

    /** 判断单个条件是否满足 */
    public boolean checkCondition(UnlockCondition condition) {
        return condition.isMet(state);
    }

    /** 判断规则集是否满足 */
    public boolean checkRuleSet(UnlockRuleSet ruleSet) {
        if (ruleSet == null) return true; // 无规则 = 无条件
        return ruleSet.isMet(state);
    }

    /** 判断节点是否可以开始研发（综合判断：规则 + 槽位 + 非已完成/进行中） */
    public boolean canResearch(String nodeId, UnlockRuleSet unlockRules) {
        // 已完成或进行中的节点不能再次开始
        if (state.isNodeCompleted(nodeId) || state.isNodeResearching(nodeId)) return false;

        // 槽位检查
        if (state.getActiveResearchSlots() >= state.getMaxResearchSlots()) return false;

        // 规则检查
        return checkRuleSet(unlockRules);
    }

    /** 别名方法：判断是否解锁 */
    public boolean isUnlocked(UnlockRuleSet rules) {
        return checkRuleSet(rules);
    }

    /** 标记节点已完成（用于内部状态同步，实际由 ResearchManager 管理） */
    public void markNodeCompleted(String nodeId) {
        // 此方法仅为兼容接口，实际状态由 ResearchState 管理
    }

    public RuntimeStateProvider getState() { return state; }
}
