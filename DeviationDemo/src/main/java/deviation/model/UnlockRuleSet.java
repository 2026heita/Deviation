package deviation.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 规则集合（Gameplay Schema v1.0 — Unified Unlock Rule System）
 *
 * 一组解锁条件 + 逻辑运算符（AND/OR）。
 */
public class UnlockRuleSet {

    private final List<UnlockCondition> conditions;
    private final boolean requireAll;  // true=AND, false=OR

    public UnlockRuleSet(List<UnlockCondition> conditions, boolean requireAll) {
        this.conditions = new ArrayList<>(conditions);
        this.requireAll = requireAll;
    }

    /** 快速创建 AND 规则集 */
    public static UnlockRuleSet and(UnlockCondition... conditions) {
        return new UnlockRuleSet(List.of(conditions), true);
    }

    /** 快速创建 OR 规则集 */
    public static UnlockRuleSet or(UnlockCondition... conditions) {
        return new UnlockRuleSet(List.of(conditions), false);
    }

    /** 快速创建单条件规则集（Phase1 默认开放） */
    public static UnlockRuleSet single(UnlockCondition condition) {
        return new UnlockRuleSet(List.of(condition), true);
    }

    public List<UnlockCondition> getConditions() {
        return Collections.unmodifiableList(conditions);
    }

    public boolean isRequireAll() { return requireAll; }
    public boolean isEmpty() { return conditions.isEmpty(); }
}
