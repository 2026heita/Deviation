package deviation.engine;

import deviation.action.ActionEvent;
import deviation.core.GameContext;
import deviation.model.UnifiedNode;
import deviation.model.snapshot.GameSnapshot;
import deviation.personality.SystemPersonality;
import deviation.rule.*;
import deviation.state.BaseState;
import deviation.state.SystemSemanticContext;
import deviation.ui.UIEventDispatcher;

import java.util.*;

public class RuleEngine {

    private final RuleRegistry registry = new RuleRegistry();
    private final List<RuleExecutionTrace> executionTraces = new ArrayList<>();
    private final List<ActionEvent> actionEventBuffer = new ArrayList<>();
    private final InfluenceAggregator aggregator = new InfluenceAggregator();
    private final SemanticMapper semanticMapper = new SemanticMapper();
    private final EventGenerator eventGenerator = new EventGenerator();
    private final StateEvolutionEngine stateEvolutionEngine;
    private UIEventDispatcher uiEventDispatcher;

    public RuleEngine() {
        // 创建默认的 BaseState 和 SystemPersonality
        BaseState initialState = new BaseState();
        SystemPersonality initialPersonality = new SystemPersonality();
        this.stateEvolutionEngine = new StateEvolutionEngine(initialState, initialPersonality);
    }

    public RuleEngine(BaseState baseState, SystemPersonality personality) {
        this.stateEvolutionEngine = new StateEvolutionEngine(baseState, personality);
    }

    public void registerRule(Rule rule) {
        registry.register(rule);
        System.out.println("[GameEngine] register rule: " + rule.getName());
    }

    public void execute(String phase, UnifiedNode node, GameContext context) {

        // 只清空旧 traces，不清空 actionEventBuffer：
        // 事件生命周期由 dispatcher / getAndClearActionEvents() 明确消费，execute 不吞噬未消费事件。
        executionTraces.clear();
        RuleContext ruleContext = new RuleContext();
        
        // 检查语义冲突是否允许（由 ObservationBonusRegistry 驱动）
        boolean semanticConflictAllowed = ObservationBonusRegistry.isSemanticConflictUnlocked();
        
        // NarrativeState 影响：解释重构状态放宽语义冲突，感知异常收紧
        double narrativeModifier = NarrativeState.getSemanticConflictModifier();
        ruleContext.setSemanticConflictModifier(narrativeModifier);
        
        // 最终判断：基础解锁 + 叙事偏移
        boolean finalAllowed = semanticConflictAllowed || narrativeModifier > 0.1;
        ruleContext.setSemanticConflictAllowed(finalAllowed);
        
        if (finalAllowed) {
            System.out.println("[RuleEngine] 语义冲突允许 (base=" + semanticConflictAllowed + ", narrativeModifier=" + String.format("%.2f", narrativeModifier) + ")");
        }
        
        List<Rule> rules = registry.getMatchedRules(node.getTreeType(), phase);

        // ===== 单向数据流：严格从上到下 =====
        
        // Step 1: 收集规则扰动（RuleInfluence 层）
        List<RuleInfluence> influences = collectRuleInfluences(node, context, ruleContext, rules);

        // Step 2: 状态演化（StateEvolutionEngine 层 - 唯一写入入口）
        // 交互不推进时间：只应用规则影响力，时间衰减由 onWeekPassed() 单独推进
        stateEvolutionEngine.applyInfluences(influences);

        // Step 3: 影响聚合（纯计算层）
        RuleDecisionResult decision = aggregator.aggregate(influences);

        // Step 4: 语义映射（只读解释层）
        BaseState currentState = stateEvolutionEngine.getBaseState();
        SystemSemanticContext semanticContext = semanticMapper.map(decision, currentState);

        // Step 5: 事件生成（纯表达层）
        List<ActionEvent> events = eventGenerator.generate(decision, semanticContext);

        // Step 6: UI 分发 / 缓冲
        // 有 dispatcher：立即 dispatch 本次事件（不重复入 buffer）
        // 无 dispatcher：进入 pending buffer，仅由 getAndClearActionEvents() 明确消费
        if (uiEventDispatcher != null) {
            if (!events.isEmpty()) {
                System.out.println("[RuleEngine] 分发 " + events.size() + " 个 UI 事件");
                uiEventDispatcher.dispatchAll(events);
            }
        } else {
            actionEventBuffer.addAll(events);
        }
    }

    /**
     * 每周推进一次 Rule 时间（自然衰减）。
     * 由 GameEngine 每周调用一次；玩家点击/UI 操作不消耗时间。
     */
    public void onWeekPassed() {
        stateEvolutionEngine.advanceTime();
    }

