package deviation.engine;

import java.util.*;

/**
 * 运行时更新请求（不可变）
 * 
 * 职责：携带完整的状态变更上下文，供 Pipeline 执行。
 * 约束：
 * - 不可变（immutable）
 * - 仅 Scheduler（ResearchManager）产生
 * - 仅 Pipeline 消费
 * 
 * 替代原 NodeStateChange（NodeStateChange 改为本类的别名，不再独立存在）。
 */
public final class RuntimeUpdateRequest {

    /** 请求类型 */
    public enum RequestType {
        NODE_UNLOCKED,
        NODE_RESEARCH_STARTED,
        NODE_PROGRESS,
        NODE_COMPLETED,
        NODE_STOPPED,
        NODE_ROLLBACK,
        FULL_REBUILD
    }

    // ==================== 字段 ====================

    private final RequestType type;
    private final String nodeId;
    private final String source;            // 触发来源（如 "ResearchManager", "DefaultNodeAction"）
    private final long timestamp;
    private final Map<String, Object> payload;  // 扩展字段（modifiers/features/etc）

    // ==================== 构造器 ====================

    private RuntimeUpdateRequest(RequestType type, String nodeId, String source,
                                  long timestamp, Map<String, Object> payload) {
        this.type = Objects.requireNonNull(type);
        this.nodeId = nodeId;
        this.source = Objects.requireNonNull(source, "source is null");
        this.timestamp = timestamp;
        this.payload = Collections.unmodifiableMap(new HashMap<>(payload));
    }

    public RequestType getType() { return type; }
    public String getNodeId() { return nodeId; }
    public String getSource() { return source; }
    public long getTimestamp() { return timestamp; }
    public Map<String, Object> getPayload() { return payload; }

    @SuppressWarnings("unchecked")
    public <T> T getPayload(String key, Class<T> type) {
        Object v = payload.get(key);
        return v != null && type.isInstance(v) ? (T) v : null;
    }

    public boolean hasPayload(String key) {
        return payload.containsKey(key);
    }

    // ==================== Builder ====================

    public static Builder builder(RequestType type) {
        return new Builder(type);
    }

    public static class Builder {
        private final RequestType type;
        private String nodeId;
        private String source;
        private long timestamp;
        private Map<String, Object> payload = new LinkedHashMap<>();

        private Builder(RequestType type) {
            this.type = type;
            this.source = "unknown";
            this.timestamp = System.currentTimeMillis();
        }

        public Builder nodeId(String v) { this.nodeId = v; return this; }
        public Builder source(String v) { this.source = v; return this; }
        public Builder timestamp(long v) { this.timestamp = v; return this; }
        public Builder payload(String key, Object value) {
            payload.put(key, value);
            return this;
        }

        public RuntimeUpdateRequest build() {
            return new RuntimeUpdateRequest(type, nodeId, source, timestamp, payload);
        }
    }

    @Override
    public String toString() {
        return "RuntimeUpdateRequest{type=" + type + ", nodeId='" + nodeId +
                "', source='" + source + "'}";
    }
}
