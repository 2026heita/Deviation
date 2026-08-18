package deviation.gameplay.effect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 效果容器：统一管理 activeEffects，提供 getFinalValue(base) 计算。
 *
 * 规则：
 * - 任何系统不能直接改属性，只能通过 addEffect() 添加 modifier
 * - 叠加/衰减/duration/移除全部在容器内部统一处理
 * - 每次 tickDown() 返回新 EffectContainer 实例（容器本身 immutable）
 * - getFinalValue() 最终统一 clamp（EffectRules）
 *
 * 集成：
 * Student / NPC 统一持有 EffectContainer 实例
 */
public final class EffectContainer {

    /** 键 = sourceId + ":" + effectType name + ":" + layer，值 = modifier */
    private final Map<String, EffectModifier> activeEffects;
    /** Phase L: 原因记录（按 reasonId 索引，保留最近 N 条） */
    private final List<StateReason> reasonLog;
    private static final int MAX_REASON_LOG = 50;

    public EffectContainer() {
        this.activeEffects = new LinkedHashMap<>();
        this.reasonLog = new ArrayList<>();
    }

    private EffectContainer(Map<String, EffectModifier> effects, List<StateReason> reasons) {
        this.activeEffects = new LinkedHashMap<>(effects);
        this.reasonLog = new ArrayList<>(reasons);
    }

    /**
     * 添加效果。
     * - 如果 stackable=true：追加新 modifier
     * - 如果 stackable=false：替换同 key 的旧 modifier
     *
     * @return 新的 EffectContainer 实例（原始不变）
     */
    public EffectContainer addEffect(EffectModifier modifier) {
        Map<String, EffectModifier> copy = new LinkedHashMap<>(activeEffects);
        String key = makeKey(modifier);
        if (modifier.isStackable()) {
            String uniqueKey = key + "#" + copy.size();
            copy.put(uniqueKey, modifier);
        } else {
            copy.put(key, modifier);
        }
        // Phase L: 记录原因
        List<StateReason> newReasons = new ArrayList<>(reasonLog);
        StateReason reason = resolveReason(modifier);
        if (reason != null) {
            newReasons.add(reason);
            while (newReasons.size() > MAX_REASON_LOG) {
                newReasons.remove(0);
            }
        }
        return new EffectContainer(copy, newReasons);
    }

    /**
     * 移除指定来源的效果。
     *
     * @return 新的 EffectContainer 实例
     */
    public EffectContainer removeEffectsFrom(String sourceId) {
        Map<String, EffectModifier> copy = new LinkedHashMap<>(activeEffects);
        copy.keySet().removeIf(k -> k.startsWith(sourceId + ":"));
        return new EffectContainer(copy, reasonLog);
    }

    /**
     * 衰减所有效果一周（duration - 1）。
     * 过期的效果自动移除。
     *
     * @return 新的 EffectContainer 实例
     */
    public EffectContainer tickDown() {
        Map<String, EffectModifier> copy = new LinkedHashMap<>();
        for (Map.Entry<String, EffectModifier> e : activeEffects.entrySet()) {
            EffectModifier ticked = e.getValue().tickDown();
            if (ticked != null) {
                copy.put(e.getKey(), ticked);
            }
        }
        return new EffectContainer(copy, reasonLog);
    }

    /**
     * 计算某类型的最终修正值。
     *
     * 按 layer 固定顺序累加：BASE → EQUIPMENT → ENVIRONMENT → TEMPORARY → MENTAL → HIDDEN → EVENT
     * 最后统一 clamp 到 EffectRules 范围。
     *
     * @param base  基础值
     * @param type  效果类型
     * @return clamp(base + sum(all matching modifiers))
     */
    public double getFinalValue(double base, EffectType type) {
        double total = base;
        // 按 layer 固定顺序累加（deterministic）
        for (EffectLayer layer : EffectLayer.orderedLayers()) {
            for (EffectModifier m : activeEffects.values()) {
                if (m.getEffectType() == type && m.getLayer() == layer) {
                    total += m.getValue();
                }
            }
        }
        // K.2: 统一软限制
        return EffectRules.clamp(type, total);
    }