    /**
     * 收集规则影响力 - 纯扰动收集
     */
    private List<RuleInfluence> collectRuleInfluences(UnifiedNode node, GameContext context, 
                                                       RuleContext ruleContext, List<Rule> rules) {
        List<RuleInfluence> influences = new ArrayList<>();
        
        for (Rule rule : rules) {

            if (!rule.condition(node, context)) {
                continue;
            }

            // ===== 边界验证：检查规则是否允许执行 =====
            String sourceSystem = rule.getAllowedSource();
            String targetSystem = rule.getAllowedTarget();
            
            // 确定节点所在的系统
            String nodeSystem = node.getTreeType(); // observation, method, shadow
            
            // 验证边界
            boolean allowed = SystemBoundaryGuard.validateWrite(nodeSystem, targetSystem);
            
            if (!allowed) {
                context.addLog("[Rule] BLOCKED: " + rule.getName() + 
                             " (source=" + nodeSystem + ", target=" + targetSystem + ")");
                continue;
            }

            context.addLog("[Rule] 评估: " + rule.getName());

            // 执行前的快照
            RuleContext beforeSnapshot = new RuleContext(ruleContext);

            // 评估规则影响力
            RuleInfluence influence = rule.evaluate(node, context, ruleContext);
            influences.add(influence);

            ruleContext.log(rule.getName());

            // 计算 diff
            Map<String, Object> diff = computeDiff(beforeSnapshot, ruleContext);

            // 创建并保存 trace（记录规则影响力）
            RuleExecutionTrace trace = new RuleExecutionTrace();
            trace.setRuleName(rule.getName());
            trace.setInputContextSnapshot(beforeSnapshot);
            trace.setInfluence(influence);
            trace.setStoppedExecution(false);
            trace.setContextDiff(diff);
            executionTraces.add(trace);
        }
        
        return influences;
    }

    public void setUIEventDispatcher(UIEventDispatcher dispatcher) {
        this.uiEventDispatcher = dispatcher;
    }

    public StateEvolutionEngine getStateEvolutionEngine() {
        return stateEvolutionEngine;
    }

    // ===== Snapshot：BaseState 导出/导入（gameplay-authoritative） =====

    public GameSnapshot.RuleStateSnapshot exportRuleState() {
        BaseState bs = stateEvolutionEngine.getBaseState();
        return new GameSnapshot.RuleStateSnapshot(
            bs.getConfidence(), bs.getFatigue(), bs.getEmotion(), bs.getRisk());
    }

    public void importRuleState(GameSnapshot.RuleStateSnapshot s) {
        if (s == null) return;
        BaseState bs = stateEvolutionEngine.getBaseState();
        bs.setConfidence(s.getConfidence());
        bs.setFatigue(s.getFatigue());
        bs.setEmotion(s.getEmotion());
        bs.setRisk(s.getRisk());
    }

    // 计算 context diff
    private Map<String, Object> computeDiff(RuleContext before, RuleContext after) {
        Map<String, Object> diff = new HashMap<>();

        // 对比 tempData
        Map<String, Object> beforeTemp = before.getTempData();
        Map<String, Object> afterTemp = after.getTempData();
        
        for (Map.Entry<String, Object> entry : afterTemp.entrySet()) {
            Object beforeValue = beforeTemp.get(entry.getKey());
            if (!Objects.equals(beforeValue, entry.getValue())) {
                diff.put("tempData." + entry.getKey(),
                        (beforeValue == null ? "null" : beforeValue) + " -> " + entry.getValue());
            }
        }

        for (String key : beforeTemp.keySet()) {
            if (!afterTemp.containsKey(key)) {
                diff.put("tempData." + key + " (deleted)", beforeTemp.get(key));
            }
        }

        // 对比 flags
        Set<String> beforeFlags = before.getFlags();
        Set<String> afterFlags = after.getFlags();
        
        for (String flag : afterFlags) {
            if (!beforeFlags.contains(flag)) {
                diff.put("flags.added", flag);
            }
        }

        for (String flag : beforeFlags) {
            if (!afterFlags.contains(flag)) {
                diff.put("flags.removed", flag);
            }
        }

        // 对比 blockedRules
        Set<String> beforeBlocked = before.getBlockedRules();
        Set<String> afterBlocked = after.getBlockedRules();
        
        for (String ruleName : afterBlocked) {
            if (!beforeBlocked.contains(ruleName)) {
                diff.put("blockedRules.added", ruleName);
            }
        }

        for (String ruleName : beforeBlocked) {
            if (!afterBlocked.contains(ruleName)) {
                diff.put("blockedRules.removed", ruleName);
            }
        }

        return diff;
    }

    // 获取执行 traces
    public List<RuleExecutionTrace> getExecutionTraces() {
        return new ArrayList<>(executionTraces);
    }

    // 打印执行追踪
    public void printExecutionTrace() {
        System.out.println("\n=== Rule Execution Trace ===");
        for (RuleExecutionTrace trace : executionTraces) {
            System.out.println("\nRule: " + trace.getRuleName());
            
            if (trace.getInfluence() != null) {
                System.out.println("Confidence Delta: " + trace.getInfluence().getConfidenceDelta());
                System.out.println("Risk Delta: " + trace.getInfluence().getRiskDelta());
                System.out.println("Block Action: " + trace.getInfluence().isBlockAction());
            }
            
            Map<String, Object> diff = trace.getContextDiff();
            if (diff != null && !diff.isEmpty()) {
                System.out.println("Diff:");
                for (Map.Entry<String, Object> entry : diff.entrySet()) {
                    System.out.println("  " + entry.getKey() + " changed: " + entry.getValue());
                }
            }
            
            System.out.println("Timestamp: " + trace.getTimestamp());
        }
        System.out.println("=== End of Trace ===\n");
    }

    // === 事件消费接口（UI桥接） ===
    public List<ActionEvent> getActionEvents() {
        return new ArrayList<>(actionEventBuffer);
    }

    public void clearActionEvents() {
        actionEventBuffer.clear();
    }

    public List<ActionEvent> getAndClearActionEvents() {
        List<ActionEvent> result = new ArrayList<>(actionEventBuffer);
        actionEventBuffer.clear();
        return result;
    }
}
