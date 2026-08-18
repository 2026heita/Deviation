package deviation.engine;

import java.util.HashMap;
import java.util.Map;

/**
 * 研发效果监听器（Gameplay Schema v1.0 — Event-Driven Runtime）
 * 监听 MODIFIER_APPLIED / RESEARCH_COMPLETED 事件，追踪效果应用。
 */
public class ResearchEffectListener implements EventListener {

    private final Map<String, Integer> appliedModifiers = new HashMap<>();  // nodeId -> count

    @Override
    public void onEvent(GameEvent event) {
        switch (event.getType()) {
            case MODIFIER_APPLIED:
                String nodeId = event.getSourceId();
                appliedModifiers.put(nodeId, appliedModifiers.getOrDefault(nodeId, 0) + 1);
                System.out.println("[EffectListener] modifier applied for: " + nodeId);
                break;

            case RESEARCH_COMPLETED:
                System.out.println("[EffectListener] research completed: " + event.getSourceId());
                break;

            default:
                break;
        }
    }

    public int getAppliedCount(String nodeId) {
        return appliedModifiers.getOrDefault(nodeId, 0);
    }
}
