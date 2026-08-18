package deviation.ui;

/**
 * 事件来源标记：用于 EventTrace 回溯，快速定位事件触发点。
 */
public enum EventSource {
    /** 用户点击按钮 */
    USER_BUTTON,
    /** 自动推进（如周结束时自动处理） */
    AUTO_PROCESS,
    /** 调试/测试跳过 */
    DEBUG_SKIP,
    /** 加载存档 */
    LOAD_SAVE,
    /** NPC 模拟 */
    NPC_SIMULATION,
    /** 系统内部触发 */
    SYSTEM
}
