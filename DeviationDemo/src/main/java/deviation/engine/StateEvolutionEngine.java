package deviation.engine;

import deviation.personality.SystemPersonality;
import deviation.rule.RuleInfluence;
import deviation.state.BaseState;

import java.util.List;

public class StateEvolutionEngine {

    private final BaseState baseState;
    private final SystemPersonality personality;

    public StateEvolutionEngine(BaseState baseState,
                                SystemPersonality personality) {
        this.baseState = baseState;
        this.personality = personality;
    }

    /**
     * @deprecated 兼容旧调用（tick = advanceTime + applyInfluences）。新流程请分开调用：
     *   时间衰减用 advanceTime()（每周一次），规则扰动用 applyInfluences()（每次交互）。
     */
    @Deprecated
    public void tick(List<RuleInfluence> influences) {
        advanceTime();
        applyInfluences(influences);
    }

    /** 推进一次时间（自然衰减）。应由周推进逻辑每周调用一次，交互不消耗时间。 */
    public void advanceTime() {
        baseState.decay();
    }

    /** 应用规则影响力（不含时间衰减）。每次交互调用。 */
    public void applyInfluences(List<RuleInfluence> influences) {
        // 应用人格偏置到影响（先偏置，再应用）
        for (RuleInfluence influence : influences) {
            // 人格偏置仅影响变化幅度，不直接改状态
            RuleInfluence biasedInfluence = applyPersonalityBiasToInfluence(influence);
            // 应用偏置后的影响到状态
            baseState.applyInfluence(biasedInfluence);
            // 更新人格（长期演化）
            personality.applyInfluence(
                influence.getConfidenceDelta(),
                influence.getRiskDelta()
            );
        }
    }

    /**
     * 应用人格偏置到影响（不直接修改状态，而是修改影响强度）
     */
    private RuleInfluence applyPersonalityBiasToInfluence(RuleInfluence influence) {
        RuleInfluence biasedInfluence = new RuleInfluence();
        
        // 应用稳定偏置到信心影响
        double confidenceBias = 1 + (personality.getStabilityBias() * 0.1);
        double finalConfidenceDelta = influence.getConfidenceDelta() * confidenceBias;
        biasedInfluence.setConfidenceDelta(finalConfidenceDelta);
        
        // 应用风险偏置到风险影响
        double riskBias = 1 + (personality.getRiskAversion() * 0.1);
        double finalRiskDelta = influence.getRiskDelta() * riskBias;
        biasedInfluence.setRiskDelta(finalRiskDelta);
        
        // 复制其他属性
        biasedInfluence.setPriorityWeight(influence.getPriorityWeight());
        biasedInfluence.setBlockAction(influence.isBlockAction());
        
        // 复制元数据
        for (String key : influence.getMetadata().keySet()) {
            biasedInfluence.addMeta(key, influence.getMeta(key));
        }
        
        return biasedInfluence;
    }

    // ===== 单写原则：只有这里可以访问 BaseState =====
    public BaseState getBaseState() {
        return baseState;
    }

    public SystemPersonality getPersonality() {
        return personality;
    }
}
