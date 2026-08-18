package deviation.gameplay.effect;

/**
 * 效果类型枚举：所有 buff/debuff 的分类维度。
 *
 * 用途：
 * - 周末收益（学习/休息/社交）
 * - 科目微弱累计（长期课堂效应）
 * - NPC 状态影响
 * - 疲劳/专注/情绪/认知偏移
 *
 * 所有属性以 0.0 为基准，正值为增益，负值为衰减。
 * 实际范围由 EffectContainer 统一约束。
 */
public enum EffectType {

    // === 认知 ===
    /** 学习效率：影响所有科目进度积累 */
    LEARNING_EFFICIENCY("学习效率", "cognitive"),
    /** 逻辑思维：理科科目加成 */
    LOGIC_THINKING("逻辑思维", "cognitive"),
    /** 语言感知：文科科目加成 */
    LANGUAGE_PERCEPTION("语言感知", "cognitive"),
    /** 记忆稳定性：知识保留率 */
    MEMORY_STABILITY("记忆稳定性", "cognitive"),
    /** 观察敏感度：信息获取能力 */
    OBSERVATION_SENSITIVITY("观察敏感度", "cognitive"),

    // === 精力 ===
    /** 疲劳：负面，越高效率越低 */
    FATIGUE("疲劳", "energy"),
    /** 专注力：正面，影响单次学习质量 */
    FOCUS("专注力", "energy"),
    /** 社交能量：影响 NPC 交互效果 */
    SOCIAL_ENERGY("社交能量", "energy"),
    /** 恢复速率：疲劳自然下降速度 */
    RECOVERY_RATE("恢复速率", "energy"),

    // === 心理 ===
    /** 自信心：正面，影响排名波动和事件触发 */
    CONFIDENCE("自信心", "psychology"),
    /** 精神压力：负面，积累到阈值触发事件 */
    MENTAL_PRESSURE("精神压力", "psychology"),
    /** 情绪稳定性：减少随机波动 */
    EMOTION_STABILITY("情绪稳定性", "psychology"),
    /** 探索倾向：增加随机行为多样性 */
    EXPLORATION_TENDENCY("探索倾向", "psychology"),

    // === 隐藏 ===
    /** 认知偏移：影响对事件的理解方式 */
    COGNITIVE_BIAS("认知偏移", "hidden"),
    /** 自我一致性：决策连贯性 */
    SELF_CONSISTENCY("自我一致性", "hidden"),
    /** 策略惯性：改变策略的阻力 */
    STRATEGY_INERTIA("策略惯性", "hidden");

    private final String displayName;
    private final String category;

    EffectType(String displayName, String category) {
        this.displayName = displayName;
        this.category = category;
    }

    public String getDisplayName() { return displayName; }
    public String getCategory() { return category; }

    @Override
    public String toString() { return displayName; }
}
