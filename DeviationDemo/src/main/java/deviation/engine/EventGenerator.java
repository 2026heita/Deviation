package deviation.engine;

import deviation.action.ActionEvent;
import deviation.action.ActionEventTypes;
import deviation.action.SimpleActionEvent;
import deviation.rule.RuleDecisionResult;
import deviation.state.SystemSemanticContext;
import deviation.state.SystemState;

import java.util.ArrayList;
import java.util.List;

public class EventGenerator {

    /**
     * 表达隔离原则：仅负责生成 UI 表达事件，不参与系统判断
     * 只从 SystemSemanticContext 读取，不进行任何决策
     */
    public List<ActionEvent> generate(RuleDecisionResult decisionResult, SystemSemanticContext semantic) {

        List<ActionEvent> events = new ArrayList<>();

        // ===== 表达隔离：只根据语义状态生成 UI 事件 =====
        switch (semantic.getCurrentState()) {

            case BLOCKED:
                events.add(new SimpleActionEvent(
                    ActionEventTypes.UI_TOAST,
                    "该节点已完成，无法获得更多奖励"
                ));
                break;

            case HIGH_CONFIDENCE:
                events.add(new SimpleActionEvent(
                    ActionEventTypes.UI_TOAST,
                    "🎉 获得高额奖励！信心值 +" + decisionResult.getFinalConfidence()
                ));
                break;

            case LOW_CONFIDENCE:
                events.add(new SimpleActionEvent(
                    ActionEventTypes.UI_TOAST,
                    "系统信心偏低，需要更多行动"
                ));
                break;

            case HIGH_RISK:
                events.add(new SimpleActionEvent(
                    ActionEventTypes.UI_TOAST,
                    "⚠️ 系统风险较高，请谨慎行事"
                ));
                break;

            case STABLE:
                if (decisionResult.getFinalConfidence() > 0) {
                    events.add(new SimpleActionEvent(
                        ActionEventTypes.UI_TOAST,
                        "获得奖励！信心值 +" + decisionResult.getFinalConfidence()
                    ));
                }
                break;

            case WARNING:
                events.add(new SimpleActionEvent(
                    ActionEventTypes.UI_TOAST,
                    "⚠️ 系统进入警告状态"
                ));
                break;

            case RECOVERY:
                events.add(new SimpleActionEvent(
                    ActionEventTypes.UI_TOAST,
                    "系统正在恢复中"
                ));
                break;
        }

        // ===== 添加状态变化事件（纯表达） =====
        ActionEvent stateEvent = new SimpleActionEvent(ActionEventTypes.STATE_CHANGE);
        stateEvent.put("new_state", semantic.getCurrentState().name());
        stateEvent.put("confidence", semantic.getConfidenceLevel());
        stateEvent.put("risk", semantic.getRiskLevel());
        events.add(stateEvent);

        // ===== 添加信心变化事件（纯表达） =====
        if (decisionResult.getFinalConfidence() != 0 && !semantic.isBlocked()) {
            ActionEvent confidenceEvent = new SimpleActionEvent(ActionEventTypes.CONFIDENCE_CHANGE);
            confidenceEvent.put("delta", decisionResult.getFinalConfidence());
            confidenceEvent.put("reason", "多规则聚合");
            confidenceEvent.put("trend", semantic.getTag("trend"));
            events.add(confidenceEvent);
        }

        return events;
    }
}
