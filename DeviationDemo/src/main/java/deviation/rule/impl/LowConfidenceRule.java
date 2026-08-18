package deviation.rule.impl;

import deviation.core.GameContext;
import deviation.model.UnifiedNode;
import deviation.rule.Rule;
import deviation.rule.RuleContext;
import deviation.rule.RuleInfluence;

public class LowConfidenceRule implements Rule {

    public String getName() {
        return "LowConfidenceRule";
    }

    public String getScope() {
        return "global";
    }

    public String getPhase() {
        return "complete";
    }

    public int getPriority() {
        return 10;
    }

    public boolean condition(UnifiedNode node, GameContext context) {
        return context.getPlayer() != null && context.getPlayer().getConfidence() < 30;
    }

    public RuleInfluence evaluate(UnifiedNode node, GameContext gameContext, RuleContext ruleContext) {
        gameContext.addLog("[Rule] 低信心补偿 +2");
        
        RuleInfluence influence = new RuleInfluence();
        influence.setConfidenceDelta(2.0);
        
        return influence;
    }
}
