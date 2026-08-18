package deviation.model;

import deviation.core.GameContext;
import deviation.core.ActionTrace;
import deviation.engine.NodeRuntimePipeline;
import deviation.engine.RuntimeUpdateRequest;
import deviation.engine.RuleEngine;

public class DefaultNodeAction implements NodeAction {

    @Override
    public void onEnter(UnifiedNode node, GameContext context) {
        context.addLog("[NodeAction] 进入节点: " + node.getDisplayName());
        ActionTrace.log("ENTER", node.getId(), "success");

        // 通过统一管道传播状态（禁止直接调用 Registry）
        NodeRuntimePipeline pipeline = context.getRuntimePipeline();
        if (pipeline != null) {
            pipeline.execute(RuntimeUpdateRequest.builder(RuntimeUpdateRequest.RequestType.NODE_UNLOCKED)
                    .nodeId(node.getId())
                    .source("DefaultNodeAction")
                    .build());
        }
    }

    @Override
    public void onComplete(UnifiedNode node, GameContext context) {
        context.addLog("[NodeAction] 完成节点: " + node.getDisplayName());

        RuleEngine engine = context.getGameEngine().getRuleEngine();

        engine.execute("complete", node, context);

        ActionTrace.log(
            "COMPLETE",
            node.getId(),
            "rule-v3-runtime"
        );
    }

    @Override
    public void onUnlock(UnifiedNode node, GameContext context) {
        context.addLog("[NodeAction] 解锁节点: " + node.getDisplayName());

        // 解锁节点不能推进高考回合：只记录 unlock + trace，不 setCurrentWeek(+1)
        ActionTrace.log(
            "UNLOCK",
            node.getId(),
            "week " + context.getCurrentWeek() + " (no advance)"
        );
    }
}
