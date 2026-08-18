package deviation.engine;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 游戏事件对象（Gameplay Schema v1.0 — Minimal Event System）
 *
 * 职责：
 * - 纯数据载体
 * - 不参与业务逻辑
 * - 不包含任何 UI 引用
 */
public class GameEvent {

    private final GameEventType type;
    private final String sourceId;
    private final long timestamp;
    private final Map<String, Object> payload;

    public GameEvent(GameEventType type, String sourceId) {
        this(type, sourceId, Collections.emptyMap());
    }

    public GameEvent(GameEventType type, String sourceId, Map<String, Object> payload) {
        this.type = type;
        this.sourceId = sourceId;
        this.timestamp = System.currentTimeMillis();
        this.payload = payload != null ? new HashMap<>(payload) : new HashMap<>();
    }

    /** Builder 风格快捷构造 */
    public static Builder of(GameEventType type) {
        return new Builder(type);
    }

    public static class Builder {
        private final GameEventType type;
        private String sourceId;
        private Map<String, Object> payload = new HashMap<>();

        Builder(GameEventType type) { this.type = type; }

        public Builder source(String sourceId) { this.sourceId = sourceId; return this; }
        public Builder payload(String key, Object value) { this.payload.put(key, value); return this; }

        public GameEvent build() {
            return new GameEvent(type, sourceId, payload);
        }
    }

    // Getters
    public GameEventType getType() { return type; }
    public String getSourceId() { return sourceId; }
    public long getTimestamp() { return timestamp; }
    public Map<String, Object> getPayload() { return Collections.unmodifiableMap(payload); }

    @SuppressWarnings("unchecked")
    public <T> T getPayload(String key) {
        return (T) payload.get(key);
    }

    @Override
    public String toString() {
        return "GameEvent{" + type + ", source=" + sourceId + ", t=" + timestamp + "}";
    }
}
