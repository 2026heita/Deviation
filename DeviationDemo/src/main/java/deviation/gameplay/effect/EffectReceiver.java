package deviation.gameplay.effect;

/**
 * 效果接收者接口：统一管理 buff/debuff 的添加、移除、衰减。
 *
 * 继承关系：
 *   EffectReceiver
 *     ├─ Student（玩家）
 *     └─ NPC（所有非玩家角色）
 *
 * 未来扩展：
 *     ├─ Teacher
 *     ├─ ClassAtmosphere
 *     └─ Environment
 */
public interface EffectReceiver {

    /** 获取效果容器 */
    EffectContainer getEffectContainer();

    /** 添加效果 */
    void addEffect(EffectModifier modifier);

    /** 移除指定来源的效果 */
    void removeEffectsFrom(String sourceId);

    /** 所有效果衰减一周 */
    void tickEffects();

    /** 获取实体名称（用于 debug/snapshot） */
    String getEntityName();
}
