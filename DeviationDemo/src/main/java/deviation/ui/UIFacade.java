package deviation.ui;

import javafx.application.Platform;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import deviation.model.Student;

/**
 * UI 调用收敛层。
 * 
 * 所有 UI 更新请求必须经过此 facade，禁止直接调用 UIRefreshScheduler 或 UIStateStore。
 * 
 * 规则：
 * - 同一 source 在 1 个 JavaFX pulse 内只允许 1 次提交
 * - 写入 UIStateStore（merge 策略：last-write-wins）
 * - BOOTSTRAP 阶段：接收请求、保存最新数据、不渲染
 * - READY 阶段：自动补发一次刷新
 */
public class UIFacade {

    private static final UIFacade INSTANCE = new UIFacade();
    public static UIFacade getInstance() { return INSTANCE; }

    /** 当前 pulse 是否已调度 trigger */
    private final AtomicBoolean pulseTriggered = new AtomicBoolean(false);

    /** BOOTSTRAP 阶段是否有待补发的刷新请求 */
    private volatile boolean pendingRequest = false;

    /** BOOTSTRAP 阶段缓存的最新数据 */
    private volatile List<Student> bootstrapPendingData = null;

    /** 全局调用计数器（仅用于日志） */
    private int callCount = 0;

    /**
     * 更新 UI 状态并触发调度。
     * 
     * @param source 调用来源标识（如 "gameController", "eventBus", "interactionRouter"）
     * @param data   学生数据
     */
    public synchronized void requestRefresh(String source, List<Student> data) {
        callCount++;
        int callNum = callCount;

        System.out.println("[UI-FACADE] requestRefresh source=" + source + " #" + callNum
            + " | phase=" + UIContext.phase
            + " | pendingFlush=" + UIRefreshScheduler.getInstance().isPendingFlush()
            + " | pendingRequest=" + UIRefreshScheduler.getInstance().isPendingRequest());

        // 写入唯一状态源（last-write-wins）
        UIStateStore.getInstance().updateState(source, data);

        // BOOTSTRAP 门禁：缓存请求而不是丢弃
        if (UIContext.phase == UIPhase.BOOTSTRAP) {
            pendingRequest = true;
            bootstrapPendingData = data;
            System.out.println("[UI-FACADE] source=" + source + " #" + callNum + " BLOCKED (BOOTSTRAP) | cached pendingRequest=true | bootstrapPendingData=" + (data != null ? data.size() : "null"));
            return;
        }

        // 当前 pulse 内只触发一次 scheduler
        if (!pulseTriggered.compareAndSet(false, true)) {
            System.out.println("[UI-FACADE] source=" + source + " #" + callNum + " coalesced into current pulse");
            return;
        }

        System.out.println("[UI-FACADE] source=" + source + " #" + callNum + " triggered next pulse");

        // 统一调度到下一个 JavaFX pulse，scheduler 自行从 store 拉取状态
        Platform.runLater(() -> triggerFlush());
    }

    /**
     * 在下一个 JavaFX pulse 触发 scheduler 执行 flush。
     * scheduler 不接收 data，只从 UIStateStore 拉取最新状态。
     */
    private void triggerFlush() {
        System.out.println("[UI-FACADE] trigger flush");

        // 清空 trigger 标志，准备下一个 pulse
        pulseTriggered.set(false);

        // 通知 scheduler 执行渲染（scheduler 自行 pullLatest）
        UIRefreshScheduler.getInstance().triggerRender();
    }

    /**
     * 检查是否有 BOOTSTRAP 阶段缓存的待补发请求（供 layout ready 使用）。
     */
    public boolean hasPendingRequest() {
        return pendingRequest;
    }

    /**
     * 检查 BOOTSTRAP 阶段缓存的数据是否非空（供诊断使用）。
     */
    public boolean hasBootstrapData() {
        return bootstrapPendingData != null;
    }

    /**
     * 释放 BOOTSTRAP 阶段缓存的请求（由 layout ready 调用）。
     * 必须触发一次强制 render，确保 pipeline 有稳定 commit。
     */
    public synchronized void releaseBootstrapPending() {
        System.out.println("[EXEC-ORDER] RELEASE_BOOTSTRAP | pendingRequest=" + pendingRequest
            + " | bootstrapPendingData=" + (bootstrapPendingData != null ? bootstrapPendingData.size() : "null"));
        System.out.println("[UI-FACADE] releaseBootstrapPending (forced render) | pendingRequest=" + pendingRequest
            + " | bootstrapPendingData=" + (bootstrapPendingData != null ? bootstrapPendingData.size() : "null"));

        // 释放 pending 并触发一次强制 render
        if (pendingRequest) {
            pendingRequest = false;
            Platform.runLater(() -> UIRefreshScheduler.getInstance().triggerRender());
        }
    }
}
