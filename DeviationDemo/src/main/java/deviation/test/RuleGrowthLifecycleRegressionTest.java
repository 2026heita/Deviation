package deviation.test;

import deviation.action.ActionEvent;
import deviation.core.GameContext;
import deviation.engine.*;
import deviation.model.*;
import deviation.rule.*;
import deviation.rule.impl.*;
import deviation.state.BaseState;
import deviation.ui.UIEventDispatcher;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 第三批 D 回归测试：Legacy GrowthTree 解耦 + RuleEngine 时间生命周期 + 规则修正。
 *
 * 覆盖 GameEngine 正式周执行（真实 advance）与 RuleEngine/StateEvolution 的确定性语义。
 */
public class RuleGrowthLifecycleRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== RuleGrowthLifecycle 回归测试 ===\n");

        int passed = 0;
        int failed = 0;

        String[] testNames = {
            "Test 1: NPC 不生成假 growthNodeId(G_GLPY)",
            "Test 2: production weekly flow 不修改 legacy GrowthTree",
            "Test 3: DefaultNodeAction 解锁不推进 week",
            "Test 4: 交互(right click) 不 consume time",
            "Test 5: onWeekPassed 只 decay 一次",
            "Test 6: GameEngine 一周只推进一次 Rule 时间",
            "Test 7: 首次 complete 不触发 RepeatClickRule；再次 right_click 才触发",
            "Test 8: priority 不造成 50 倍 amplification（priority/priorityWeight 分离）",
            "Test 9: ActionEvent 无 dispatcher 不丢事件（execute 不吞已缓冲事件）",
            "Test 10: 有 dispatcher 不重复发送（dispatch 一次、不进 buffer）",
            "Test 11: GameEngine 真实消费 Rule 事件（不空处理再清空）",
        };

        for (int i = 0; i < testNames.length; i++) {
            int testNo = i + 1;
            try {
                invoke(testNo);
                System.out.println("✓ " + testNames[i] + " PASS");
                passed++;
            } catch (AssertionError e) {
                System.out.println("✗ " + testNames[i] + " FAIL: " + e.getMessage());
                e.printStackTrace();
                failed++;
            } catch (Exception e) {
                System.out.println("✗ " + testNames[i] + " ERROR: " + e.getMessage());
                e.printStackTrace();
                failed++;
            }
        }

        System.out.println("\n=== 测试结果 ===");
        System.out.println("通过: " + passed);
        System.out.println("失败: " + failed);
        System.out.println("总计: " + (passed + failed));

        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void invoke(int testNo) {
        switch (testNo) {
            case 1: testNpcNoFakeGrowthNode(); return;
            case 2: testWeeklyFlowDoesNotTouchLegacyGrowthTree(); return;
            case 3: testUnlockDoesNotAdvanceWeek(); return;
            case 4: testRightClickDoesNotDecay(); return;
            case 5: testOnWeekPassedDecaysOnce(); return;
            case 6: testGameEngineDecaysRuleTimeOncePerWeek(); return;
            case 7: testRepeatClickOnlyOnRightClick(); return;
            case 8: testPriorityNotAmplified(); return;
            case 9: testActionEventNoDispatcherNotLost(); return;
            case 10: testActionEventWithDispatcherNotResent(); return;
            case 11: testGameEngineConsumesRuleEvents(); return;
            default: throw new IllegalStateException("未知测试: " + testNo);
        }
    }

    private static GameEngine newEngine() {
        return new GameEngine();
    }

    private static UnifiedNode methodNode(String id) {
        return new UnifiedNode(id, id, 1, "method");
    }

    /** Test 1: NpcEngine 生成 plan 不再包含假 growthNodeId */
    private static void testNpcNoFakeGrowthNode() {
        Student npc = new Student("npc01", false, NpcProfile.SLACKER_SWING);
        WeeklyPlan plan = NpcEngine.generateNpcPlan(npc, 1);
        if (plan.getGrowthNodeId() != null) {
            throw new AssertionError("NPC 计划不应生成假 growthNodeId，实际=" + plan.getGrowthNodeId());
        }
    }

    /** Test 2: 正式周执行不改写 legacy GrowthTree */
    private static void testWeeklyFlowDoesNotTouchLegacyGrowthTree() {
        GameEngine ge = newEngine();
        Map<String, Integer> before = snapshotProgress(ge.getGrowthTreeEngine().getAllNodes());
        ge.processCurrentWeek();
        Map<String, Integer> after = snapshotProgress(ge.getGrowthTreeEngine().getAllNodes());
        if (!before.equals(after)) {
            throw new AssertionError("正式周执行不应修改 legacy GrowthTree 节点进度");
        }
    }

    private static Map<String, Integer> snapshotProgress(Map<String, GrowthNode> nodes) {
        Map<String, Integer> m = new HashMap<>();
        for (Map.Entry<String, GrowthNode> e : nodes.entrySet()) {
            m.put(e.getKey(), e.getValue().getProgressWeeks());
        }
        return m;
    }

    /** Test 3: 解锁节点不推进 currentWeek */
    private static void testUnlockDoesNotAdvanceWeek() {
        GameEngine ge = newEngine();
        int before = ge.getCurrentWeek();
        UnifiedNode node = methodNode("unlock1");
        node.setAction(new DefaultNodeAction());
        node.setUnlocked(true, ge.getGameContext()); // 触发 onUnlock
        int after = ge.getCurrentWeek();
        if (after != before) {
            throw new AssertionError("解锁节点不应推进 week：" + before + " -> " + after);
        }
    }

    /** Test 4: 玩家交互（right click）不消耗时间（不 decay） */
    private static void testRightClickDoesNotDecay() {
        RuleEngine re = new RuleEngine();
        re.registerRule(new RepeatClickRule());
        GameEngine ge = newEngine();
        UnifiedNode node = methodNode("rc1");
        node.setCompleted(true);

        BaseState bs = re.getStateEvolutionEngine().getBaseState();
        double fatBefore = bs.getFatigue();
        re.execute("right_click", node, ge.getGameContext());
        double fatAfter = bs.getFatigue();
        double delta = fatAfter - fatBefore;
        // RepeatClick block 增加 0.2 疲劳；不应伴随 0.05 时间衰减
        if (Math.abs(delta - 0.2) > 1e-6) {
            throw new AssertionError("交互不应伴随时间衰减：fatigue 变化=" + delta + "（期望 0.2 仅 block 影响）");
        }
    }

    /** Test 5: onWeekPassed 只 decay 一次 */
    private static void testOnWeekPassedDecaysOnce() {
        RuleEngine re = new RuleEngine();
        BaseState bs = re.getStateEvolutionEngine().getBaseState();
        double fat0 = bs.getFatigue();
        re.onWeekPassed();
        double fat1 = bs.getFatigue();
        if (Math.abs((fat1 - fat0) - 0.05) > 1e-9) {
            throw new AssertionError("onWeekPassed 应只衰减一次(+0.05)，实际=" + (fat1 - fat0));
        }
    }

    /** Test 6: GameEngine 一周只推进一次 Rule 时间 */
    private static void testGameEngineDecaysRuleTimeOncePerWeek() {
        GameEngine ge = newEngine();
        BaseState bs = ge.getRuleEngine().getStateEvolutionEngine().getBaseState();
        double fat0 = bs.getFatigue();
        ge.processCurrentWeek();
        double fat1 = bs.getFatigue();
        if (Math.abs((fat1 - fat0) - 0.05) > 1e-9) {
            throw new AssertionError("GameEngine 一周应只推进一次 Rule 时间(+0.05)，实际=" + (fat1 - fat0));
        }
    }

    /** Test 7: 首次 complete 不触发 RepeatClick；再次 right_click 才触发 */
    private static void testRepeatClickOnlyOnRightClick() {
        RuleEngine re = new RuleEngine();
        re.registerRule(new RepeatClickRule());
        re.registerRule(new DefaultBonusRule());
        GameEngine ge = newEngine();
        BaseState bs = re.getStateEvolutionEngine().getBaseState();

        // 首次 complete（节点本未完成）
        UnifiedNode node = methodNode("rcN");
        double conf0 = bs.getConfidence();
        double fat0 = bs.getFatigue();
        re.execute("complete", node, ge.getGameContext());
        double conf1 = bs.getConfidence();
        double fat1 = bs.getFatigue();
        if (conf1 <= conf0) {
            throw new AssertionError("首次 complete 应获得默认奖励（confidence 上升）");
        }
        if (fat1 != fat0) {
            throw new AssertionError("首次 complete 不应触发 RepeatClickRule 阻断（fatigue 不应上升）");
        }

        // 节点已完成后再 right_click
        node.setCompleted(true);
        double fat2 = bs.getFatigue();
        re.execute("right_click", node, ge.getGameContext());
        if (bs.getFatigue() <= fat2) {
            throw new AssertionError("再次 right_click 应触发 RepeatClickRule 阻断（fatigue 上升）");
        }
    }

    /** Test 8: priority/priorityWeight 分离，不 50 倍放大 */
    private static void testPriorityNotAmplified() {
        Week5EventRule rule = new Week5EventRule();
        GameEngine ge = newEngine();
        UnifiedNode node = methodNode("prio1");
        RuleInfluence inf = rule.evaluate(node, ge.getGameContext(), new RuleContext());

        if (rule.getPriority() != 50) {
            throw new AssertionError("priority 应保留排序语义=50");
        }
        if (Math.abs(inf.getPriorityWeight() - 1.0) > 1e-9) {
            throw new AssertionError("priorityWeight 应与 priority 分离（默认 1.0），实际=" + inf.getPriorityWeight());
        }
        if (inf.getConfidenceDelta() != 5.0) {
            throw new AssertionError("confidenceDelta 应=5.0");
        }
        double finalConfidence = new InfluenceAggregator()
            .aggregate(List.of(inf)).getFinalConfidence();
        if (Math.abs(finalConfidence - 5.0) > 1e-9) {
            throw new AssertionError("5 × priorityWeight=1.0 应为 5（而非 50 倍→250），实际=" + finalConfidence);
        }
    }

    /** Test 9: 无 dispatcher 时 execute 不吞掉已缓冲事件 */
    private static void testActionEventNoDispatcherNotLost() {
        RuleEngine re = new RuleEngine(); // 无 dispatcher
        re.registerRule(new DefaultBonusRule());
        GameEngine ge = newEngine();

        re.execute("complete", methodNode("eA"), ge.getGameContext());
        int pendingA = re.getActionEvents().size();
        re.execute("complete", methodNode("eB"), ge.getGameContext());
        int pendingAfterB = re.getActionEvents().size();

        if (pendingA <= 0) {
            throw new AssertionError("execute 应产生可消费事件");
        }
        if (pendingAfterB <= pendingA) {
            throw new AssertionError("execute B 不应清除 A 尚未消费的事件（A=" + pendingA + ", 执行B后=" + pendingAfterB + "）");
        }
    }

    /** Test 10: 有 dispatcher 时只 dispatch 一次，不进 buffer */
    private static void testActionEventWithDispatcherNotResent() {
        RuleEngine re = new RuleEngine();
        re.registerRule(new DefaultBonusRule());
        GameEngine ge = newEngine();
        CountingDispatcher spy = new CountingDispatcher();
        re.setUIEventDispatcher(spy);

        re.execute("complete", methodNode("eC"), ge.getGameContext());

        if (spy.count <= 0) {
            throw new AssertionError("有 dispatcher 应即时 dispatch 事件");
        }
        if (!re.getActionEvents().isEmpty()) {
            throw new AssertionError("已 dispatch 的事件不应再入 buffer（重复）");
        }
        if (!re.getAndClearActionEvents().isEmpty()) {
            throw new AssertionError("buffer 应无残留（不重复）");
        }
    }

    /** Test 11: GameEngine 真实消费 Rule 事件（记录日志），而非空处理再清空 */
    private static void testGameEngineConsumesRuleEvents() {
        GameEngine ge = newEngine();
        // 显式走"无 dispatcher → pending buffer"路径，验证 GameEngine 每周消费并记录
        ge.getRuleEngine().setUIEventDispatcher(null);
        ge.getRuleEngine().registerRule(new DefaultBonusRule());

        // 制造 pending 事件
        ge.getRuleEngine().execute("complete", methodNode("gE"), ge.getGameContext());
        if (ge.getRuleEngine().getActionEvents().isEmpty()) {
            throw new AssertionError("应预先制造 pending 事件");
        }

        ge.processCurrentWeek();

        if (!ge.getRuleEngine().getActionEvents().isEmpty()) {
            throw new AssertionError("GameEngine 应消费 pending 事件，buffer 应清空");
        }
        boolean logged = ge.getGameState().getGameLogs().stream()
            .anyMatch(log -> log.contains("[RuleEvent]"));
        if (!logged) {
            throw new AssertionError("GameEngine 应真实消费并记录 RuleEvent（而非空处理清空）");
        }
    }

    /** 用于 Test 10 的计数 dispatcher（dispatch = dispatchAll 的原子单位） */
    static class CountingDispatcher extends UIEventDispatcher {
        int count = 0;
        @Override
        public void dispatch(ActionEvent event) {
            count++;
            super.dispatch(event);
        }
    }
}