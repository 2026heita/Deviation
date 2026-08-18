package deviation.events;

import deviation.engine.GameEngine;
import deviation.model.GameState;

import java.util.Map;

/**
 * 纯状态转移管道：负责 event → state 转换。
 *
 * 严格规则：
 * - 不做 validate
 * - 不做 snapshot
 * - 不触发 UI
 * - 只做 state + event → new state
 *
 * 保证 deterministic & replayable。
 */
public class StatePipeline {

    private final GameEngine engine;
    private final GameState state;

    public StatePipeline(GameEngine engine, GameState state) {
        this.engine = engine;
        this.state = state;
    }

    /**
     * 纯状态转移入口。
     * @param event  触发事件
     * @param payload 事件携带的数据
     * @return 转移后的状态引用（同实例，但内容已变更）
     */
    public GameState transition(GameEvent event, Map<String, Object> payload) {
        switch (event) {
            case WEEK_ADVANCED:
                double bonus = 0.0;
                if (payload != null && payload.containsKey("efficiencyBonus")) {
                    bonus = (Double) payload.get("efficiencyBonus");
                }
                engine.advance(bonus);
                break;

            case WEEK_SELECTED:
                if (payload != null && payload.containsKey("selectedWeek")) {
                    // WEEK_SELECTED 是纯 UI 事件，不改变 GameState
                    // 只记录 UI 偏好，不参与 domain state
                }
                break;

            default:
                // 其他事件：默认不变更 state
                break;
        }
        return state;
    }
}
