package deviation.events;

/**
 * 状态健康度标记：Validator 在每次 transition 后评估并打标。
 * UI 层可根据状态决定是否展示或阻断。
 */
public enum StateStatus {
    /** 状态完全合法，所有不变量满足 */
    VALID,

    /** 状态存在可容忍的不一致（如课表缺失但可自动生成） */
    DEGRADED,

    /** 状态不可恢复，必须停止 */
    INVALID
}
