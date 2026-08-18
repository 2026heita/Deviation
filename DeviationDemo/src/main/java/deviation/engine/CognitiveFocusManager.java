package deviation.engine;

import java.util.ArrayList;
import java.util.List;

public class CognitiveFocusManager {

    private static String currentFocus = null;
    private static final List<String> focusHistory = new ArrayList<>();

    /**
     * 获取当前有效观察敏感度
     * 基础值 + 已解锁节点的加成汇总
     */
    public static double getEffectiveObservationSensitivity() {
        double base = 0.0;
        double bonus = ObservationBonusRegistry.getObservationSensitivityBonus();
        return base + bonus;
    }

    /**
     * 计算事件观察敏感度
     * 用于决定某个事件是否进入观察范围
     * @param eventTags 事件的标签列表
     * @return 观察命中概率 (0.0~1.0)
     */
    public static double calculateObservationChance(List<String> eventTags) {
        double baseChance = 0.10; // 基础10%命中率
        double sensitivity = getEffectiveObservationSensitivity();
        int tagWeight = ObservationBonusRegistry.getEventTagWeight(eventTags);
        
        // 每个匹配标签增加25%命中权重（校准：提高节点选择意义感）
        double tagBonus = tagWeight * 0.25;
        
        // NarrativeState 影响：叙事强度 ↑ → tag match 权重 ↑
        double narrativeTagBonus = NarrativeState.getTagMatchBonus();
        
        // NarrativeState 影响：稳定度 ↓ → focus 漂移概率 ↑（降低命中率）
        double driftPenalty = NarrativeState.getFocusDriftChance();
        
        // 综合命中概率 = 基础 + 敏感度加成 + 标签匹配 + 叙事增益 - 漂移惩罚
        double chance = baseChance + sensitivity + tagBonus + narrativeTagBonus - driftPenalty;
        return Math.max(0.0, Math.min(chance, 1.0));
    }

    public static void setFocus(String nodeId) {
        String oldFocus = currentFocus;
        currentFocus = nodeId;
        focusHistory.add(nodeId);
        
        double sensitivity = getEffectiveObservationSensitivity();
        System.out.println("[Focus] 认知焦点已设置: " + nodeId);
        System.out.println("[Focus] 有效观察敏感度: " + String.format("%.2f", sensitivity));
        if (oldFocus != null) {
            System.out.println("[Focus] 旧焦点: " + oldFocus + " -> 新焦点: " + nodeId);
        }
    }

    public static String getCurrentFocus() {
        return currentFocus;
    }

    public static List<String> getFocusHistory() {
        return new ArrayList<>(focusHistory);
    }

    public static int getFocusCount() {
        return focusHistory.size();
    }

    public static void clearFocus() {
        currentFocus = null;
        System.out.println("[Focus] 认知焦点已清除");
    }
}
