package deviation.ui;

import javafx.application.Platform;

/**
 * UI 生命周期护栏：确保所有 UI 操作在 JavaFX 应用线程执行。
 */
public class UiStateGuard {

    /** 断言当前线程为 JavaFX Application Thread */
    public static void assertFxThread() {
        if (!Platform.isFxApplicationThread()) {
            Thread t = Thread.currentThread();
            throw new IllegalStateException(
                "UI 操作必须在 JavaFX 线程执行！当前线程: " + t.getName() + " [" + t.getId() + "]");
        }
    }
}
