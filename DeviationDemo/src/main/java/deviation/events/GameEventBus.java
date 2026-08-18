package deviation.events;

import deviation.model.GameState;
import deviation.ui.EventSource;
import deviation.ui.EventTrace;
import deviation.ui.EventTrace.Entry;
import deviation.engine.GameLogger;
import deviation.events.branch.SnapshotBranch;
import deviation.events.branch.ValidateBranch;
import deviation.events.branch.TagBranch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 轻量事件协调器。
 *
 * 架构约束：
 * - 不再执行逻辑，只编排三层：StatePipeline + 独立副作用分支
 * - 保留 listener 注册/通知功能（兼容 UI 事件）
 *
 * 最终结构：
 *   UI (emit only) → StatePipeline.transition(PURE)
 *   → SnapshotBranch (独立持久化)
 *   → ValidateBranch (独立校验)
 *   → TagBranch (独立标记)
 *   → EventBus.emit(UI_RENDER)
 */
public class GameEventBus {

    private final GameState state;
    private final StatePipeline pipeline;
    private final SnapshotBranch snapshotBranch;
    private final ValidateBranch validateBranch;
    private final TagBranch tagBranch;
    private final Map<GameEvent, List<Consumer<Map<String, Object>>>> listeners;

    public GameEventBus(StatePipeline pipeline, GameState state) {
        this.state = state;
        this.pipeline = pipeline;
        this.snapshotBranch = new SnapshotBranch();
        this.validateBranch = new ValidateBranch();
        this.tagBranch = new TagBranch();
        this.listeners = new HashMap<>();
    }

    /**
     * 核心调度方法：事件 → pipeline.transition → 独立副作用分支 → emit(UI_RENDER)
     *
     * 三条分支独立执行，无耦合：
     *   1. SnapshotBranch — 纯持久化，不关心 validate
     *   2. ValidateBranch — 纯规则判断，不修改 state
     *   3. TagBranch — 纯标记衍生，基于 validate 结果
     */
    public void dispatch(GameEvent event, Map<String, Object> payload) {
        dispatch(event, payload, EventSource.SYSTEM);
    }

    /**
     * 带事件来源的调度（Phase H）。
     */
    public void dispatch(GameEvent event, Map<String, Object> payload, EventSource source) {
        int weekBefore = state.getCurrentWeek();
        Entry trace = EventTrace.record(event.name(), source, weekBefore);

        logEvent(event, payload);

            // 1. 通知监听器（pre-transition hook）
            notifyListeners(event, payload);

            // 2. 先快照：冻结 transition 前的原始 state（绝对历史记录）
            snapshotBranch.execute(state);

            // 3. 纯状态转移
            pipeline.transition(event, payload);

            // 4. 校验新状态（不允许修改 state）
            StateStatus status = validateBranch.execute(state);

            // 5. 衍生标记（纯衍生，不影响 state）
            tagBranch.execute(status, state);

            int weekAfter = state.getCurrentWeek();
            EventTrace.setResult(trace, weekAfter);

            GameLogger.log(GameLogger.Layer.ENGINE, GameLogger.Event.ADVANCE,
                "week", weekBefore + "→" + weekAfter,
                "ttCount", state.getAllTimetables().size(),
                "snapshots", state.getSnapshotHistory().size());

            // 6. 触发 UI 渲染事件（保留原始 payload 上下文）
            Map<String, Object> renderPayload = buildRenderPayload(event, payload, status);
            emit(GameEvent.UI_RENDER, renderPayload);
    }

    /**
     * 注册事件监听器（UI 事件用）
     */
    public void on(GameEvent event, Consumer<Map<String, Object>> listener) {
        listeners.computeIfAbsent(event, k -> new ArrayList<>()).add(listener);
    }

    /**
     * 构建 UI_RENDER 的 payload：复制原始事件 payload 中的上下文字段，
     * 并附加 triggerEvent 和 stateStatus。
     * 这样未来新增的事件上下文字段会自动透传给 UI，无需手工硬编码。
     */
    private Map<String, Object> buildRenderPayload(GameEvent event, Map<String, Object> originalPayload, StateStatus status) {
        Map<String, Object> renderPayload = new HashMap<>();
        if (originalPayload != null) {
            renderPayload.putAll(originalPayload);
        }
        renderPayload.put("triggerEvent", event.name());
        renderPayload.put("stateStatus", status);
        return renderPayload;
    }

    /**
     * 纯 UI 事件（不触发状态转移，只通知监听器）
     */
    public void emit(GameEvent event, Map<String, Object> payload) {
        logEvent(event, payload);
        notifyListeners(event, payload);
    }

    public void emit(GameEvent event) {
        emit(event, Map.of());
    }

    /**
     * 通知指定事件的所有监听器
     */
    private void notifyListeners(GameEvent event, Map<String, Object> payload) {
        List<Consumer<Map<String, Object>>> eventListeners = listeners.get(event);
        if (eventListeners == null || eventListeners.isEmpty()) {
            return;
        }
        List<Consumer<Map<String, Object>>> snapshot = new ArrayList<>(eventListeners);
        for (Consumer<Map<String, Object>> listener : snapshot) {
            try {
                listener.accept(payload);
            } catch (Exception e) {
                System.err.println("[GameEventBus] Listener error for event " + event + ": " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * 事件日志记录
     */
    private void logEvent(GameEvent event, Map<String, Object> payload) {
        String payloadStr = payload != null && !payload.isEmpty() ? payload.toString() : "";
        System.out.println("[EVENT][" + event + "]" + (payloadStr.isEmpty() ? "" : " " + payloadStr));
    }

    public GameState getState() {
        return state;
    }

    public StateStatus getStatus() {
        return tagBranch.getCurrentTag();
    }
}
