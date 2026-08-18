package deviation.engine;

import deviation.model.GameState;
import deviation.model.PlayerWeekPlanState;
import deviation.model.StateSnapshot;
import deviation.data.WeekCalendar;
import deviation.school.timetable.WeekTimetable;

import java.util.Map;

/**
 * 系统一致性校验器：每次 advance 后验证 GameState 是否满足基本不变量。
 * 发现问题立即抛异常，防止 silent bug。
 * 
 * 职责分离：
 * - validateCurrentState() = 当前状态合法性（硬校验，阻断 pipeline）
 * - validateHistory() = 快照历史一致性（仅 debug，不阻断 pipeline）
 */
public class SystemValidator {

    /** 校验当前状态合法性（硬校验，任何失败立即抛异常） */
    public static void validateCurrentState(GameState state) {
        int week = state.getCurrentWeek();
        int totalWeeks = WeekCalendar.getTotalWeeks();

        // 1. currentWeek 必须 > 0
        if (week <= 0) {
            throw new IllegalStateException("[Validator] currentWeek <= 0: " + week);
        }

        // 2. currentWeek 必须在合法范围内：1 <= currentWeek <= totalWeeks
        if (week > totalWeeks) {
            throw new IllegalStateException("[Validator] currentWeek 超出学期范围: " + week + " > " + totalWeeks);
        }

        // 3. 学期完成状态不变量
        if (state.isTermCompleted()) {
            // 学期完成时，currentWeek 必须等于 totalWeeks
            if (week != totalWeeks) {
                throw new IllegalStateException("[Validator] 学期完成但 currentWeek != totalWeeks: " + week + " != " + totalWeeks);
            }

            // 学期完成时，不应该存在 totalWeeks + 1 的课表和计划
            WeekTimetable nextTimetable = state.getWeekTimetable(totalWeeks + 1);
            if (nextTimetable != null) {
                throw new IllegalStateException("[Validator] 学期完成但存在 Week " + (totalWeeks + 1) + " 的课表");
            }

            PlayerWeekPlanState nextPlan = state.getWeekPlan(totalWeeks + 1);
            if (nextPlan != null) {
                throw new IllegalStateException("[Validator] 学期完成但存在 Week " + (totalWeeks + 1) + " 的计划");
            }
        }

        // 4. 课表连续性检查：已生成的周应该是连续的（从 1 开始到 latestWeek）
        Map<Integer, WeekTimetable> tts = state.getAllTimetables();
        if (!tts.isEmpty()) {
            int minWeek = tts.keySet().stream().mapToInt(Integer::intValue).min().orElse(0);
            int maxWeek = tts.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
            for (int w = minWeek; w <= maxWeek; w++) {
                if (!tts.containsKey(w)) {
                    throw new IllegalStateException("[Validator] 课表断裂：week " + w + " 缺失（范围 " + minWeek + "~" + maxWeek + "）");
                }
            }
        }
    }

    /**
     * 校验快照历史一致性（仅 debug 模式调用，不阻断 pipeline）
     * 注意：snapshot 记录的是 transition 前的 state，
     * 所以 latest.currentWeek != state.currentWeek 是正常的，不应视为错误。
     * 本方法仅做日志记录，不抛异常。
     */
    public static void validateHistory(GameState state) {
        StateSnapshot latest = state.getLatestSnapshot();
        if (latest == null) {
            return; // 无快照，跳过
        }
        int week = state.getCurrentWeek();
        if (latest.getCurrentWeek() != week) {
            // 正常情况：snapshot 记录的是 transition 前的 week
            // 仅 debug 日志，不阻断
            System.out.println("[Validator][DEBUG] 快照 week=" + latest.getCurrentWeek()
                + " vs 当前 week=" + week + "（正常：snapshot 记录 transition 前状态）");
        }
    }

    /** 兼容旧接口：仅调用 validateCurrentState */
    @Deprecated
    public static void validate(GameState state) {
        validateCurrentState(state);
    }
}
