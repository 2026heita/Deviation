package deviation.test;

import deviation.engine.EventEngine;
import deviation.engine.GameEngine;
import deviation.model.Event;
import deviation.model.Event.Category;
import deviation.model.Event.EventType;
import deviation.model.Student;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 第三批 F 回归测试：EventEngine 触发链 + FutureWeeks 生命周期。
 *
 * 全部使用 injected Random / 自定候选池，确定性触发，不依赖真实随机概率。
 */
public class EventLifecycleRegressionTest {

    public static void main(String[] args) {
        System.out.println("=== EventLifecycle 回归测试 ===\n");

        int passed = 0;
        int failed = 0;

        String[] testNames = {
            "Test 1: roll type == actual event type",
            "Test 2: 目标类型无 eligible 事件不跨池 fallback",
            "Test 3: 日志类型一致（lastEventType == event.type）",
            "Test 4: 一次性事件不会重复",
            "Test 5: delay=1 下一周才生效",
            "Test 6: delay=2 第三周前不执行（off-by-one）",
            "Test 7: future item 只执行一次",
            "Test 8: 一周只 advance 一次（处理全部 delay=1）",
            "Test 9: 查询/读取不推进 FutureWeeks",
            "Test 10: 即时效果不在 future maturity 重复",
            "Test 11: 两个 future item 不互相吞（A delay1 / B delay2）",
            "Test 12: Full Game Week 触发/推进不崩溃",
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
            case 1: testRollTypeEqualsActual(); return;
            case 2: testNoCrossPoolFallback(); return;
            case 3: testLogTypeConsistent(); return;
            case 4: testOnceOnlyNotRepeated(); return;
            case 5: testDelay1NextWeek(); return;
            case 6: testDelay2OffByOne(); return;
            case 7: testFutureRunsOnce(); return;
            case 8: testOneAdvanceProcessesAll(); return;
            case 9: testQueryDoesNotAdvance(); return;
            case 10: testImmediateNotRepeatedOnFuture(); return;
            case 11: testTwoFuturesOrder(); return;
            case 12: testFullGameWeekRuns(); return;
            default: throw new IllegalStateException("未知测试: " + testNo);
        }
    }

    /** 固定返回 v 的 nextDouble；roll=5 → NORMAL，roll=2 → IMPORTANT */
    private static Random constant(double v) {
        return new Random() {
            final double val = v;
            @Override public double nextDouble() { return val; }
            @Override public int nextInt(int bound) { return 0; }
        };
    }

    private static Event event(String id, EventType type) {
        return new Event(id, id, "desc", type, Category.ACADEMIC_PRESSURE);
    }

    /** roll NORMAL(v=0.05) → 只从 NORMAL 池抽，绝不能抽到 IMPORTANT */
    private static void testRollTypeEqualsActual() {
        List<Event> pool = new ArrayList<>();
        pool.add(event("normal_1", EventType.NORMAL));
        pool.add(event("important_1", EventType.IMPORTANT));

        EventEngine ee = new EventEngine(constant(0.05), pool);
        Event ev = ee.tryTriggerEvent();
        if (ev == null) {
            throw new AssertionError("应触发 NORMAL 事件");
        }
        if (ev.getType() != EventType.NORMAL || !ev.getId().equals("normal_1")) {
            throw new AssertionError("roll=NORMAL 却抽到实际类型=" + ev.getType() + " id=" + ev.getId()
                + "（roll type 必须 == actual event type）");
        }
    }

    /** roll IMPORTANT(v=0.02)，但 IMPORTANT 池为空，NORMAL 有事件 → 本次不触发 */
    private static void testNoCrossPoolFallback() {
        List<Event> pool = new ArrayList<>();
        pool.add(event("normal_1", EventType.NORMAL));

        EventEngine ee = new EventEngine(constant(0.02), pool);
        Event ev = ee.tryTriggerEvent();
        if (ev != null) {
            throw new AssertionError("IMPORTANT 无 eligible 事件时不应 fallback 到 NORMAL，实际触发=" + ev.getId());
        }
    }

