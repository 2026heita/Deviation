package deviation.engine;

import java.util.*;

/**
 * 节点运行时增量（Runtime Delta）
 *
 * 职责：描述一次状态变更的完整差异信息。
 * 约束：
 * - 不可变（immutable）
 * - 仅由 NodeRuntimePipeline 产生
 * - 仅用于消费（UI / Event / Narrative / Memory / Save）
 *
 * 解决的问题：
 * - 全量 query → 增量推送
 * - 状态撕裂 → 原子变更描述
 * - 回滚 / replay → 可逆变更序列
 */
public final class NodeRuntimeDelta {

    /** Delta 类型（描述节点状态变化，非生命周期事件） */
    public enum DeltaType {
        NODE_UNLOCKED,
        NODE_RESEARCH_STARTED,
        NODE_PROGRESS,
        NODE_COMPLETED,
        NODE_STOPPED,
        NODE_ROLLBACK,
        /** 全量重建 Delta（仅通知各系统重新同步，非业务状态） */
        FULL_REBUILD
    }

    // ==================== 字段 ====================

    private final DeltaType type;
    private final String nodeId;            // 全量重建时可为 null
    private final long timestamp;           // 系统时间戳（毫秒）
    private final String source;            // 触发来源（如 "DefaultNodeAction", "ResearchManager"）

    // 变更前后状态
    private final Map<String, Object> oldState;
    private final Map<String, Object> newState;

    // 变更的字段名集合
    private final Set<String> changedFields;

    // 附加上下文（由 ChangeType 决定内容）
    private final Map<String, Object> context;

    // ==================== 构造器 ====================

    private NodeRuntimeDelta(
            DeltaType type,
            String nodeId,
            long timestamp,
            String source,
            Map<String, Object> oldState,
            Map<String, Object> newState,
            Set<String> changedFields,
            Map<String, Object> context
    ) {
        this.type = type;
        this.nodeId = nodeId;
        this.timestamp = timestamp;
        this.source = source;
        this.oldState = Collections.unmodifiableMap(oldState);
        this.newState = Collections.unmodifiableMap(newState);
        this.changedFields = Collections.unmodifiableSet(new LinkedHashSet<>(changedFields));
        this.context = Collections.unmodifiableMap(new HashMap<>(context));
    }

    // ==================== Getters ====================

    public DeltaType getType() { return type; }
    public String getNodeId() { return nodeId; }
    public long getTimestamp() { return timestamp; }
    public String getSource() { return source; }
    public Map<String, Object> getOldState() { return oldState; }
    public Map<String, Object> getNewState() { return newState; }
    public Set<String> getChangedFields() { return changedFields; }

    @SuppressWarnings("unchecked")
    public <T> T getContext(String key, Class<T> type) {
        Object v = context.get(key);
        return v != null && type.isInstance(v) ? (T) v : null;
    }

    public Map<String, Object> getContext() { return context; }

    // ==================== Builder ====================

    public static Builder builder(DeltaType type) {
        return new Builder(type);
    }

    public static class Builder {
        private final DeltaType type;
        private String nodeId;
        private long timestamp;
        private String source;
        private Map<String, Object> oldState = new LinkedHashMap<>();
        private Map<String, Object> newState = new LinkedHashMap<>();
        private Set<String> changedFields = new LinkedHashSet<>();
        private Map<String, Object> context = new HashMap<>();

        private Builder(DeltaType type) {
            this.type = type;
            this.timestamp = System.currentTimeMillis();
        }

        public Builder nodeId(String v) { this.nodeId = v; return this; }
        public Builder timestamp(long v) { this.timestamp = v; return this; }
        public Builder source(String v) { this.source = v; return this; }
        public Builder oldState(Map<String, Object> v) { this.oldState = new LinkedHashMap<>(v); return this; }
        public Builder newState(Map<String, Object> v) { this.newState = new LinkedHashMap<>(v); return this; }
        public Builder changedFields(Set<String> v) { this.changedFields = new LinkedHashSet<>(v); return this; }
        public Builder changedField(String field) { this.changedFields.add(field); return this; }
        public Builder context(String key, Object value) { this.context.put(key, value); return this; }

        public NodeRuntimeDelta build() {
            return new NodeRuntimeDelta(
                    type, nodeId, timestamp, source,
                    oldState, newState, changedFields, context
            );
        }
    }

    // ==================== 辅助方法 ====================

    /** 获取某个字段在旧状态中的值 */
    public Object getOldField(String field) {
        return oldState.get(field);
    }

    /** 获取某个字段在新状态中的值 */
    public Object getNewField(String field) {
        return newState.get(field);
    }

    /** 检查某个字段是否发生变化 */
    public boolean hasChanged(String field) {
        return changedFields.contains(field);
    }

    @Override
    public String toString() {
        return "NodeRuntimeDelta{type=" + type +
                ", nodeId='" + nodeId + '\'' +
                ", changedFields=" + changedFields +
                ", timestamp=" + timestamp + '}';
    }
}
