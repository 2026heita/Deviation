package deviation.engine;

/**
 * 事件监听接口（Gameplay Schema v1.0 — Minimal Event System）
 */
public interface EventListener {
    void onEvent(GameEvent event);
}
