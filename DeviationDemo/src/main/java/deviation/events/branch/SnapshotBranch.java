package deviation.events.branch;

import deviation.engine.GameLogger;
import deviation.model.GameState;

/**
 * 快照分支：独立持久化通道。
 *
 * 职责：仅负责将当前状态写入历史。
 * 不关心 validate 结果，不产生 tag。
 */
public class SnapshotBranch {

    public void execute(GameState state) {
        state.takeSnapshot();
        int count = state.getSnapshotHistory().size();
        int week = state.getCurrentWeek();
        GameLogger.logSnapshot(count, week);
    }
}
