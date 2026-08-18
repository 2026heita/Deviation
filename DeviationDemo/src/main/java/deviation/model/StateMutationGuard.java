package deviation.model;

/**
 * 状态修改守卫：确保只有 engine/pipeline 能修改 GameState。
 * 防止 UI 或其他组件偷偷污染状态。
 *
 * 阶段区分：
 * - 初始化阶段（initMode=true）：允许自由修改（DemoDataFactory 等）
 * - 运行阶段（initMode=false）：只有 beginMutation()/endMutation() 包裹的代码能修改
 */
public class StateMutationGuard {

    private static final ThreadLocal<Boolean> mutationAllowed = ThreadLocal.withInitial(() -> true);
    private static volatile boolean initMode = true;

    /** 退出初始化模式，启用守卫 */
    public static void exitInitMode() {
        initMode = false;
        mutationAllowed.set(false);
    }

    public static void beginMutation() {
        if (initMode) return;
        mutationAllowed.set(true);
    }

    public static void endMutation() {
        if (initMode) return;
        mutationAllowed.set(false);
    }

    /** 白名单执行：在 mutation scope 内运行 runnable */
    public static void runWithMutation(Runnable action) {
        beginMutation();
        try {
            action.run();
        } finally {
            endMutation();
        }
    }

    public static void checkMutation(String methodName) {
        if (initMode) return;
        if (!mutationAllowed.get()) {
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            String caller = stack.length > 3 ? stack[3].toString() : "unknown";
            System.err.println("[ILLEGAL_STATE_MUTATION] setter=" + methodName + " caller=" + caller);
            throw new IllegalStateException(
                "非法状态修改！方法: " + methodName +
                " 调用者: " + caller +
                " — 只有 Engine.advance() 内允许修改 GameState");
        }
    }
}
