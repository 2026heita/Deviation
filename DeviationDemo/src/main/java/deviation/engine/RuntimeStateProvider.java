package deviation.engine;

/**
 * 运行时状态提供者接口（Gameplay Schema v1.0 — Unified Unlock Rule System）
 * 为 UnlockRuleEngine 提供运行时状态查询。
 */
public interface RuntimeStateProvider {
    boolean isNodeCompleted(String nodeId);
    boolean isNodeResearching(String nodeId);
    int getCompletedNodeCount();
    int getActiveResearchSlots();
    int getMaxResearchSlots();
    float getResearchSpeed();
}
