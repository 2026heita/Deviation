package deviation.engine;

import deviation.model.Event;
import deviation.model.Event.EventOption;
import deviation.model.Event.EventType;
import deviation.model.Identity;
import deviation.model.Student;
import deviation.model.Subject;
import deviation.model.snapshot.GameSnapshot;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * EventEngine：正式随机事件引擎（instance 状态，避免跨 GameState session 泄漏）。
 *
 * 触发链（一次随机决定真实候选集合，roll type == actual event type）：
 *   roll EventType
 *   → 该 EventType 的事件池
 *   → 过滤 once-only 已触发 / 不满足条件
 *   → eligible 为空则本次不触发（不做跨池 fallback）
 *   → 从 eligible 中选一个
 *
 * FutureWeeks：
 *   - 持续 N 周的效果（futureEfficiencyBonus 计数）—— 由 applyEventOption 设置
 *   - 延迟一次性动作（scheduled future）—— 由 scheduleFuture() 添加
 *   两者的时间推进统一由 advanceWeek() 前进一次（由 GameEngine.advance 每周调用一次）。
 *
 * 日志一致性：lastEventId / lastEventType 来自最终触发的事件。
 */
public class EventEngine {

    private final Random random;
    private final List<Event> eventPool;             // 候选池（实例快照，避免 static 可变）
    private final Set<String> triggeredOnce = new HashSet<>();
    private final List<ScheduledFuture> pendingFutures = new ArrayList<>();

    private int futureBonusWeeksRemaining;
    private double futureEfficiencyBonus;
    private int eventsTriggered;
    private int weeksSinceLastEvent;
    private int weekCounter;                          // 推进不计周：advanceWeek 才 +1

    // 最近触发记录（日志来源，必须来自最终触发事件）
    private String lastEventId;
    private EventType lastEventType;
    private int lastEventWeek;

    public EventEngine() {
        this(new Random(), EventPool.getAllEvents());
    }

    /** 测试/确定性注入口：注入 Random，候选池沿用正式目录 */
    public EventEngine(Random random) {
        this(random, EventPool.getAllEvents());
    }

    /** 测试注入口：注入 Random + 自定候选池 */
    public EventEngine(Random random, List<Event> eventPool) {
        this.random = random != null ? random : new Random();
        this.eventPool = new ArrayList<>(eventPool != null ? eventPool : List.of());
    }

    public Event tryTriggerEvent() {
        weeksSinceLastEvent++;

        boolean forceTrigger = (weeksSinceLastEvent >= 3)
            || (eventsTriggered < 5 && weeksSinceLastEvent >= 2);

        EventType rolled = forceTrigger ? EventType.NORMAL : rollType();
        if (rolled == null) {
            if (tryTriggerHiddenEvent()) {
                eventsTriggered++;
                weeksSinceLastEvent = 0;
                Event hidden = new Event(
                    "hidden_event_triggered",
                    "隐藏事件感知",
                    "你的观察敏感度提升，感知到了平时忽略的细微变化。",
                    EventType.NORMAL,
                    Event.Category.ENVIRONMENTAL);
                recordTrigger(hidden);
                return hidden;
            }
            return null;
        }

        // typed candidates：该 EventType 下、未触发过的 once-only 事件
        List<Event> eligible = new ArrayList<>();
        for (Event e : eventPool) {
            if (e.getType() != rolled) continue;
            if (e.isOnceOnly() && triggeredOnce.contains(e.getId())) continue;
            eligible.add(e);
        }
        if (eligible.isEmpty()) {
            return null; // 该类型无 eligible 事件 → 本次不触发，不跨池 fallback
        }

        Event chosen = eligible.get(random.nextInt(eligible.size()));
        if (chosen.isOnceOnly()) {
            triggeredOnce.add(chosen.getId());
        }
        eventsTriggered++;
        weeksSinceLastEvent = 0;
        recordTrigger(chosen);
        return chosen;
    }

