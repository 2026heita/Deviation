package deviation.ui;

import java.util.List;

/**
 * 事件回溯追踪器：记录每个事件的生命周期，用于快速定位状态错乱。
 *
 * 包含事件来源标记，快速定位触发点。
 */
public class EventTrace {

    public static class Entry {
        public final long eventId;
        public final long parentEventId;
        public final String eventType;
        public final EventSource source;
        public final long timestamp;
        public final String thread;
        public final int stateWeekBefore;
        public int stateWeekAfter;

        public Entry(long eventId, long parentEventId, String eventType, EventSource source, int stateWeekBefore) {
            this.eventId = eventId;
            this.parentEventId = parentEventId;
            this.eventType = eventType;
            this.source = source;
            this.timestamp = System.currentTimeMillis();
            this.thread = Thread.currentThread().getName();
            this.stateWeekBefore = stateWeekBefore;
            this.stateWeekAfter = stateWeekBefore;
        }

        @Override
        public String toString() {
            return "[Trace] id=" + eventId + " parent=" + parentEventId + " type=" + eventType
                + " source=" + source + " week=" + stateWeekBefore + "→" + stateWeekAfter + " thread=" + thread;
        }
    }

    private static final java.util.List<Entry> history = new java.util.ArrayList<>();
    private static long nextId = 1;
    private static long lastId = 0;
    private static final int MAX_HISTORY = 500;

    /** 记录事件发生 */
    public static Entry record(String eventType, EventSource source, int currentWeek) {
        Entry e = new Entry(nextId++, lastId, eventType, source, currentWeek);
        lastId = e.eventId;
        synchronized (history) {
            if (history.size() >= MAX_HISTORY) {
                history.remove(0);
            }
            history.add(e);
        }
        System.out.println(e);
        return e;
    }

    /** 更新事件结果（事件处理完成后调用） */
    public static void setResult(Entry e, int newWeek) {
        e.stateWeekAfter = newWeek;
    }

    /** 获取回溯历史 */
    public static List<Entry> getHistory() {
        synchronized (history) {
            return new java.util.ArrayList<>(history);
        }
    }

    /** 清空历史 */
    public static void clear() {
        synchronized (history) {
            history.clear();
        }
        nextId = 1;
        lastId = 0;
    }
}
