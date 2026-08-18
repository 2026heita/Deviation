package deviation.rule.impl;

import deviation.core.GameContext;
import deviation.model.UnifiedNode;
import deviation.rule.Rule;
import deviation.rule.RuleContext;
import deviation.rule.RuleInfluence;

public class DefaultBonusRule implements Rule {

    public String getName() {
        return "DefaultBonusRule";
    }

    public String getScope() {
        return "global";
    }

    public String getPhase() {
        return "complete";
    }

    public int getPriority() {
        return 1;
    }

    public boolean condition(UnifiedNode node, GameContext context) {
        // 注意：这个规则现在总是执行，但是影响力会被正确聚合
        return !node.isCompleted();
    }

    public RuleInfluence evaluate(UnifiedNode node, GameContext gameContext, RuleContext ruleContext) {
        gameContext.addLog("[Rule] 默认奖励 +1信心");
        
        RuleInfluence influence = new RuleInfluence();
        influence.setConfidenceDelta(1.0);
        
        return influence;
    }
}