    /**
     * 获取某类型的总修正量（不含 base，已 clamp）。
     */
    public double getModifierSum(EffectType type) {
        double total = 0;
        for (EffectLayer layer : EffectLayer.orderedLayers()) {
            for (EffectModifier m : activeEffects.values()) {
                if (m.getEffectType() == type && m.getLayer() == layer) {
                    total += m.getValue();
                }
            }
        }
        return EffectRules.clamp(type, total);
    }

    /**
     * 获取所有活跃效果（只读）。
     */
    public List<EffectModifier> getActiveEffects() {
        return Collections.unmodifiableList(new ArrayList<>(activeEffects.values()));
    }

    /**
     * 按类别过滤效果。
     */
    public List<EffectModifier> getByCategory(String category) {
        List<EffectModifier> result = new ArrayList<>();
        for (EffectModifier m : activeEffects.values()) {
            if (m.getSourceCategory().equals(category)) {
                result.add(m);
            }
        }
        return result;
    }

    /**
     * 按层级过滤效果。
     */
    public List<EffectModifier> getByLayer(EffectLayer layer) {
        List<EffectModifier> result = new ArrayList<>();
        for (EffectModifier m : activeEffects.values()) {
            if (m.getLayer() == layer) {
                result.add(m);
            }
        }
        return result;
    }

    /**
     * 效果数量。
     */
    public int size() {
        return activeEffects.size();
    }

    /**
     * 是否有效果。
     */
    public boolean isEmpty() {
        return activeEffects.isEmpty();
    }

    /** 摘要输出 */
    public String summary() {
        if (activeEffects.isEmpty()) return "无效果";
        StringBuilder sb = new StringBuilder();
        for (EffectLayer layer : EffectLayer.orderedLayers()) {
            List<EffectModifier> layerEffects = getByLayer(layer);
            if (!layerEffects.isEmpty()) {
                sb.append("【").append(layer).append("】\n");
                for (EffectModifier m : layerEffects) {
                    sb.append("  ").append(m).append("\n");
                }
            }
        }
        return sb.toString();
    }

    private static String makeKey(EffectModifier m) {
        return m.getSourceId() + ":" + m.getEffectType().name() + ":" + m.getLayer();
    }

    // ==================== Phase L: 原因追溯 ====================

    /**
     * 获取影响某 effectType 的最近原因。
     *
     * @param type  效果类型
     * @param limit 最多返回条数
     * @return 最近 N 条原因（按时间倒序，最新的在前）
     */
    public List<StateReason> getReasons(EffectType type, int limit) {
        List<StateReason> result = new ArrayList<>();
        for (int i = reasonLog.size() - 1; i >= 0 && result.size() < limit; i--) {
            StateReason r = reasonLog.get(i);
            if (r.getEffectType() == type) {
                result.add(r);
            }
        }
        return result;
    }

    /** 获取所有原因的最近 N 条 */
    public List<StateReason> getRecentReasons(int limit) {
        List<StateReason> result = new ArrayList<>();
        for (int i = reasonLog.size() - 1; i >= 0 && result.size() < limit; i--) {
            StateReason r = reasonLog.get(i);
            if (!r.isHidden()) {
                result.add(r);
            }
        }
        return result;
    }

    /** 原因记录数量 */
    public int reasonLogSize() {
        return reasonLog.size();
    }

    /**
     * 从 modifier 自动解析 StateReason。
     * 如果 modifier 的 sourceId 已包含语义信息，直接生成简单原因。
     */
    private static StateReason resolveReason(EffectModifier m) {
        return StateReason.simple(
            m.getReasonId(),
            m.getSourceId(),
            -1, // week 由上层填充
            m.getEffectType(),
            m.getValue()
        );
    }
}
