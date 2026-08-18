package deviation.model;

import deviation.engine.CompetitionRankingService;
import deviation.engine.InformationUnlockEngine;
import deviation.engine.NpcAcademicSimulator;
import deviation.school.timetable.WeekTimetable;
import deviation.gameplay.weekend.WeekendActionResult;
import deviation.school.timetable.WeekendDay;
import deviation.school.timetable.WeekendTimeSlot;
import deviation.gameplay.weekend.WeekendActionType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;

public class GameState {
    private int currentWeek;
    private List<Student> allStudents;
    private Student player;
    private List<String> gameLogs;

    private ViewMode viewMode;

    private final Map<Integer, WeekTimetable> timetables;
    private PlayerWeekPlanState currentWeekPlan;
    private Map<Integer, PlayerWeekPlanState> weekPlanHistory;

    private final List<StateSnapshot> snapshotHistory;
    private int snapshotCounter;

    private final Map<Integer, Map<WeekendDay, Map<WeekendTimeSlot, WeekendActionType>>> weekendActionChoices;
    private final List<WeekendActionResult> weekendResults;

    // 学期完成状态（防止幽灵 Week 21）
    private boolean termCompleted;

    public GameState() {
        this.currentWeek = 1;
        this.allStudents = new ArrayList<>();
        this.gameLogs = new ArrayList<>();
        this.viewMode = ViewMode.NORMAL;
        this.timetables = new HashMap<>();
        this.weekPlanHistory = new HashMap<>();
        this.snapshotHistory = new ArrayList<>();
        this.snapshotCounter = 0;

        this.weekendActionChoices = new HashMap<>();
        this.weekendResults = new ArrayList<>();
        this.termCompleted = false;
    }

    public ViewMode getViewMode() { return viewMode; }
    public void setViewMode(ViewMode mode) { this.viewMode = mode; }

    /** 当前正在经历的周（唯一时间源） */
    public int getCurrentWeek() { return currentWeek; }
    public void setCurrentWeek(int currentWeek) {
        StateMutationGuard.checkMutation("setCurrentWeek");
        if (currentWeek < this.currentWeek) {
            throw new IllegalStateException("拒绝回溯 currentWeek：" + this.currentWeek + " → " + currentWeek);
        }
        this.currentWeek = currentWeek;
    }
    public List<Student> getAllStudents() { return allStudents; }
    public void addStudent(Student student) { StateMutationGuard.checkMutation("addStudent"); this.allStudents.add(student); }
    public Student getPlayer() { return player; }
    public void setPlayer(Student player) { StateMutationGuard.checkMutation("setPlayer"); this.player = player; }
    public List<String> getGameLogs() { return gameLogs; }
    public void addGameLog(String log) { this.gameLogs.add(log); }

    // ==================== 课表系统接口 ====================

    public void setCurrentWeekTimetable(WeekTimetable timetable) {
        StateMutationGuard.checkMutation("setCurrentWeekTimetable");
        int weekIndex = timetable.getWeekIndex();
        // 单调约束：不允许插入小于已存在最小周的 key
        if (!timetables.isEmpty()) {
            int minExisting = timetables.keySet().stream().mapToInt(Integer::intValue).min().orElse(0);
            if (weekIndex < minExisting - 1) {
                throw new IllegalStateException("拒绝写入 timetables[" + weekIndex + "]：小于已存在最小周 " + minExisting);
            }
        }
        timetables.put(weekIndex, timetable);
    }

    public WeekTimetable getCurrentWeekTimetable() {
        return timetables.get(currentWeek);
    }

    public WeekTimetable getWeekTimetable(int weekIndex) {
        return timetables.get(weekIndex);
    }

    public Map<Integer, WeekTimetable> getAllTimetables() {
        return new HashMap<>(timetables);
    }

    public void setCurrentWeekPlan(PlayerWeekPlanState plan) {
        this.currentWeekPlan = plan;
        weekPlanHistory.put(plan.getWeekIndex(), plan);
    }

    public PlayerWeekPlanState getCurrentWeekPlan() {
        return currentWeekPlan;
    }

    public PlayerWeekPlanState getWeekPlan(int weekIndex) {
        return weekPlanHistory.get(weekIndex);
    }

    // ==================== 状态快照 ====================

    /** 生成并存储当前状态快照 */
    public void takeSnapshot() {
        StateSnapshot snap = new StateSnapshot(snapshotCounter++, this);
        snapshotHistory.add(snap);
    }

    public List<StateSnapshot> getSnapshotHistory() {
        return Collections.unmodifiableList(snapshotHistory);
    }

    public StateSnapshot getLatestSnapshot() {
        return snapshotHistory.isEmpty() ? null : snapshotHistory.get(snapshotHistory.size() - 1);
    }

    // ==================== Phase M: 周末行动 ====================

    /** 记录玩家周末行动选择 */
    public void setWeekendAction(int week, WeekendDay day, WeekendTimeSlot slot, WeekendActionType action) {
        StateMutationGuard.checkMutation("setWeekendAction");
        weekendActionChoices.computeIfAbsent(week, w -> new EnumMap<>(WeekendDay.class))
            .computeIfAbsent(day, d -> new EnumMap<>(WeekendTimeSlot.class))
            .put(slot, action);
    }

    /** 获取某周某时段的行动 */
    public WeekendActionType getWeekendAction(int week, WeekendDay day, WeekendTimeSlot slot) {
        Map<WeekendDay, Map<WeekendTimeSlot, WeekendActionType>> weekMap = weekendActionChoices.get(week);
        if (weekMap == null) return null;
        Map<WeekendTimeSlot, WeekendActionType> dayMap = weekMap.get(day);
        return dayMap != null ? dayMap.get(slot) : null;
    }

    /** 获取某周所有周末行动 */
    public Map<WeekendDay, Map<WeekendTimeSlot, WeekendActionType>> getWeekendActions(int week) {
        return weekendActionChoices.get(week);
    }

    /** 添加周末行动结果 */
    public void addWeekendResult(WeekendActionResult result) {
        weekendResults.add(result);
    }

    /** 获取所有周末结果 */
    public List<WeekendActionResult> getWeekendResults() {
        return Collections.unmodifiableList(weekendResults);
    }

    /** 获取某周的周末结果 */
    public List<WeekendActionResult> getWeekendResultsForWeek(int week) {
        List<WeekendActionResult> result = new ArrayList<>();
        for (WeekendActionResult r : weekendResults) {
            if (r.getWeek() == week) result.add(r);
        }
        return result;
    }

    // ==================== 学期完成状态 ====================

    /** 学期是否已完成 */
    public boolean isTermCompleted() { return termCompleted; }

    /** 标记学期完成（由 GameEngine 在最后一周结束时调用） */
    public void markTermCompleted() {
        StateMutationGuard.checkMutation("markTermCompleted");
        this.termCompleted = true;
    }

    /**
     * NPC 每周学业推进结算 pipeline
     * 
     * 执行顺序：
     *   1. InformationUnlockEngine.processWeek() — NPC 信息可见性提升
     *   2. NpcAcademicSimulator.simulateAll() — 计算所有 NPC 的成绩变化
     *   3. CompetitionRankingService.updateAll() — 重新排名
     *   4. 更新所有 Student 的 trend, type, currentRank
     */
    public void advanceWeek() {
        InformationUnlockEngine.processWeek(this, currentWeek);
        List<Student> students = new ArrayList<>(allStudents);
        NpcAcademicSimulator.simulateAll(students, currentWeek);
        CompetitionRankingService.updateAll(students);
    }
}
