package deviation.engine;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 解锁规则集（Gameplay Schema v1.0 — Unified Unlock Rule System）
 * 封装一组 UnlockCondition，支持 AND/OR 逻辑。
 */
public class UnlockRuleSet {

    public enum Logic { AND, OR }

    private final Logic logic;
    private final List<UnlockCondition> conditions;

    private UnlockRuleSet(Logic logic, List<UnlockCondition> conditions) {
        this.logic = logic;
        this.conditions = conditions;
    }

    /** 创建单一条件规则集 */
    public static UnlockRuleSet single(UnlockCondition condition) {
        return new UnlockRuleSet(Logic.AND, Collections.singletonList(condition));
    }

    /** 创建 AND 规则集 */
    public static UnlockRuleSet and(UnlockCondition... conditions) {
        return new UnlockRuleSet(Logic.AND, Arrays.asList(conditions));
    }

    /** 创建 OR 规则集 */
    public static UnlockRuleSet or(UnlockCondition... conditions) {
        return new UnlockRuleSet(Logic.OR, Arrays.asList(conditions));
    }

    /** 检查规则集是否满足 */
    public boolean isMet(RuntimeStateProvider state) {
        if (conditions.isEmpty()) return true;

        boolean result = conditions.get(0).isMet(state);

        switch (logic) {
            case AND:
                for (int i = 1; i < conditions.size(); i++) {
                    result = result && conditions.get(i).isMet(state);
                    if (!result) return false; // 短路
                }
                return result;
            case OR:
                for (int i = 1; i < conditions.size(); i++) {
                    result = result || conditions.get(i).isMet(state);
                    if (result) return true; // 短路
                }
                return result;
            default:
                return false;
        }
    }

    public Logic getLogic() { return logic; }
    public List<UnlockCondition> getConditions() { return conditions; }
    public int getConditionCount() { return conditions.size(); }
}