    /** 触发后 lastEventType 必须 == event.getType() */
    private static void testLogTypeConsistent() {
        List<Event> pool = new ArrayList<>();
        pool.add(event("n1", EventType.NORMAL));

        EventEngine ee = new EventEngine(constant(0.05), pool);
        Event ev = ee.tryTriggerEvent();
        if (ev == null || ee.getLastEventType() != ev.getType()) {
            throw new AssertionError("日志 type 不一致：last=" + ee.getLastEventType() + ", actual=" + (ev != null ? ev.getType() : null));
        }
        if (ee.getLastEventId() == null || !ee.getLastEventId().equals(ev.getId())) {
            throw new AssertionError("日志 id 不一致");
        }
    }

    /** once-only 事件第一次触发后，后续同型 roll 不再成为候选 */
    private static void testOnceOnlyNotRepeated() {
        List<Event> pool = new ArrayList<>();
        Event once = event("once_1", EventType.NORMAL);
        once.setOnceOnly(true);
        pool.add(once);

        EventEngine ee = new EventEngine(constant(0.05), pool);
        Event first = ee.tryTriggerEvent();
        if (first == null) {
            throw new AssertionError("第一次应触发 once-only 事件");
        }
        Event second = ee.tryTriggerEvent();
        if (second != null) {
            throw new AssertionError("once-only 事件不应重复触发，仍抽到 " + second.getId());
        }
    }

    /** delay=1：当前周未执行，advance 一周后执行一次 */
    private static void testDelay1NextWeek() {
        EventEngine ee = new EventEngine(new Random(1), new ArrayList<>());
        Student target = new Student("T", true);
        double base = target.getConfidence();
        ee.scheduleFuture(1, EventEngine.FutureActionType.CONFIDENCE, 5.0, target);

        if (Math.abs(target.getConfidence() - base) > 1e-9) {
            throw new AssertionError("delay=1 当前周不应立即执行");
        }
        ee.advanceWeek();
        if (Math.abs(target.getConfidence() - (base + 5.0)) > 1e-9) {
            throw new AssertionError("delay=1 下一周应执行一次，实际 confidence=" + target.getConfidence());
        }
        if (ee.getPendingFutureCount() != 0) {
            throw new AssertionError("执行后 future 应移除");
        }
    }

    /** delay=2：第一周不执行，第二周执行 */
    private static void testDelay2OffByOne() {
        EventEngine ee = new EventEngine(new Random(2), new ArrayList<>());
        Student target = new Student("T", true);
        double base = target.getConfidence();
        ee.scheduleFuture(2, EventEngine.FutureActionType.CONFIDENCE, 5.0, target);

        ee.advanceWeek();
        if (Math.abs(target.getConfidence() - base) > 1e-9) {
            throw new AssertionError("delay=2 第一周不应执行，实际 confidence=" + target.getConfidence());
        }
        ee.advanceWeek();
        if (Math.abs(target.getConfidence() - (base + 5.0)) > 1e-9) {
            throw new AssertionError("delay=2 第二周应执行一次，实际 confidence=" + target.getConfidence());
        }
    }

    /** future maturity 后只执行一次 */
    private static void testFutureRunsOnce() {
        EventEngine ee = new EventEngine(new Random(3), new ArrayList<>());
        Student target = new Student("T", true);
        double base = target.getConfidence();
        ee.scheduleFuture(1, EventEngine.FutureActionType.CONFIDENCE, 5.0, target);
        ee.advanceWeek();
        if (Math.abs(target.getConfidence() - (base + 5.0)) > 1e-9) {
            throw new AssertionError("maturity 应执行一次");
        }
        for (int i = 0; i < 3; i++) {
            ee.advanceWeek();
        }
        if (Math.abs(target.getConfidence() - (base + 5.0)) > 1e-9) {
            throw new AssertionError("future 只应执行一次，实际 confidence=" + target.getConfidence());
        }
    }

    /** 一周只 advance 一次：一次调用处理全部 delay=1 future */
    private static void testOneAdvanceProcessesAll() {
        EventEngine ee = new EventEngine(new Random(4), new ArrayList<>());
        Student target = new Student("T", true);
        double base = target.getConfidence();
        ee.scheduleFuture(1, EventEngine.FutureActionType.CONFIDENCE, 2.0, target);
        ee.scheduleFuture(1, EventEngine.FutureActionType.CONFIDENCE, 3.0, target);

        ee.advanceWeek(); // 一次 advance
        if (Math.abs(target.getConfidence() - (base + 5.0)) > 1e-9) {
            throw new AssertionError("一次 advance 应同时成熟全部 delay=1，confidence=" + target.getConfidence());
        }
        if (ee.getPendingFutureCount() != 0) {
            throw new AssertionError("一次 advance 后 future 应清空");
        }
    }

