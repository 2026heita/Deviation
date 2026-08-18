package deviation.events.branch;

import deviation.engine.GameLogger;
import deviation.engine.SystemValidator;
import deviation.model.GameState;
import deviation.events.StateStatus;

/**
 * 校验分支：独立规则判断通道。
 *
 * 职责：仅负责验证状态合法性，返回 StateStatus。
 * 不修改 state，不写 snapshot，不产生副作用。
 *
 * 保证：多次调用相同 state → 相同结果（确定性）。
 */
public class ValidateBranch {

    /**
     * 校验状态并返回结果标记。
     * 不抛异常（由调用方决定是否阻断），仅返回状态标记。
     */
    public StateStatus execute(GameState state) {
        try {
            SystemValidator.validateCurrentState(state);
            GameLogger.log(GameLogger.Layer.ENGINE, GameLogger.Event.VALIDATE, "result", "VALID");
            return StateStatus.VALID;
        } catch (IllegalStateException e) {
            // 校验失败不阻断 pipeline，仅记录日志
            GameLogger.log(GameLogger.Layer.ENGINE, GameLogger.Event.VALIDATE,
                "result", "INVALID", "error", e.getMessage());
            return StateStatus.INVALID;
        }
    }
}
