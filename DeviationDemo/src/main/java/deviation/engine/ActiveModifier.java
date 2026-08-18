package deviation.engine;

/**
 * 活跃修改器记录（Gameplay Schema v1.0 — Effect Propagation Layer）
 *
 * 职责：
 * - 记录修改器来源节点
 * - 记录修改器类型和值
 * - 支持持久化追踪
 */
public class ActiveModifier {

    public enum Type {
        GLOBAL_RESEARCH_SPEED,   // 全局研发速度
        NODE_RESEARCH_SPEED,     // 指定节点类别速度
        MAX_RESEARCH_SLOTS,      // 最大并行槽位
        TASK_EFFICIENCY,         // 任务效率
        GENERIC_STAT             // 通用属性（observationSensitivity 等自定义统计）
    }

    private final String sourceNodeId;   // 来源节点 ID
    private final Type type;
    private final double value;           // 修改值

    public ActiveModifier(String sourceNodeId, Type type, double value) {
        this.sourceNodeId = sourceNodeId;
        this.type = type;
        this.value = value;
    }

    public String getSourceNodeId() { return sourceNodeId; }
    public Type getType() { return type; }
    public double getValue() { return value; }
}
