package deviation.ui;

import deviation.config.ObservationNodeConfig;
import deviation.config.ObservationNodeDatabase;
import deviation.model.UnifiedNode;

/**
 * UI 效果分发器（UIEffectDispatcher）
 * 
 * 职责：
 * - 强制打开详情面板
 * - 强制刷新树 UI
 * - 不依赖 callback 是否成功
 * 
 * 这是 InteractionRouter 与 ViewFactory 之间的桥接层
 */
public class UIEffectDispatcher {

    private static UIEffectDispatcher instance;

    // UI 操作回调（由 ViewFactory 注册）
    private Runnable forceRefreshTreeCallback;
    private java.util.function.Consumer<String> forceOpenDetailPanelCallback;
    private java.util.function.Consumer<String> forceCloseDetailPanelCallback;
    private java.util.function.Consumer<String> forceSetDetailContentCallback;
    private java.util.function.BiConsumer<String, String> showFocusFeedbackCallback;

    private UIEffectDispatcher() {}

    public static UIEffectDispatcher getInstance() {
        if (instance == null) {
            instance = new UIEffectDispatcher();
        }
        return instance;
    }

    /**
     * 重置所有回调
     */
    public void resetCallbacks() {
        this.forceRefreshTreeCallback = null;
        this.forceOpenDetailPanelCallback = null;
        this.forceCloseDetailPanelCallback = null;
        this.forceSetDetailContentCallback = null;
        this.showFocusFeedbackCallback = null;
        System.out.println("[UIEffectDispatcher] callbacks reset");
    }

    // ==================== 注册接口 ====================

    public void setForceRefreshTreeCallback(Runnable callback) {
        this.forceRefreshTreeCallback = callback;
    }

    public void setForceOpenDetailPanelCallback(java.util.function.Consumer<String> callback) {
        this.forceOpenDetailPanelCallback = callback;
    }

    public void setForceCloseDetailPanelCallback(java.util.function.Consumer<String> callback) {
        this.forceCloseDetailPanelCallback = callback;
    }

    public void setForceSetDetailContentCallback(java.util.function.Consumer<String> callback) {
        this.forceSetDetailContentCallback = callback;
    }

    public void setShowFocusFeedbackCallback(java.util.function.BiConsumer<String, String> callback) {
        this.showFocusFeedbackCallback = callback;
    }

    // ==================== UI 效果分发 ====================

    /**
     * 强制打开详情面板（左键点击后调用）
     */
    public void openDetailPanel(UnifiedNode node) {
        String nodeId = node.getId();
        System.out.println("[DISPATCH_NODE] " + nodeId);

        // 校验链路完整性
        if (forceSetDetailContentCallback == null) {
            System.out.println("[DISPATCH_ERROR] forceSetDetailContentCallback 为 NULL，事件链断裂！");
            return;
        }
        System.out.println("[DISPATCH_VALIDATE] forceSetDetailContentCallback=" + forceSetDetailContentCallback.getClass().getSimpleName() + " (OK)");

        System.out.println("[TRACE] → forceSetDetailContentCallback executing (nodeId: " + nodeId + ")");
        forceSetDetailContentCallback.accept(nodeId);
        System.out.println("[TRACE] → forceSetDetailContentCallback DONE");

        if (forceOpenDetailPanelCallback != null) {
            System.out.println("[TRACE] → forceOpenDetailPanelCallback executing...");
            forceOpenDetailPanelCallback.accept(nodeId);
            System.out.println("[TRACE] → forceOpenDetailPanelCallback DONE");
        } else {
            System.out.println("[TRACE] FAIL: forceOpenDetailPanelCallback is NULL");
        }
    }

    /**
     * 强制刷新树 UI（状态变化后调用）
     */
    public void refreshTree() {
        System.out.println("[TRACE] UIEffect.refreshTree triggered");

        if (forceRefreshTreeCallback != null) {
            System.out.println("[TRACE] → forceRefreshTreeCallback executing...");
            forceRefreshTreeCallback.run();
            System.out.println("[TRACE] → forceRefreshTreeCallback DONE");
        } else {
            System.out.println("[TRACE] FAIL: forceRefreshTreeCallback is NULL - tree NOT refreshed!");
        }
    }

    /**
     * 强制关闭详情面板
     */
    public void closeDetailPanel(String nodeId) {
        System.out.println("[TRACE] UIEffect.closeDetailPanel for: " + nodeId);

        if (forceCloseDetailPanelCallback != null) {
            forceCloseDetailPanelCallback.accept(nodeId);
        }
    }

    /**
     * 显示右键焦点反馈（认知焦点视觉提示）
     */
    public void showFocusFeedback(String nodeId, String title) {
        System.out.println("[TRACE] UIEffect.showFocusFeedback for: " + title + " (" + nodeId + ")");

        if (showFocusFeedbackCallback != null) {
            System.out.println("[TRACE] → showFocusFeedbackCallback executing...");
            showFocusFeedbackCallback.accept(nodeId, title);
            System.out.println("[TRACE] → showFocusFeedbackCallback DONE");
        } else {
            System.out.println("[TRACE] FAIL: showFocusFeedbackCallback is NULL");
        }
    }

    /**
     * 打印当前回调状态
     */
    public void logCallbackStatus() {
        System.out.println("[UIEffectDispatcher] status: "
            + "forceRefreshTreeCallback=" + (forceRefreshTreeCallback != null ? "SET" : "NULL")
            + ", forceOpenDetailPanel=" + (forceOpenDetailPanelCallback != null ? "SET" : "NULL")
            + ", forceCloseDetailPanel=" + (forceCloseDetailPanelCallback != null ? "SET" : "NULL")
            + ", forceSetDetailContent=" + (forceSetDetailContentCallback != null ? "SET" : "NULL")
            + ", showFocusFeedback=" + (showFocusFeedbackCallback != null ? "SET" : "NULL"));
    }
}
