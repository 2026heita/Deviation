package deviation.ui;

import deviation.config.ObservationNodeConfig;
import deviation.config.ObservationNodeDatabase;
import deviation.core.GameContext;
import deviation.engine.CognitiveFocusManager;
import deviation.engine.CognitivePipeline;
import deviation.engine.GameEngine;
import deviation.model.UnifiedNode;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * 交互路由器（InteractionRouter）
 * 
 * 职责：
 * - 所有节点点击统一入口
 * - 交互流程编排中心
 * - 不直接处理业务逻辑，仅调度 Pipeline
 * 
 * 架构：
 *   UI Click → InteractionRouter → Pipeline → 业务系统
 */
public class InteractionRouter {

    private static InteractionRouter instance;

    private GameEngine gameEngine;
    private Map<String, UnifiedNode> nodeRegistry = new HashMap<>();
    private Function<String, UnifiedNode> nodeLookupFn;

    private InteractionRouter() {}

    public static InteractionRouter getInstance() {
        if (instance == null) {
            instance = new InteractionRouter();
        }
        return instance;
    }

    /**
     * 重置所有配置
     */
    public void resetCallbacks() {
        UIEffectDispatcher.getInstance().resetCallbacks();
        System.out.println("[Router] callbacks reset");
    }

    public void setGameEngine(GameEngine engine) {
        this.gameEngine = engine;
    }

    public void setNodeLookup(Function<String, UnifiedNode> lookupFn) {
        this.nodeLookupFn = lookupFn;
    }

    // ==================== 左键管线 ====================

    /**
     * 左键点击：查看/详情
     * 
     * 流程：
     *   NodeAction → UIEffectDispatcher.openDetailPanel → UIEffectDispatcher.refreshTree
     */
    public void onLeftClick(String nodeId) {
        System.out.println("[CLICK_NODE] " + nodeId);

        // Step 1: 查找节点
        UnifiedNode node = lookupNode(nodeId);
        if (node == null) {
            System.out.println("[TRACE] FAIL: node not found: " + nodeId);
            System.out.println("========== [Router] leftClick END (node not found) ==========\n");
            return;
        }
        System.out.println("[TRACE] Step1 PASS: node found = " + node.getDisplayName());

        // Step 2: 执行 NodeAction（通过 GameEngine 的完整链路）
        if (node.getAction() != null && gameEngine != null) {
            System.out.println("[TRACE] Step2: executing NodeAction.onEnter...");
            GameContext context = gameEngine.getGameContext();
            context.addLog(context.snapshot());
            node.getAction().onEnter(node, context);
            context.addLog(context.snapshot());
            System.out.println("[TRACE] Step2 PASS: NodeAction completed");
        } else {
            System.out.println("[TRACE] Step2 SKIP: action=" + node.getAction() + ", gameEngine=" + gameEngine);
        }

        // Step 3: 打印配置信息
        if (ObservationNodeDatabase.hasConfig(nodeId)) {
            ObservationNodeConfig config = ObservationNodeDatabase.getConfig(nodeId);
            System.out.println("[TRACE] Step3: title=" + config.getTitle());
        }

        // Step 4: 强制打开详情面板（通过 UIEffectDispatcher）
        System.out.println("[TRACE] Step4: calling UIEffectDispatcher.openDetailPanel...");
        UIEffectDispatcher.getInstance().openDetailPanel(node);
        System.out.println("[TRACE] Step4 PASS");

        // Step 5: 强制刷新树 UI（通过 UIEffectDispatcher）
        System.out.println("[TRACE] Step5: calling UIEffectDispatcher.refreshTree...");
        UIEffectDispatcher.getInstance().refreshTree();
        System.out.println("[TRACE] Step5 PASS");

        System.out.println("========== [Router] leftClick processed ==========\n");
    }

    // ==================== 右键管线 ====================

    /**
     * 右键点击：认知焦点
     * 
     * 流程：
     *   SetFocus → CognitivePipeline.execute()
     */
    public void onRightClick(String nodeId) {
        System.out.println("\n========== [Router] rightClick received ==========");
        System.out.println("[TRACE] rightClick nodeId=" + nodeId);

        // Step 1: 设置认知焦点
        System.out.println("[TRACE] Step1: setting cognitive focus...");
        CognitiveFocusManager.setFocus(nodeId);

        UnifiedNode node = lookupNode(nodeId);
        if (node != null) {
            System.out.println("[TRACE] Step1 PASS: focus node = " + node.getDisplayName());
        } else {
            System.out.println("[TRACE] Step1 WARN: node not found for lookup");
        }

        // Step 2: 执行认知管线（Focus → EventMatch → Record → Rule → Trace）
        System.out.println("[TRACE] Step2: calling CognitivePipeline.execute...");
        CognitivePipeline.getInstance().execute(nodeId);
        System.out.println("[TRACE] Step2 PASS");

        // Step 3: 显示焦点视觉反馈（右侧提示区）
        System.out.println("[TRACE] Step3: calling UIEffectDispatcher.showFocusFeedback...");
        // 统一使用 UnifiedNode.getDisplayName()，禁止 config.title 参与渲染
        String nodeTitle = nodeId;
        if (node != null) {
            nodeTitle = node.getDisplayName();
        }
        UIEffectDispatcher.getInstance().showFocusFeedback(nodeId, nodeTitle);
        System.out.println("[TRACE] Step3 PASS");

        // Step 4: 刷新树 UI（高亮焦点节点）
        System.out.println("[TRACE] Step4: calling UIEffectDispatcher.refreshTree...");
        UIEffectDispatcher.getInstance().refreshTree();
        System.out.println("[TRACE] Step4 PASS");

        System.out.println("========== [Router] rightClick processed ==========\n");
    }

    // ==================== 节点注册 ====================

    public void registerNode(UnifiedNode node) {
        if (node != null) {
            nodeRegistry.put(node.getId(), node);
        }
    }

    public void clearNodeRegistry() {
        nodeRegistry.clear();
    }

    private UnifiedNode lookupNode(String nodeId) {
        if (nodeRegistry.containsKey(nodeId)) {
            return nodeRegistry.get(nodeId);
        }
        if (nodeLookupFn != null) {
            return nodeLookupFn.apply(nodeId);
        }
        return null;
    }

    /**
     * 打印当前状态
     */
    public void logStatus() {
        System.out.println("[Router] status: nodeRegistry.size=" + nodeRegistry.size() 
            + ", nodeLookupFn=" + (nodeLookupFn != null ? "SET" : "NULL")
            + ", gameEngine=" + (gameEngine != null ? "SET" : "NULL"));
        UIEffectDispatcher.getInstance().logCallbackStatus();
    }
}
