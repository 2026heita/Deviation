package deviation.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 事件分发中心（Gameplay Schema v1.0 — Minimal Event System）
 *
 * 职责：
 * - 事件分发中心
 * - 运行时解耦模块通信
 * - 不依赖任何业务逻辑
 */
public class EventBus {

    private final Map<GameEventType, List<EventListener>> listeners;

    public EventBus() {
        this.listeners = new HashMap<>();
    }

    /** 订阅指定类型事件 */
    public void subscribe(GameEventType type, EventListener listener) {
        listeners.computeIfAbsent(type, k -> new ArrayList<>()).add(listener);
    }

    /** 取消订阅 */
    public void unsubscribe(GameEventType type, EventListener listener) {
        List<EventListener> list = listeners.get(type);
        if (list != null) list.remove(listener);
    }

    /** 分发事件（同步调用所有监听器） */
    public void emit(GameEvent event) {
        List<EventListener> list = listeners.get(event.getType());
        if (list == null || list.isEmpty()) return;

        // 复制快照避免并发修改
        List<EventListener> snapshot = new ArrayList<>(list);
        for (EventListener listener : snapshot) {
            try {
                listener.onEvent(event);
            } catch (Exception e) {
                System.err.println("[EventBus] listener error: " + e.getMessage());
            }
        }
    }

    /** 分发事件（快捷方法） */
    public void emit(GameEventType type, String sourceId) {
        emit(new GameEvent(type, sourceId));
    }

    /** 获取指定类型监听器数量 */
    public int getListenerCount(GameEventType type) {
        List<EventListener> list = listeners.get(type);
        return list != null ? list.size() : 0;
    }

    /** 清空所有监听器 */
    public void clear() {
        listeners.clear();
    }
}