    /** roll 事件类型（阈值与旧版 EventPool.rollEventType 一致，改用 instance Random） */
    private EventType rollType() {
        double roll = random.nextDouble() * 100;
        double structuralThreshold = 0.85;
        double importantThreshold = 3.4;
        double normalThreshold = 11.9;

        if (NarrativeState.isActive()) {
            structuralThreshold += NarrativeState.getEventWeightModifier("STRUCTURAL") * 100;
            importantThreshold += NarrativeState.getEventWeightModifier("IMPORTANT") * 100;
            normalThreshold += NarrativeState.getEventWeightModifier("NORMAL") * 100;
        }

        if (roll < structuralThreshold) return EventType.STRUCTURAL;
        if (roll < importantThreshold) return EventType.IMPORTANT;
        if (roll < normalThreshold) return EventType.NORMAL;
        return null;
    }

    private void recordTrigger(Event event) {
        this.lastEventId = event.getId();
        this.lastEventType = event.getType();
        this.lastEventWeek = weekCounter;
    }

    /** 隐藏事件（受 ObservationBonusRegistry + NarrativeState 影响） */
    private boolean tryTriggerHiddenEvent() {
        double bonus = ObservationBonusRegistry.getHiddenEventChanceBonus();
        bonus += NarrativeState.getEventWeightModifier("HIDDEN");
        if (bonus <= 0) return false;
        double roll = random.nextDouble();
        return roll < bonus;
    }

    public void applyEventOption(Student student, EventOption option) {
        if (student == null || option == null) return;

        Identity identity = student.getIdentity();
        student.addFatigue(option.getFinalFatigueChange(identity));
        student.addEmotion(option.getFinalEmotionChange(identity));
        student.addConfidence(option.getConfidenceChange());
        student.addSelfConsistency(option.getSelfConsistencyChange());

        if (option.getTargetSubject() != null && option.getMasteryBonus() != 0) {
            student.getSubjectState(option.getTargetSubject()).addMastery(option.getMasteryBonus());
        }

        if (option.getFutureWeeksImpact() > 0 && option.getFinalEfficiencyBonus(identity) != 0) {
            this.futureBonusWeeksRemaining = option.getFutureWeeksImpact();
            this.futureEfficiencyBonus = option.getFinalEfficiencyBonus(identity);
        }
    }

    /**
     * @deprecated 非持久化 future 已禁止在生产使用。请改用 DTO 版 scheduleFuture(delay, FutureActionType, value, target)。
     */
    @Deprecated
    public void scheduleFuture(int delayWeeks, Runnable action) {
        throw new UnsupportedOperationException(
            "Non-persistable future actions (Runnable) are not supported in production; use scheduleFuture(delay, FutureActionType, value, Student)");
    }

    /** DTO 版本：可持久化。delayWeeks=1 → 下一个完整游戏周生效；成熟时对 target 施加类型化效果 */
    public void scheduleFuture(int delayWeeks, FutureActionType type, double value, Student target) {
        pendingFutures.add(new ScheduledFuture(delayWeeks, type, value, target));
    }

    /**
     * 周推进：只能由 GameEngine.advance 每周调用一次。
     * 1) 消耗持续型效率加成；2) 成熟的延迟动作执行一次并移除。
     */
    public void advanceWeek() {
        weekCounter++;

        if (futureBonusWeeksRemaining > 0) {
            futureBonusWeeksRemaining--;
            if (futureBonusWeeksRemaining <= 0) {
                futureEfficiencyBonus = 0;
            }
        }

        // 两阶段：挑出成熟的，先移除再执行，避免并发修改
        List<ScheduledFuture> matured = new ArrayList<>();
        for (ScheduledFuture future : new ArrayList<>(pendingFutures)) {
            future.remainingWeeks--;
            if (future.remainingWeeks <= 0) {
                matured.add(future);
            }
        }
        pendingFutures.removeAll(matured);
        for (ScheduledFuture future : matured) {
            future.execute();
        }
    }

    public double getCurrentWeekEfficiencyBonus() {
        return futureBonusWeeksRemaining > 0 ? futureEfficiencyBonus : 0.0;
    }

    public boolean hasActiveBonus() {
        return futureBonusWeeksRemaining > 0 && futureEfficiencyBonus != 0;
    }

