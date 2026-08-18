package deviation.engine;

/**
 * Advance 重入防护：确保同一时刻只有一个 advance 在执行。
 * 防止：双 dispatch / 双按钮触发 / runLater 重入 / listener 重入 / UI 连点。
 */
public class AdvanceGuard {

    private static final ThreadLocal<Boolean> advancing = ThreadLocal.withInitial(() -> false);

    public static void beginAdvance() {
        if (advancing.get()) {
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            String caller = stack.length > 3 ? stack[3].toString() : "unknown";
            String week = "unknown";
            try {
                // try to get current week from active GameState if available
            } catch (Exception ignored) {}
            System.err.println("[ADVANCE REENTRY BLOCKED] thread=" + Thread.currentThread().getName()
                + " caller=" + caller + " week=" + week);
            throw new IllegalStateException(
                "重复 advance 检测！当前线程: " + Thread.currentThread().getName()
                + " 调用者: " + caller);
        }
        advancing.set(true);
    }

    public static void endAdvance() {
        advancing.set(false);
    }
}
