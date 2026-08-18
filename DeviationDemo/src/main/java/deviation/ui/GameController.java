
package deviation.ui;

import deviation.data.WeekCalendar;
import deviation.engine.*;
import deviation.events.GameEvent;
import deviation.events.GameEventBus;
import deviation.events.StatePipeline;
import deviation.model.*;

import deviation.ui.EventSource;
import deviation.ui.EventTrace;
import deviation.ui.UiStateGuard;
import deviation.ui.ViewFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameController {

    private GameEngine gameEngine;
    private GameEventBus eventBus;
    private ViewFactory view;
    private EndingEngine endingEngine;
    private boolean isAdvancingWeek = false;

    public GameController() {
        this.gameEngine = new GameEngine();
        GameState state = gameEngine.getGameState();

        // 状态流 + 独立副作用分支 + 轻量协调
        StatePipeline pipeline = new StatePipeline(gameEngine, state);
        this.eventBus = new GameEventBus(pipeline, state);

        this.endingEngine = new EndingEngine();
        // EventEngine 由 GameEngine 持有（周推进由 advance() 驱动）；此处直接复用
    }

    public ViewFactory getView() { return view; }

    public void setView(ViewFactory view) { this.view = view; }

    public GameEngine getGameEngine() { return gameEngine; }

    public GameEventBus getEventBus() { return eventBus; }
    public GameEngine getEngine() { return gameEngine; }

    public int getCurrentWeek() { return gameEngine.getCurrentWeek(); }

    public void initialize() {
        Student player = gameEngine.getPlayer();
        endingEngine.setInitialRanks(player.getClassRank(), player.getSchoolRank());
        int currentWeek = gameEngine.getCurrentWeek();

        view.setCurrentWeekData(player, currentWeek);
        view.setMethodTreeEngine(gameEngine.getMethodTreeEngine());
        System.out.println("[Inject] 开始注入 observation");
        System.out.println("[Inject] engine=" + gameEngine.getObservationTreeEngine());
        view.setObservationTreeEngine(gameEngine.getObservationTreeEngine());
        System.out.println("[Inject] 完成注入 observation");
        view.setPredictionEngine(gameEngine.getPredictionEngine());
        view.setBeliefEngine(gameEngine.getBeliefEngine());
        view.setPresentationEngine(gameEngine.getPresentationEngine());
        view.setInformationUnlockEngine(gameEngine);
        
        // 初始化 InteractionRouter（统一交互入口）
        InteractionRouter router = InteractionRouter.getInstance();
        router.setGameEngine(gameEngine);
        System.out.println("[GameController] InteractionRouter 已初始化");
        
        // 设置 UIRefreshScheduler 渲染回调：scheduler 从 UIStateStore 拉取状态后执行此回调
        UIRefreshScheduler.getInstance().setRenderCallback(data -> {
            view.updateRankTable(data);
        });
        System.out.println("[GameController] UIRefreshScheduler render callback 已注册");
        
        // 所有 UI 更新统一走 UIFacade（GameController 不再直接调用 scheduler）
        
        // 注册 UI_RENDER 监听器 → 统一渲染入口
        eventBus.on(GameEvent.UI_RENDER, payload -> onRender(payload));
        
        // 注册 WEEK_SELECTED 监听器 → 处理周选择
        eventBus.on(GameEvent.WEEK_SELECTED, payload -> {
            Integer selectedWeek = (Integer) payload.get("week");
            if (selectedWeek != null) {
                view.setCurrentWeekData(gameEngine.getPlayer(), selectedWeek);
            }
        });
        
        refreshAll();
        view.setNpcPanelBlank();
        view.appendLog("游戏开始。共 " + WeekCalendar.getTotalWeeks() + " 周，每周做出策略选择后点击【推进本周】。");
        view.appendLog("第 " + WeekCalendar.getTotalWeeks() + " 周结束后将给出阶段评价。");
        view.setLogSummary("第 " + currentWeek + " 周：制定首周策略，点击执行本周计划开始。");
        // Phase I: 初始化完成，启用状态修改守卫
        deviation.model.StateMutationGuard.exitInitMode();
    }

    public void advanceWeek() {
        UiStateGuard.assertFxThread();
        if (isAdvancingWeek) {
            return;
        }
        isAdvancingWeek = true;

        try {
            int currentWeek = gameEngine.getCurrentWeek();
            WeeklyPlan plan = view.getSelectedPlan();
            gameEngine.setPlayerPlan(plan);

            double eventBonus = gameEngine.getEventEngine().getCurrentWeekEfficiencyBonus();

            Map<String, Object> payload = new HashMap<>();
            payload.put("efficiencyBonus", eventBonus);
            payload.put("weekBeforeAdvance", currentWeek);

            // 通过 EventBus 调度，标注事件来源
            eventBus.dispatch(GameEvent.WEEK_ADVANCED, payload, EventSource.USER_BUTTON);
        } finally {
            isAdvancingWeek = false;
        }
    }

    /**
     * 统一渲染入口：通过 EventBus 调度后的 UI 更新。
     */
    @SuppressWarnings("unchecked")
    private void onRender(Map<String, Object> payload) {
        UiStateGuard.assertFxThread();
        // 获取推进前的周（用于考试结算等需要上周数据的操作）
        Integer weekBefore = (Integer) payload.get("weekBeforeAdvance");
        if (weekBefore == null) {
            weekBefore = gameEngine.getCurrentWeek();
        }

        // 清除旧日志
        view.clearLog();

        // 处理考试结算
        Student player = gameEngine.getPlayer();
        ExamType examType = WeekCalendar.getExamType(weekBefore);

        if (examType == ExamType.MONTHLY || examType == ExamType.MIDTERM || examType == ExamType.QUIZ || examType == ExamType.BASELINE) {
            player.confirmRank(weekBefore);
            view.showExamScoreSheet(gameEngine.getAllStudents(), weekBefore, examType.getName());
        }

        // 生成反馈
        WeeklyPlan plan = player.getCurrentPlan();
        List<String> feedback = FeedbackEngine.generateFullFeedback(
                player, gameEngine.getAllStudents(), weekBefore, plan, gameEngine.getGrowthTreeEngine());
        for (String line : feedback) {
            view.appendLog(line);
        }

        // 触发随机事件
        Event event = gameEngine.getEventEngine().tryTriggerEvent();
        if (event != null) {
            view.showEventDialog(event, player, (option) -> {
                gameEngine.getEventEngine().applyEventOption(player, option);
                view.appendLog("【事件】" + event.getTitle());
                view.appendLog("  你选择了：" + option.getText());
                
                String effects = option.getEffectsDescription(player.getIdentity());
                if (!effects.isEmpty()) {
                    view.appendLog("  效果：" + effects.replace("\n", "，"));
                }
                
                renderState();
            });
        }

        // 检查是否到达终点（基于 domain 层的 termCompleted 状态）
        if (gameEngine.getGameState().isTermCompleted()) {
            EndingEngine.EndingResult endingResult = EndingEngine.calculateEnding(gameEngine.getGameState());
            for (String line : endingResult.report.split("\n")) {
                view.appendLog(line);
            }
            view.setAdvanceDisabled(true);
            view.disableAllCombos(true);
        }

        // 设置日志摘要
        view.setLogSummary(generateSummary(weekBefore, player, examType));
        view.refreshFullLogPanel();
        view.refreshResearchTree();

        // 刷新所有 UI
        refreshAll();
    }

    /**
     * 统一渲染入口：通过 EventBus 调度后的 UI 更新。
     */
    private void renderState() {
        refreshAll();
    }

    private String generateSummary(int week, Student player, ExamType examType) {
        int totalWeeks = WeekCalendar.getTotalWeeks();
        if (week == totalWeeks) {
            return String.format("第 %d 周期末完成：阶段评价已生成。", totalWeeks);
        }
        if (player.getFatigue() >= 70)
            return "疲劳已进入高风险区，继续冲刺会扩大波动。";
        if (examType == ExamType.MONTHLY)
            return String.format("第 %d 周月考完成：班排第%d，下一周需要调整策略。", week, player.getClassRank());
        if (examType == ExamType.QUIZ)
            return String.format("第 %d 周小测完成：班排第%d。", week, player.getClassRank());
        if (examType == ExamType.BASELINE)
            return "第 1 周：基础测评已完成，当前数据仅用于建立基线。";
        return String.format("第 %d 周：本周计划已执行，策略效果将在后续考试中验证。", week);
    }

    private int refreshAllCallCount = 0;
    private final Map<String, Integer> refreshAllSourceCount = new HashMap<>();
    private boolean isRefreshing = false;

    private void refreshAll() {
        // Render re-entrancy lock: same game tick only one full refresh
        if (isRefreshing) {
            System.out.println("[DIAG-UI] refreshAll() SKIPPED (re-entrancy lock)");
            return;
        }
        isRefreshing = true;

        try {
            int currentWeek = gameEngine.getCurrentWeek();
            Student player = gameEngine.getPlayer();
            view.setCurrentWeekData(player, currentWeek);

            refreshAllCallCount++;
            int callCount = refreshAllCallCount;

            // 打印调用栈 — 定位重复 refreshAll 的来源
            StackTraceElement[] stack = Thread.currentThread().getStackTrace();
            String source = "unknown";
            StringBuilder stackStr = new StringBuilder();
            for (int i = 1; i < Math.min(10, stack.length); i++) {
                String line = stack[i].toString();
                stackStr.append("  at ").append(line).append("\n");
                // 提取来源
                if (line.contains("renderState")) source = "renderState(event_dialog)";
                else if (line.contains("onRender")) source = "onRender(EventBus)";
                else if (line.contains("initialize")) source = "initialize()";
                else if (line.contains("lambda")) source = "ViewFactory.lambda(callback)";
            }

            refreshAllSourceCount.merge(source, 1, Integer::sum);

            // 每5次打印来源统计
            if (callCount % 5 == 0) {
                System.out.println("========== [REFRESH-SOURCE] after " + callCount + " calls ==========");
                for (Map.Entry<String, Integer> e : refreshAllSourceCount.entrySet()) {
                    System.out.printf("  %-30s: %d 次%n", e.getKey(), e.getValue());
                }
                System.out.println("===========================================================");
            }

            System.out.println("[DIAG-UI] refreshAll() call #" + callCount + " | week=" + currentWeek + " | source=" + source);

            view.updateStatusBar(player, currentWeek);
            view.updateStudyPageAndRelations(player);

            ExamType examType = WeekCalendar.getExamType(currentWeek);
            view.updateExamIndicator(examType != ExamType.NONE);

            String hint = FeedbackEngine.generateJudgmentHint(player, currentWeek);
            view.updateJudgmentHint(hint);

            view.updateSubjectTable(player, currentWeek + 1);

            // 所有排行榜刷新必须通过 UIFacade 统一收敛（禁止直接调用 scheduler）
            UIFacade.getInstance().requestRefresh("gameController", gameEngine.getAllStudents());

            String npcText = FeedbackEngine.generateNpcPanelText(gameEngine.getAllStudents());
            view.updateNpcChangeText(npcText);

            view.refreshTimetable();
        } finally {
            isRefreshing = false;
        }
    }
}
