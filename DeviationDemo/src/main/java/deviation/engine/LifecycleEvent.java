package deviation.engine;

import java.util.*;

/**
 * 系统生命周期事件（不可变）
 * 
 * 职责：描述系统生命周期变化（非节点状态变化）。
 * 与 RuntimeDelta 完全分离：
 * - RuntimeDelta = "节点 X 的状态从 A 变为 B"
 * - LifecycleEvent = "系统整体进入/离开某个阶段"
 * 
 * 使用场景：
 * - FULL_REBUILD_STARTED / FULL_REBUILD_FINISHED
 * - WORLD_RESET
 * - SNAPSHOT_RESTORED
 * - REPLAY_STARTED / REPLAY_FINISHED
 * - BRANCH_CREATED
 * 
 * Pipeline 在生命周期阶段转换时广播 LifecycleEvent，
 * Subscriber 通过 onLifecycleEvent() 接收（而非 onDelta）。
 */
public final class LifecycleEvent {

    /** 生命周期事件类型 */
    public enum EventType {
        FULL_REBUILD_STARTED,
        FULL_REBUILD_FINISHED,
        WORLD_RESET,
        SNAPSHOT_RESTORED,
        REPLAY_STARTED,
        REPLAY_FINISHED,
        BRANCH_CREATED,
        SAVE_EXPORTED,
        SAVE_IMPORTED
    }

    private final EventType type;
    private final String source;
    private final long timestamp;
    private final Map<String, Object> context;

    private LifecycleEvent(EventType type, String source, long timestamp, Map<String, Object> context) {
        this.type = type;
        this.source = source;
        this.timestamp = timestamp;
        this.context = Collections.unmodifiableMap(new HashMap<>(context));
    }

    public EventType getType() { return type; }
    public String getSource() { return source; }
    public long getTimestamp() { return timestamp; }

    @SuppressWarnings("unchecked")
    public <T> T getContext(String key, Class<T> type) {
        Object v = context.get(key);
        return v != null && type.isInstance(v) ? (T) v : null;
    }

    public static Builder builder(EventType type) {
        return new Builder(type);
    }

    public static class Builder {
        private final EventType type;
        private String source = "system";
        private long timestamp = System.currentTimeMillis();
        private Map<String, Object> context = new HashMap<>();

        private Builder(EventType type) { this.type = type; }

        public Builder source(String v) { this.source = v; return this; }
        public Builder timestamp(long v) { this.timestamp = v; return this; }
        public Builder context(String key, Object value) { this.context.put(key, value); return this; }

        public LifecycleEvent build() {
            return new LifecycleEvent(type, source, timestamp, context);
        }
    }

    @Override
    public String toString() {
        return "LifecycleEvent{type=" + type + ", source='" + source + "'}";
    }
}
