package deviation.engine;

import deviation.model.GameState;

/**
 * 结构化日志：替代散落的 System.out.println，提供可追踪的状态变化链。
 */
public class GameLogger {

    public enum Layer { STATE, ENGINE, UI }
    public enum Event { ADVANCE, TIMETABLE_GEN, SNAPSHOT, VALIDATE, RENDER, SELECT_WEEK }

    /** 是否打印核心事件日志（[EVENT][ENGINE][STATE]） */
    public static boolean enabled = true;

    /** 是否打印 UI 调试日志（GRID/CELL/CLIP 等） */
    public static boolean DEBUG_UI = false;

    public static void setEnabled(boolean on) { enabled = on; }

    public static void log(Layer layer, Event event, Object... kvPairs) {
        if (!enabled) return;
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(layer).append("][").append(event).append("]");
        if (kvPairs != null) {
            for (int i = 0; i < kvPairs.length; i += 2) {
                sb.append(" ").append(kvPairs[i]).append("=").append(kvPairs[i + 1]);
            }
        }
        System.out.println(sb.toString());
    }

    public static void logAdvance(int fromWeek, int toWeek, int ttCount, int snapshotCount) {
        log(Layer.ENGINE, Event.ADVANCE, "week", fromWeek + "→" + toWeek, "ttCount", ttCount, "snapshots", snapshotCount);
    }

    public static void logTimetableGen(int week, String type) {
        log(Layer.ENGINE, Event.TIMETABLE_GEN, "week", week, "type", type);
    }

    public static void logSnapshot(int count, int currentWeek) {
        log(Layer.STATE, Event.SNAPSHOT, "count", count, "week", currentWeek);
    }

    /** UI 调试日志（仅 DEBUG_UI=true 时输出） */
    public static void debugUi(String msg) {
        if (DEBUG_UI) System.out.println("[UI-DEBUG] " + msg);
    }
}
