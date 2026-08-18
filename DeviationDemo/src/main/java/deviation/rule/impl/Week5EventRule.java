package deviation.rule.impl;

import deviation.core.GameContext;
import deviation.model.UnifiedNode;
import deviation.rule.Rule;
import deviation.rule.RuleContext;
import deviation.rule.RuleInfluence;

public class Week5EventRule implements Rule {

    public String getName() {
        return "Week5EventRule";
    }

    public String getScope() {
        return "global";
    }

    public String getPhase() {
        return "complete";
    }

    public int getPriority() {
        return 50;
    }

    public boolean condition(UnifiedNode node, GameContext context) {
        return context.getCurrentWeek() == 5;
    }

    public RuleInfluence evaluate(UnifiedNode node, GameContext gameContext, RuleContext ruleContext) {
        gameContext.addLog("[Rule] 周5触发隐藏事件");
        
        RuleInfluence influence = new RuleInfluence();
        influence.setConfidenceDelta(5.0);
        influence.addMeta("event_type", "week_5_bonus");
        
        return influence;
    }
}
