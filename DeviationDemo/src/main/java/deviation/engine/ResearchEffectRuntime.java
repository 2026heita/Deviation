package deviation.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 研发效果运行时管理（Gameplay Schema v1.0 — Effect Propagation Layer）
 *
 * 职责：
 * - 管理所有已激活的节点效果
 * - 维护 ActiveModifier 列表
 * - 响应节点完成事件，自动激活效果
 * - 为 ResearchRuntimeModifier 提供聚合数据
 */
public class ResearchEffectRuntime {

    private final List<ActiveModifier> activeModifiers;

    public ResearchEffectRuntime() {
        this.activeModifiers = new ArrayList<>();
    }

    /** 激活节点的所有效果 */
    public void activateNodeEffects(String nodeId, List<java.util.Map.Entry<String, Double>> modifiers) {
        if (modifiers == null || modifiers.isEmpty()) return;

        for (java.util.Map.Entry<String, Double> entry : modifiers) {
            String key = entry.getKey();
            double value = entry.getValue();
            ActiveModifier.Type type = classifyModifier(key);
            ActiveModifier modifier = new ActiveModifier(nodeId, type, value);
            activeModifiers.add(modifier);
            System.out.println("[ResearchEffectRuntime] activated effect: "
                    + nodeId + " -> " + type + " = " + value);
        }
    }

    /** 将 modifier key 字符串分类为枚举类型 */
    private ActiveModifier.Type classifyModifier(String key) {
        if (key.contains("speed") || key.contains("Speed")) {
            return ActiveModifier.Type.GLOBAL_RESEARCH_SPEED;
        }
        if (key.contains("slot") || key.contains("Slot")) {
            return ActiveModifier.Type.MAX_RESEARCH_SLOTS;
        }
        if (key.contains("efficiency") || key.contains("Efficiency")) {
            return ActiveModifier.Type.TASK_EFFICIENCY;
        }
        // 自定义属性（观察敏感度、环境识别速度等）
        return ActiveModifier.Type.GENERIC_STAT;
    }

    /** 获取全局研发速度倍率（所有 GLOBAL_RESEARCH_SPEED 效果叠加） */
    public float getGlobalSpeedMultiplier() {
        float multiplier = 1.0f;
        for (ActiveModifier m : activeModifiers) {
            if (m.getType() == ActiveModifier.Type.GLOBAL_RESEARCH_SPEED) {
                multiplier *= (float) m.getValue();
            }
        }
        return multiplier;
    }

    /** 获取节点效率倍率（所有 TASK_EFFICIENCY 效果叠加） */
    public float getTaskEfficiencyMultiplier() {
        float multiplier = 1.0f;
        for (ActiveModifier m : activeModifiers) {
            if (m.getType() == ActiveModifier.Type.TASK_EFFICIENCY) {
                multiplier *= (float) m.getValue();
            }
        }
        return multiplier;
    }

    /** 获取额外槽位数量 */
    public int getBonusSlots() {
        int bonus = 0;
        for (ActiveModifier m : activeModifiers) {
            if (m.getType() == ActiveModifier.Type.MAX_RESEARCH_SLOTS) {
                bonus += (int) m.getValue();
            }
        }
        return bonus;
    }

    /** 获取所有活跃修改器 */
    public List<ActiveModifier> getActiveModifiers() {
        return Collections.unmodifiableList(activeModifiers);
    }

    /** 获取指定节点的活跃修改器数量 */
    public int getModifierCountForNode(String nodeId) {
        int count = 0;
        for (ActiveModifier m : activeModifiers) {
            if (m.getSourceNodeId().equals(nodeId)) count++;
        }
        return count;
    }

    /** 清空所有活跃修改器（用于 FULL_REBUILD） */
    public void clearAll() {
        int before = activeModifiers.size();
        activeModifiers.clear();
        System.out.println("[ResearchEffectRuntime] cleared " + before + " active modifiers");
    }
}
