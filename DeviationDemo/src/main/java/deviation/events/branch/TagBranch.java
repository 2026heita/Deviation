package deviation.events.branch;

import deviation.model.GameState;
import deviation.events.StateStatus;

/**
 * 标记分支：独立状态衍生通道。
 *
 * 职责：将 validate 结果衍生为可消费的 tag，供 UI / 上游读取。
 * 不写 snapshot，不执行 validate。
 */
public class TagBranch {

    private StateStatus currentTag = StateStatus.VALID;

    /** 基于 validate 结果更新 tag */
    public void execute(StateStatus status, GameState state) {
        // 当前简单映射，未来可扩展为更复杂的衍生逻辑
        // 例如：DEGRADED 判定、部分失效标记等
        currentTag = status;
    }

    public StateStatus getCurrentTag() {
        return currentTag;
    }
}