    public int getBonusWeeksRemaining() { return futureBonusWeeksRemaining; }

    public int getEventsTriggered() { return eventsTriggered; }
    public int getWeeksSinceLastEvent() { return weeksSinceLastEvent; }

    // ===== Future 查询（只读，不推进时间） =====
    public int getPendingFutureCount() { return pendingFutures.size(); }
    public String getLastEventId() { return lastEventId; }
    public EventType getLastEventType() { return lastEventType; }
    public int getLastEventWeek() { return lastEventWeek; }

    /** 重置会话状态（测试 / 新 GameState 复用） */
    public void reset() {
        triggeredOnce.clear();
        pendingFutures.clear();
        futureBonusWeeksRemaining = 0;
        futureEfficiencyBonus = 0;
        eventsTriggered = 0;
        weeksSinceLastEvent = 0;
        weekCounter = 0;
        lastEventId = null;
        lastEventType = null;
        lastEventWeek = 0;
    }

    /**
     * 可持久化的未来动作类型（只覆盖当前真实存在的 action）。
     * 生产路径只允许 DTO 未来动作 —— 全部可被 EventStateSnapshot 序列化。
     */
    public enum FutureActionType {
        CONFIDENCE, FATIGUE, EMOTION
    }

    // ==================== Snapshot 导出/导入 ====================

    /**
     * 导出 Event 会话状态（triggeredOnce / 持续加成 / DTO scheduled futures）。
     * 不变量：生产已移除 Runnable future（scheduleFuture(int,Runnable) 直接抛异常），
     * 因此这里不存在不可持久化的 future —— 不会静默 skip authoritative 状态。
     */
    public GameSnapshot.EventStateSnapshot exportState(List<Student> studentsInOrder) {
        List<GameSnapshot.ScheduledEventActionSnapshot> scheduled = new ArrayList<>();
        for (ScheduledFuture f : pendingFutures) {
            int targetIndex = -1;
            if (f.target != null) {
                targetIndex = studentsInOrder.indexOf(f.target);
            }
            scheduled.add(new GameSnapshot.ScheduledEventActionSnapshot(
                f.type.name(), f.value, targetIndex, f.remainingWeeks));
        }
        return new GameSnapshot.EventStateSnapshot(
            new ArrayList<>(triggeredOnce),
            futureBonusWeeksRemaining,
            futureEfficiencyBonus,
            scheduled);
    }

    /** 导入 Event 会话状态（重建 triggeredOnce / 持续加成 / DTO scheduled futures）。 */
    public void importState(GameSnapshot.EventStateSnapshot snapshot, List<Student> studentsInOrder) {
        this.triggeredOnce.clear();
        this.triggeredOnce.addAll(snapshot.getTriggeredOnceEventIds());
        this.futureBonusWeeksRemaining = snapshot.getFutureBonusWeeksRemaining();
        this.futureEfficiencyBonus = snapshot.getFutureEfficiencyBonus();

        this.pendingFutures.clear();
        for (GameSnapshot.ScheduledEventActionSnapshot s : snapshot.getScheduled()) {
            Student target = (s.getTargetStudentIndex() >= 0
                && s.getTargetStudentIndex() < studentsInOrder.size())
                ? studentsInOrder.get(s.getTargetStudentIndex()) : null;
            this.pendingFutures.add(new ScheduledFuture(
                s.getRemainingWeeks(),
                EventEngine.FutureActionType.valueOf(s.getActionType()),
                s.getValue(),
                target));
        }
    }

    private static final class ScheduledFuture {
        int remainingWeeks;
        final FutureActionType type;
        final double value;
        final Student target;

        ScheduledFuture(int remainingWeeks, FutureActionType type, double value, Student target) {
            this.remainingWeeks = Math.max(0, remainingWeeks);
            this.type = type;
            this.value = value;
            this.target = target;
        }

        void execute() {
            if (type == null || target == null) return;
            switch (type) {
                case CONFIDENCE: target.addConfidence(value); break;
                case FATIGUE:    target.addFatigue(value);    break;
                case EMOTION:    target.addEmotion(value);    break;
            }
        }
    }
}