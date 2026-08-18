package deviation.rule.impl;

import deviation.core.GameContext;
import deviation.model.UnifiedNode;
import deviation.rule.Rule;
import deviation.rule.RuleContext;
import deviation.rule.RuleInfluence;

public class RepeatClickRule implements Rule {

    public String getName() {
        return "RepeatClickRule";
    }

    public String getScope() {
        return "global";
    }

    public String getPhase() {
        // 只在"再次点击已完成节点"（right_click）阶段触发，避免首次 complete 误触发
        return "right_click";
    }

    public int getPriority() {
        return 100;
    }

    public boolean condition(UnifiedNode node, GameContext context) {
        return node.isCompleted();
    }

    public RuleInfluence evaluate(UnifiedNode node, GameContext gameContext, RuleContext ruleContext) {
        gameContext.addLog("[Rule] 节点已完成，跳过奖励");

        RuleInfluence influence = new RuleInfluence();
        // 不把 priority 当作数值倍率：priorityWeight 保持默认 1.0（概念分离）
        influence.setBlockAction(true);

        return influence;
    }
}
