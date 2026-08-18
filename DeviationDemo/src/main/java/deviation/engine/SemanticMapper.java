package deviation.engine;

import deviation.rule.RuleDecisionResult;
import deviation.state.BaseState;
import deviation.state.SystemSemanticContext;
import deviation.state.SystemState;

public class SemanticMapper {

    /**
     * 纯解释层：只读取 BaseState，不修改任何状态
     * 将数值状态翻译为语义状态
     */
    public SystemSemanticContext map(RuleDecisionResult decisionResult, BaseState state) {

        // ===== 语义隔离原则：只读取，不修改 =====
        SystemSemanticContext ctx = new SystemSemanticContext();

        // 仅从 BaseState 读取（唯一事实源）
        double confidence = state.getConfidence();
        double risk = state.getRisk();
        boolean blocked = decisionResult.isFinalBlock();
        double fatigue = state.getFatigue();
        double emotion = state.getEmotion();

        // 设置语义上下文的数值
        ctx.setConfidenceLevel(confidence);
        ctx.setRiskLevel(risk);
        ctx.setBlocked(blocked);

        // ===== 状态映射规则（纯解释逻辑） =====
        if (blocked) {
            ctx.setCurrentState(SystemState.BLOCKED);
        }
        else if (fatigue > 5.0) {
            ctx.setCurrentState(SystemState.RECOVERY);
        }
        else if (confidence >= 70.0) {
            ctx.setCurrentState(SystemState.HIGH_CONFIDENCE);
        }
        else if (confidence <= 30.0) {
            ctx.setCurrentState(SystemState.LOW_CONFIDENCE);
        }
        else if (risk >= 3.0) {
            ctx.setCurrentState(SystemState.HIGH_RISK);
        }
        else if (fatigue > 3.0) {
            ctx.setCurrentState(SystemState.WARNING);
        }
        else {
            ctx.setCurrentState(SystemState.STABLE);
        }

        // ===== 补充语义标签（纯翻译） =====
        if (decisionResult.getFinalConfidence() > 0) {
            ctx.addTag("trend", "positive");
        } else if (decisionResult.getFinalConfidence() < 0) {
            ctx.addTag("trend", "negative");
        } else {
            ctx.addTag("trend", "neutral");
        }

        if (risk > 0) {
            ctx.addTag("risk_level", "elevated");
        } else {
            ctx.addTag("risk_level", "normal");
        }

        if (fatigue > 3.0) {
            ctx.addTag("fatigue_level", "tired");
        } else if (fatigue > 1.0) {
            ctx.addTag("fatigue_level", "moderate");
        } else {
            ctx.addTag("fatigue_level", "fresh");
        }

        if (emotion > 0.3) {
            ctx.addTag("mood", "positive");
        } else if (emotion < -0.3) {
            ctx.addTag("mood", "negative");
        } else {
            ctx.addTag("mood", "neutral");
        }

        return ctx;
    }
}
