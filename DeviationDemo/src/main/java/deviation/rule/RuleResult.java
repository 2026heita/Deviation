package deviation.rule;

public enum RuleResult {

    CONTINUE,   // 继续执行后续规则
    STOP,       // 终止后续规则执行
    OVERRIDE    // 覆盖后续结果（保留扩展能力）
}
