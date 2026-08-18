package deviation.gameplay.effect;

/**
 * 效果层级：用于分类 modifier 来源与计算优先级。
 *
 * 计算顺序（固定，deterministic）：
 *   BASE → EQUIPMENT → ENVIRONMENT → TEMPORARY → MENTAL → HIDDEN → EVENT
 *
 * 分层目的：
 * - 同一 EffectType 在不同 layer 的 modifier 可以分别查看/调试
 * - 避免周末 buff / 永久人格 / 精神污染 / 场景加成混在一起
 * - 方便平衡性调整和 NPC 行为分析
 */
public enum EffectLayer {

    /** 基础层：角色固有属性（最低优先级） */
    BASE(0),
    /** 装备层：道具/装备加成 */
    EQUIPMENT(1),
    /** 环境层：教室/家庭/天气等场景加成 */
    ENVIRONMENT(2),
    /** 临时层：周末行动/短期事件（可快速衰减） */
    TEMPORARY(3),
    /** 心理层：自信/压力/情绪等精神状态 */
    MENTAL(4),
    /** 隐藏层：认知偏移/潜意识影响（玩家不可见） */
    HIDDEN(5),
    /** 事件层：特殊剧情/全局事件（最高优先级） */
    EVENT(6);

    private final int order;

    EffectLayer(int order) {
        this.order = order;
    }

    public int getOrder() { return order; }

    /** 按计算顺序返回所有 layer */
    public static EffectLayer[] orderedLayers() {
        return new EffectLayer[] { BASE, EQUIPMENT, ENVIRONMENT, TEMPORARY, MENTAL, HIDDEN, EVENT };
    }
}
