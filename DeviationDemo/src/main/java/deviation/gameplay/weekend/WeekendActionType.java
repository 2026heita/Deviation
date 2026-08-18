package deviation.gameplay.weekend;

/**
 * 周末行动类型（9种）。
 *
 * 核心原则：
 * - 每次行动产生“微小变化”，长期累积改变角色倾向
 * - 不是数值策略，而是“感觉自己正在慢慢变成某种人”
 * - UI 不显示精确数值，只显示倾向描述
 */
public enum WeekendActionType {

    /** 深度刷题：长期 → 效率↑ 疲劳↑ 策略惯性↑ */
    DEEP_STUDY("深度刷题", "埋头刷题", "专注提升解题能力"),

    /** 错题回顾：长期 → 记忆↑ 逻辑↑ 压力微↑ */
    ERROR_REVIEW("错题回顾", "整理错题本", "巩固薄弱环节"),

    /** 自由放松：长期 → 压力↓ 情绪稳定↑ */
    FREE_RELAX("自由放松", "做喜欢的事", "缓解精神压力"),

    /** 睡眠恢复：长期 → 疲劳↓ 恢复速率↑ */
    SLEEP_RECOVERY("补觉", "好好睡一觉", "恢复精力"),

    /** 社交活动：长期 → 社交能量↑ 自信↑ 疲劳微↑ */
    SOCIAL_ACTIVITY("社交", "和朋友出去玩", "维持人际关系"),

    /** 观察：长期 → 观察敏感↑ 认知偏移微变 */
    OBSERVATION("观察", "安静地观察周围", "注意那些平时忽略的细节"),

    /** 信息收集：长期 → 记忆↑ 观察微↑ */
    INFO_GATHERING("信息收集", "到处打听消息", "获取更多背景信息"),

    /** 思考：长期 → 自我一致↑ 策略惯性微↑ */
    THINKING("独自思考", "什么都不做，只是想", "整理内心的混乱"),

    /** 随机漫步：长期 → 探索倾向↑ 随机事件触发率↑ */
    RANDOM_WALK("随意走走", "漫无目的地闲逛", "不带目的地探索");

    private final String displayName;
    private final String shortDesc;
    private final String tendency;

    WeekendActionType(String displayName, String shortDesc, String tendency) {
        this.displayName = displayName;
        this.shortDesc = shortDesc;
        this.tendency = tendency;
    }

    public String getDisplayName() { return displayName; }
    public String getShortDesc() { return shortDesc; }
    public String getTendency() { return tendency; }
}
