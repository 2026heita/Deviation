package deviation.engine;

import deviation.rule.RuleDecisionResult;
import deviation.rule.RuleInfluence;

import java.util.List;

public class InfluenceAggregator {

    /**
     * 仅聚合 Influence，不修改任何状态
     * 纯粹的计算层
     */
    public RuleDecisionResult aggregate(List<RuleInfluence> influences) {

        double totalConfidence = 0.0;
        double totalRisk = 0.0;
        boolean finalBlock = false;

        for (RuleInfluence influence : influences) {
            // 应用加权计算（纯粹的数学计算）
            double weightedConfidence = influence.getConfidenceDelta() * influence.getPriorityWeight();
            double weightedRisk = influence.getRiskDelta() * influence.getPriorityWeight();
            
            totalConfidence += weightedConfidence;
            totalRisk += weightedRisk;

            // 如果任何规则要求阻断，则最终阻断
            if (influence.isBlockAction()) {
                finalBlock = true;
            }
        }

        // ===== 单事实原则：这里不修改任何状态 =====
        // 只是返回聚合结果，状态修改统一留给 StateEvolutionEngine

        // 构建决策结果
        RuleDecisionResult result = new RuleDecisionResult();
        result.setFinalBlock(finalBlock);
        result.setFinalConfidence(totalConfidence);
        result.setFinalRisk(totalRisk);
        result.setInfluences(influences);

        return result;
    }
}
