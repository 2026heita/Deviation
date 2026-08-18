package deviation.rule;

import java.util.*;

public class RuleContext {

    // 临时数据（规则之间共享）
    private final Map<String, Object> tempData = new HashMap<>();

    // 状态标记
    private final Set<String> flags = new HashSet<>();

    // 执行记录
    private final List<String> executionHistory = new ArrayList<>();

    // 被阻断规则
    private final Set<String> blockedRules = new HashSet<>();

    // 语义冲突允许标志（由 ObservationBonusRegistry 驱动）
    private boolean semanticConflictAllowed = false;

    // 叙事对语义冲突的偏移值（由 NarrativeState 驱动）
    private double semanticConflictModifier = 0.0;

    public RuleContext() {
    }

    // 深拷贝构造函数
    public RuleContext(RuleContext other) {
        this.tempData.putAll(other.tempData);
        this.flags.addAll(other.flags);
        this.executionHistory.addAll(other.executionHistory);
        this.blockedRules.addAll(other.blockedRules);
        this.semanticConflictAllowed = other.semanticConflictAllowed;
        this.semanticConflictModifier = other.semanticConflictModifier;
    }

    public void put(String key, Object value) {
        tempData.put(key, value);
    }

    public Object get(String key) {
        return tempData.get(key);
    }

    public Map<String, Object> getTempData() {
        return new HashMap<>(tempData);
    }

    public void addFlag(String flag) {
        flags.add(flag);
    }

    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    public Set<String> getFlags() {
        return new HashSet<>(flags);
    }

    public void log(String msg) {
        executionHistory.add(msg);
    }

    public List<String> getHistory() {
        return executionHistory;
    }

    public void blockRule(String ruleName) {
        blockedRules.add(ruleName);
    }

    public boolean isBlocked(String ruleName) {
        return blockedRules.contains(ruleName);
    }

    public Set<String> getBlockedRules() {
        return new HashSet<>(blockedRules);
    }

    // ==================== 语义冲突 ====================

    public boolean isSemanticConflictAllowed() {
        return semanticConflictAllowed;
    }

    public void setSemanticConflictAllowed(boolean allowed) {
        this.semanticConflictAllowed = allowed;
    }

    public double getSemanticConflictModifier() {
        return semanticConflictModifier;
    }

    public void setSemanticConflictModifier(double modifier) {
        this.semanticConflictModifier = modifier;
    }
}
