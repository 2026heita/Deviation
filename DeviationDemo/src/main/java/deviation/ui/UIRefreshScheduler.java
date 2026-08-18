package deviation.ui;

import javafx.application.Platform;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import deviation.model.Student;

/**
 * 唯一 UI 刷新调度器。
 * 
 * 调度器不接收外部 data，只从 UIStateStore.pullLatest() 获取状态。
 * 在 JavaFX pulse 内最多执行 1 次 render(state)。
 * 
 * 执行模型：
 * - triggerRender() → 排队到下一个 JavaFX pulse 执行 flush
 * - flush() → BOOTSTRAP 门禁检查 → 从 UIStateStore.pullLatest() → render(state)
 * - 禁止任何外部传入 data
 * 
 * BOOTSTRAP 阶段：flush 标记 pendingFlush = true，不执行 render
 * READY 阶段：正常 flush
 */
public class UIRefreshScheduler {

    private static final UIRefreshScheduler INSTANCE = new UIRefreshScheduler();
    public static UIRefreshScheduler getInstance() { return INSTANCE; }

    /** 是否正在执行当前 pulse 的渲染 */
    private final AtomicBoolean isRendering = new AtomicBoolean(false);

    /** 是否存在被 BOOTSTRAP 门禁挡住的 pending flush */
    private volatile boolean pendingFlush = false;

    /** 是否有 triggerRender 排队（pendingRequest） */
    private volatile boolean pendingRequest = false;

    /** 全局调用计数器（仅用于日志） */
    private int schedulerCallCount = 0;

    /**
     * 触发渲染。
     * 只允许排队，不允许立即执行。
     */
    public void triggerRender() {
        System.out.println("[TRIGGER-RENDER] entry");
        schedulerCallCount++;
        final int callNum = schedulerCallCount;
        pendingRequest = true;
        System.out.println("[UI-SCHEDULER] triggerRender #" + callNum + " queued | pendingRequest=true");
        Platform.runLater(() -> flush(callNum));
    }

    /**
     * 是否存在被挡住的 pending flush（用于 layout ready 后自动释放）。
     */
    public boolean hasPending() {
        return pendingFlush;
    }

    /** 诊断用 */
    public boolean isPendingFlush() {
        return pendingFlush;
    }

    /** 诊断用 */
    public boolean isPendingRequest() {
        return pendingRequest;
    }

    /**
     * 执行实际的刷新。
     * 通过 isRendering 保证同一 pulse 最多执行一次。
     * 只从 UIStateStore 拉取状态，不接收外部 data。
     */
    private void flush(int callNum) {
        System.out.println("[EXEC-ORDER] FLUSH_START | #" + callNum);
        System.out.println("[FLUSH-ENTER] #" + callNum
            + " | phase=" + UIContext.phase
            + " | pendingFlush(before)=" + pendingFlush
            + " | pendingRequest(before)=" + pendingRequest);

        // 硬门禁：BOOTSTRAP 阶段禁止 flush，标记 pending
        if (UIContext.phase == UIPhase.BOOTSTRAP) {
            pendingFlush = true;
            System.out.println("[FLUSH-BLOCKED-BOOTSTRAP] #" + callNum
                + " | pendingFlush=true | phase=BOOTSTRAP");
            return;
        }

        if (!isRendering.compareAndSet(false, true)) {
            System.out.println("[UI-SCHEDULER] flush #" + callNum + " SKIPPED (already rendering)");
            System.out.println("[FLUSH-EXIT] #" + callNum + " (already rendering)");
            return;
        }
        try {
            pendingFlush = false;

            // 从唯一状态源拉取最新数据
            final List<Student> state = UIStateStore.getInstance().pullLatest();
            if (state == null) {
                System.out.println("[UI-SCHEDULER] flush #" + callNum + " SKIPPED (no state)");
                System.out.println("[FLUSH-EXIT] #" + callNum + " (no state)");
                return;
            }
            System.out.println("[UI-SCHEDULER] flush #" + callNum + " | students=" + state.size());

            // 执行渲染
            if (renderCallback != null) {
                System.out.println("[EXEC-ORDER] RENDER_CALLBACK");
                System.out.println("[RENDER-CALLBACK] invoking with " + state.size() + " students");
                renderCallback.accept(state);
            }
        } finally {
            isRendering.set(false);
            pendingRequest = false;
            System.out.println("[FLUSH-EXIT] #" + callNum
                + " | pendingFlush=" + pendingFlush
                + " | pendingRequest=" + pendingRequest);
        }
    }

    /**
     * 公开 flush 入口（供 layout ready 后释放 pending flush 使用）。
     */
    public void flush() {
        flush(schedulerCallCount);
    }

    /** 渲染回调：由 GameController 设置，实际调用 view.updateRankTable() */
    private java.util.function.Consumer<List<Student>> renderCallback;

    public void setRenderCallback(java.util.function.Consumer<List<Student>> callback) {
        this.renderCallback = callback;
    }
}
