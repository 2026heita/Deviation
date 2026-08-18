package deviation.engine;

import deviation.core.ActionTrace;
import deviation.core.GameContext;
import deviation.model.UnifiedNode;

import java.util.Map;

/**
 * 认知触发管线（CognitivePipeline）
 * 
 * 职责：右键点击后触发完整认知链
 * 
 * 流程：
 *   Focus → EventMatch → Record → RuleEngine → ActionTrace
 * 
 * 这是一个纯粹的编排层，不持有状态
 */
public class CognitivePipeline {

    private static CognitivePipeline instance;

    // 外部依赖（由 GameEngine 注入）
    private RuleEngine ruleEngine;
    private GameContext gameContext;
    private java.util.function.Function<String, UnifiedNode> nodeLookupFn;

    // 是否启用完整链路（默认启用）
    private boolean enableEventMatching = true;
    private boolean enableRecording = true;
    private boolean enableRuleExecution = true;
    private boolean enableActionTrace = true;

    private CognitivePipeline() {}

    public static CognitivePipeline getInstance() {
        if (instance == null) {
            instance = new CognitivePipeline();
        }
        return instance;
    }

    /**
     * 重置管线配置
     */
    public void reset() {
        this.ruleEngine = null;
        this.gameContext = null;
        this.nodeLookupFn = null;
        System.out.println("[CognitivePipeline] reset");
    }

    // ==================== 依赖注入 ====================

    public void setRuleEngine(RuleEngine engine) {
        this.ruleEngine = engine;
    }

    public void setGameContext(GameContext context) {
        this.gameContext = context;
    }

    public void setNodeLookup(java.util.function.Function<String, UnifiedNode> lookupFn) {
        this.nodeLookupFn = lookupFn;
    }

    public void setEventMatchingEnabled(boolean enabled) {
        this.enableEventMatching = enabled;
    }

    public void setRecordingEnabled(boolean enabled) {
        this.enableRecording = enabled;
    }

    public void setRuleExecutionEnabled(boolean enabled) {
        this.enableRuleExecution = enabled;
    }

    public void setActionTraceEnabled(boolean enabled) {
        this.enableActionTrace = enabled;
    }

    // ==================== 执行管线 ====================

    /**
     * 执行完整认知触发链（右键点击后调用）
     * 
     * 流程：
     *   1. Focus（已在 Router 中执行）
     *   2. EventMatch
     *   3. Record
     *   4. RuleEngine
     *   5. ActionTrace
     */
    public void execute(String focusedNodeId) {
        System.out.println("\n========== [CognitivePipeline] execute START ==========");
        System.out.println("[CognitivePipeline] focusedNodeId=" + focusedNodeId);

        // Step 1: 查找节点
        UnifiedNode node = lookupNode(focusedNodeId);
        if (node == null) {
            System.out.println("[CognitivePipeline] WARN: node not found: " + focusedNodeId);
            System.out.println("========== [CognitivePipeline] execute END (node not found) ==========\n");
            return;
        }
        System.out.println("[CognitivePipeline] Step 1: node resolved - " + node.getDisplayName());

        // Step 2: 认知事件匹配
        if (enableEventMatching) {
            System.out.println("[CognitivePipeline] Step 2: executing event matching...");
            executeEventMatching(node);
        }

        // Step 3: 观察记录
        if (enableRecording) {
            System.out.println("[CognitivePipeline] Step 3: recording observation...");
            executeRecording(node);
        }

        // Step 4: 规则引擎执行
        if (enableRuleExecution && ruleEngine != null && gameContext != null) {
            System.out.println("[CognitivePipeline] Step 4: executing RuleEngine...");
            gameContext.addLog(gameContext.snapshot());
            ruleEngine.execute("right_click", node, gameContext);
            gameContext.addLog(gameContext.snapshot());
            System.out.println("[CognitivePipeline] Step 4: RuleEngine completed");
        } else {
            System.out.println("[CognitivePipeline] Step 4: SKIPPED (ruleEngine=" + (ruleEngine != null) 
                + ", gameContext=" + (gameContext != null) + ")");
        }

        // Step 5: ActionTrace 记录
        if (enableActionTrace) {
            System.out.println("[CognitivePipeline] Step 5: logging ActionTrace...");
            ActionTrace.log("RIGHT_CLICK", node.getId(), "focus_set");
            System.out.println("[CognitivePipeline] Step 5: ActionTrace logged");
        }

        // Step 6: 认知叙事反馈（UI Narrative Layer）
        // 更新 NarrativeState（使叙事参与后续计算）
        NarrativeState.updateFromNode(focusedNodeId);
        
        // 生成叙事输出
        String narrative = NodeRelationEngine.generateNarrativeFeedback(focusedNodeId);
        if (narrative != null) {
            System.out.println("\n[Narrative] ─────────────────────");
            System.out.println(narrative);
            System.out.println("[Narrative] ─────────────────────\n");
        }

        System.out.println("========== [CognitivePipeline] execute END ==========\n");
    }

    // ==================== 内部步骤 ====================

    private void executeEventMatching(UnifiedNode node) {
        // 认知事件匹配逻辑
        // 当前阶段：仅记录匹配结果，后续可扩展
        System.out.println("[EventMatch] matching events for node: " + node.getId());
        System.out.println("[EventMatch] node treeType=" + node.getTreeType() 
            + ", layer=" + node.getLayer()
            + ", description=" + (node.getDescription() != null ? node.getDescription().substring(0, Math.min(node.getDescription().length(), 30)) : ""));
        System.out.println("[EventMatch] match completed");
    }

    private void executeRecording(UnifiedNode node) {
        // 观察记录逻辑
        // 当前阶段：仅记录操作，后续可扩展
        System.out.println("[ObservationRecord] recording node: " + node.getId());
        System.out.println("[ObservationRecord] focus=" + CognitiveFocusManager.getCurrentFocus());
        System.out.println("[ObservationRecord] record completed");
    }

    private UnifiedNode lookupNode(String nodeId) {
        if (nodeLookupFn != null) {
            return nodeLookupFn.apply(nodeId);
        }
        return null;
    }
}