    /** 查询/读取不推进时间 */
    private static void testQueryDoesNotAdvance() {
        EventEngine ee = new EventEngine(new Random(5), new ArrayList<>());
        Student target = new Student("T", true);
        double base = target.getConfidence();
        ee.scheduleFuture(2, EventEngine.FutureActionType.CONFIDENCE, 5.0, target);

        // 反复查询只读接口，不应推进
        for (int i = 0; i < 5; i++) {
            ee.getPendingFutureCount();
            ee.getBonusWeeksRemaining();
            ee.getEventsTriggered();
        }
        ee.advanceWeek(); // 第一次 real advance：delay=2 尚未成熟
        if (Math.abs(target.getConfidence() - base) > 1e-9) {
            throw new AssertionError("查询不应推进时间，第一次 advance 后 delay=2 不应执行");
        }
    }

    /** 即时效果只在 apply 时执行一次，future maturity 不重复即时部分 */
    private static void testImmediateNotRepeatedOnFuture() {
        Student s = new Student("P", true);
        s.setFatigue(0);
        s.setConfidence(0);

        EventEngine ee = new EventEngine(new Random(6), new ArrayList<>());
        Event.EventOption opt = new Event.EventOption("选").fatigue(1);
        ee.applyEventOption(s, opt);            // 即时 fatigue +1
        ee.scheduleFuture(1, EventEngine.FutureActionType.CONFIDENCE, 2.0, s); // 未来 confidence +2

        if (Math.abs(s.getFatigue() - 1) > 1e-9) {
            throw new AssertionError("即时 fatigue 应恰好 +1，实际=" + s.getFatigue());
        }
        ee.advanceWeek();
        if (Math.abs(s.getFatigue() - 1) > 1e-9) {
            throw new AssertionError("future maturity 不应再次增加 fatigue，实际=" + s.getFatigue());
        }
        if (Math.abs(s.getConfidence() - 2) > 1e-9) {
            throw new AssertionError("future 应以 confidence+2 生效，实际=" + s.getConfidence());
        }
    }

    /** 两个 future 不互相吞：A delay=1 先，B delay=2 后 */
    private static void testTwoFuturesOrder() {
        EventEngine ee = new EventEngine(new Random(7), new ArrayList<>());
        Student a = new Student("A", true);
        Student b = new Student("B", false);
        double baseA = a.getConfidence(), baseB = b.getConfidence();
        ee.scheduleFuture(1, EventEngine.FutureActionType.CONFIDENCE, 5.0, a);
        ee.scheduleFuture(2, EventEngine.FutureActionType.CONFIDENCE, 5.0, b);

        ee.advanceWeek();
        if (Math.abs(a.getConfidence() - (baseA + 5.0)) > 1e-9 || Math.abs(b.getConfidence() - baseB) > 1e-9) {
            throw new AssertionError("第1周应只执行 A：a=" + a.getConfidence() + ", b=" + b.getConfidence());
        }
        ee.advanceWeek();
        if (Math.abs(b.getConfidence() - (baseB + 5.0)) > 1e-9) {
            throw new AssertionError("第2周应执行 B，实际=" + b.getConfidence());
        }
        if (ee.getPendingFutureCount() != 0) {
            throw new AssertionError("全部成熟后 future 应清空");
        }
    }

    /** 真实 GameEngine 周推进 EventEngine 不崩溃 */
    private static void testFullGameWeekRuns() {
        GameEngine ge = new GameEngine();
        Student player = ge.getPlayer();
        double base = player.getConfidence();
        ge.getEventEngine().scheduleFuture(1, EventEngine.FutureActionType.CONFIDENCE, 5.0, player);
        ge.advance(0.0); // 触发 weekly advanceWeek

        if (Math.abs(player.getConfidence() - (base + 5.0)) > 1e-9) {
            throw new AssertionError("真实周推进应使 delay=1 future 成熟一次，confidence=" + player.getConfidence());
        }
        // 触发/查询不抛异常，future 队列合法
        ge.getEventEngine().tryTriggerEvent();
        if (ge.getEventEngine().getPendingFutureCount() < 0) {
            throw new AssertionError("future queue 非法");
        }
    }
}