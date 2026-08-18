package deviation.ui;

/**
 * 全局模态滚轮路由管理。
 *
 * 规则：
 * - modal open → 所有滚轮事件只发给 modal
 * - modal close → 滚轮还给主界面
 * - 防止多个 scroll handler 同时消费 deltaY
 */
public final class ScrollContextManager {
    private static volatile boolean modalOpen = false;

    private ScrollContextManager() {}

    public static void openModal() {
        modalOpen = true;
    }

    public static void closeModal() {
        modalOpen = false;
    }

    public static boolean shouldRouteToModal() {
        return modalOpen;
    }
}
