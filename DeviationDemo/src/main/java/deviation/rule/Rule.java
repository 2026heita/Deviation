package deviation.rule;

import deviation.core.GameContext;
import deviation.model.UnifiedNode;

public interface Rule {

    String getName();

    String getScope();

    String getPhase();

    int getPriority();

    // 允许的来源系统
    default String getAllowedSource() {
        return "rule"; // 默认是规则系统
    }

    // 允许的目标系统
    default String getAllowedTarget() {
        return "state"; // 默认只允许修改状态
    }

    boolean condition(UnifiedNode node, GameContext context);

    // 影响力模型：规则只提供影响倾向，不直接决定结果
    RuleInfluence evaluate(UnifiedNode node, GameContext gameContext, RuleContext ruleContext);
}
