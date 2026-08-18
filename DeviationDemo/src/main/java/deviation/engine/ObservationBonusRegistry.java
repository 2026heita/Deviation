package deviation.engine;

import deviation.config.ObservationNodeDatabase;
import deviation.config.ObservationNodeDefinition;

import java.util.*;

/**
 * 观察节点加成注册表（配置→行为绑定层）
 * 
 * 职责：
 * 1. 管理已解锁节点的运行时加成汇总
 * 2. 将配置数值转化为可计算的运行时参数
 * 3. 为各系统提供统一的加成查询接口
 * 
 * 加成映射：
 * - observationSensitivityBonus → CognitiveFocusManager 焦点捕获范围
 * - hiddenEventChanceBonus     → EventEngine 隐藏事件触发概率
 * - relatedEventTags            → CognitiveEventMatcher 事件匹配权重
 * - unlockSemanticConflict      → RuleEngine 语义冲突允许标志
 * 
 * 注意：本类通过 NodeRuntimePipeline 被调用，禁止外部直接修改状态。
 */
public class ObservationBonusRegistry {

    /** 单例实例（由 GameEngine 初始化，全局查询访问） */
    private static ObservationBonusRegistry instance;

    /** 获取全局实例（仅用于查询，禁止用于状态修改） */
    public static ObservationBonusRegistry getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ObservationBonusRegistry not initialized. Must be created by GameEngine first.");
        }
        return instance;
    }

    /** 设置全局实例（仅 GameEngine 初始化时调用） */
    static void setInstance(ObservationBonusRegistry registry) {
        instance = registry;
    }

    // ==================== 便捷静态查询（委托给实例） ====================

    /** 便捷查询：是否允许语义冲突 */
    public static boolean isSemanticConflictUnlocked() {
        return getInstance().isSemanticConflictUnlockedInstance();
    }

    /** 便捷查询：节点是否已解锁 */
    public static boolean isUnlocked(String nodeId) {
        return getInstance().isUnlockedInstance(nodeId);
    }

    /** 便捷查询：隐藏事件概率加成 */
    public static double getHiddenEventChanceBonus() {
        return getInstance().getHiddenEventChanceBonusInstance();
    }

    /** 便捷查询：观察敏感度加成 */
    public static double getObservationSensitivityBonus() {
        return getInstance().getObservationSensitivityBonusInstance();
    }

    /** 便捷查询：事件标签匹配权重 */
    public static int getEventTagWeight(List<String> eventTags) {
        return getInstance().getEventTagWeightInstance(eventTags);
    }

    /** 节点状态三态模型 */
    public enum NodeState {
        LOCKED,     // 不可访问（未满足前置条件）
        UNLOCKED,   // 可访问但未激活
        ACTIVE      // 当前运行节点
    }

    private final Set<String> unlockedNodeIds = new HashSet<>();
    private String activeNodeId = null;
    
    // 运行时加成缓存（每次解锁/变化时重新计算）
    private double cachedSensitivityBonus = 0.0;
    private double cachedHiddenEventBonus = 0.0;
    private final Set<String> cachedEventTags = new HashSet<>();
    private boolean cachedSemanticConflict = false;

    /**
     * 解锁一个观察节点（由 NodeRuntimePipeline 调用）
     */
    public void unlockNode(String nodeId) {
        if (unlockedNodeIds.contains(nodeId)) {
            return; // 已解锁，不重复处理
        }
        
        ObservationNodeDefinition def = ObservationNodeDatabase.getDefinition(nodeId);
        if (def == null) {
            System.out.println("[BonusRegistry] WARN: no definition for nodeId=" + nodeId);
            return;
        }
        
        unlockedNodeIds.add(nodeId);
        System.out.println("[BonusRegistry] node unlocked: " + def.getTitle() + " (" + nodeId + ")");
        
        recalculateBonusesInternal();
    }

    /**
     * 清除已解锁节点（用于重置/新游戏）
     */
    public void clearAll() {
        unlockedNodeIds.clear();
        cachedSensitivityBonus = 0.0;
        cachedHiddenEventBonus = 0.0;
        cachedEventTags.clear();
        cachedSemanticConflict = false;
        System.out.println("[BonusRegistry] all bonuses cleared");
    }

    /**
     * 重新计算所有加成（从已解锁节点汇总）
     * 包级可见，仅允许 NodeRuntimePipeline 调用。
     */
    void recalculateBonusesInternal() {
        cachedSensitivityBonus = 0.0;
        cachedHiddenEventBonus = 0.0;
        cachedEventTags.clear();
        cachedSemanticConflict = false;
        
        for (String nodeId : unlockedNodeIds) {
            ObservationNodeDefinition def = ObservationNodeDatabase.getDefinition(nodeId);
            if (def == null) continue;
            
            // sensitivityBonus: 保留核心作用，不衰减
            cachedSensitivityBonus += def.getObservationSensitivityBonus();
            
            // hiddenEventChanceBonus: 衰减10%，防止节点解锁后隐藏事件过多
            cachedHiddenEventBonus += def.getHiddenEventChanceBonus() * 0.90;
            
            if (def.getRelatedEventTags() != null) {
                cachedEventTags.addAll(def.getRelatedEventTags());
            }
            
            if (def.isUnlockSemanticConflict()) {
                cachedSemanticConflict = true;
            }
        }
        
        System.out.println("[BonusRegistry] recalculated bonuses:");
        System.out.println("  sensitivity=" + cachedSensitivityBonus);
        System.out.println("  hiddenEvent=" + cachedHiddenEventBonus);
        System.out.println("  eventTags=" + cachedEventTags);
        System.out.println("  semanticConflict=" + cachedSemanticConflict);
    }

    // ==================== 对外查询接口 ====================

    /**
     * 实例方法：获取观察敏感度加成（被 CognitiveFocusManager 使用）
     */
    public double getObservationSensitivityBonusInstance() {
        return cachedSensitivityBonus;
    }

    /**
     * 实例方法：获取隐藏事件概率加成（被 EventEngine/EventPool 使用）
     */
    public double getHiddenEventChanceBonusInstance() {
        return cachedHiddenEventBonus;
    }

    /**
     * 实例方法：获取已激活的事件标签集合（被 CognitiveEventMatcher 使用）
     */
    public Set<String> getActiveEventTags() {
        return Collections.unmodifiableSet(cachedEventTags);
    }

    /**
     * 实例方法：检查某个事件标签是否被激活
     */
    public boolean isEventTagActive(String tag) {
        return cachedEventTags.contains(tag);
    }

    /**
     * 实例方法：获取事件标签匹配权重
     */
    public int getEventTagWeightInstance(List<String> eventTags) {
        if (eventTags == null || eventTags.isEmpty()) return 0;
        int weight = 0;
        for (String tag : eventTags) {
            if (cachedEventTags.contains(tag)) {
                weight++;
            }
        }
        return weight;
    }

    /**
     * 实例方法：检查是否允许语义冲突（被 RuleEngine 使用）
     */
    public boolean isSemanticConflictUnlockedInstance() {
        return cachedSemanticConflict;
    }

    /**
     * 实例方法：获取已解锁节点数量
     */
    public int getUnlockedCount() {
        return unlockedNodeIds.size();
    }

    /**
     * 实例方法：获取已解锁节点 ID 集合
     */
    public Set<String> getUnlockedNodeIds() {
        return Collections.unmodifiableSet(unlockedNodeIds);
    }

    /**
     * 实例方法：检查某个节点是否已解锁
     */
    public boolean isUnlockedInstance(String nodeId) {
        return unlockedNodeIds.contains(nodeId);
    }

    /**
     * 获取节点当前状态（LOCKED / UNLOCKED / ACTIVE）
     */
    public NodeState getNodeState(String nodeId) {
        if (nodeId.equals(activeNodeId)) {
            return NodeState.ACTIVE;
        }
        if (isUnlocked(nodeId)) {
            return NodeState.UNLOCKED;
        }
        return NodeState.LOCKED;
    }

    /**
     * 检查节点是否可访问（UNLOCKED 或 ACTIVE）
     */
    public boolean isAccessible(String nodeId) {
        NodeState state = getNodeState(nodeId);
        return state == NodeState.UNLOCKED || state == NodeState.ACTIVE;
    }

    /**
     * 设置当前活跃节点
     */
    public void setActiveNode(String nodeId) {
        activeNodeId = nodeId;
    }

    /**
     * 获取当前活跃节点
     */
    public String getActiveNode() {
        return activeNodeId;
    }

    /**
     * 检查节点的所有前置依赖是否已满足
     * 
     * 注意：prerequisites 由外部系统（GameEngine/ObservationTreeEngine）在节点解锁时执行判断。
     * 本方法仅作为查询辅助，实际的解锁逻辑由调用方负责。
     */
    public boolean arePrerequisitesMet(String nodeId) {
        if (isUnlocked(nodeId)) {
            return true;
        }
        return false;
    }
}
