package deviation.events;

/**
 * 游戏事件枚举 — 统一事件总线的事件类型定义。
 * 
 * 架构约束：
 * - 所有跨层通信必须通过此枚举 + EventBus
 * - UI 只能 emit 事件，不能直接调用 Engine
 * - Engine 只能返回状态变更结果，不能直接操作 UI
 */
public enum GameEvent {
    /** 周推进事件：由 UI 的 advance 按钮触发 */
    WEEK_ADVANCED,
    
    /** 课表生成事件：由 Engine 在 transition 内部触发 */
    TIMETABLE_GENERATED,
    
    /** 状态变更事件：任何 GameState 变化后由 Engine 触发 */
    STATE_MUTATED,
    
    /** UI 渲染事件：由 EventBus 在 transition 完成后自动触发 */
    UI_RENDER,
    
    /** 周选择事件：由 UI 的周选择器触发 */
    WEEK_SELECTED;
}
