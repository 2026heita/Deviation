package deviation.model;

import deviation.school.timetable.WeekTimetable;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;

/**
 * 状态快照：记录某一时刻 GameState 的关键信息，用于调试与回溯。
 * 每次 advance 后生成一份，存入 snapshotHistory。
 */
public class StateSnapshot {

    private final int snapshotIndex;       // 快照序号（0 开始）
    private final int currentWeek;          // 当时 currentWeek
    private final Map<Integer, Integer> timetableHashes; // week → tt hash
    private final int timetableCount;
    private final String timestamp;

    public StateSnapshot(int snapshotIndex, GameState state) {
        this.snapshotIndex = snapshotIndex;
        this.currentWeek = state.getCurrentWeek();
        this.timetableCount = state.getAllTimetables().size();
        this.timetableHashes = new HashMap<>();
        for (Map.Entry<Integer, WeekTimetable> e : state.getAllTimetables().entrySet()) {
            timetableHashes.put(e.getKey(), System.identityHashCode(e.getValue()));
        }
        this.timestamp = java.time.LocalTime.now().toString();
    }

    public int getSnapshotIndex() { return snapshotIndex; }
    public int getCurrentWeek() { return currentWeek; }
    public Map<Integer, Integer> getTimetableHashes() { return Collections.unmodifiableMap(timetableHashes); }
    public int getTimetableCount() { return timetableCount; }
    public String getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return String.format("Snapshot[%d] week=%d ttCount=%d ttHashes=%s @%s",
            snapshotIndex, currentWeek, timetableCount, timetableHashes, timestamp);
    }
}
