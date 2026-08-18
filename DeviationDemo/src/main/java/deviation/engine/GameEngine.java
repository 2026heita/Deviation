package deviation.engine;

import deviation.core.GameContext;
import deviation.rule.impl.RepeatClickRule;
import deviation.rule.impl.Week5EventRule;
import deviation.rule.impl.LowConfidenceRule;
import deviation.data.DemoDataFactory;
import deviation.model.GameState;
import deviation.model.Student;
import deviation.model.WeeklyPlan;
import deviation.model.GrowthNode;
import deviation.engine.NpcEngine;
import deviation.gameplay.effect.EffectContainer;
import deviation.gameplay.effect.EffectModifier;
import deviation.gameplay.perception.PerceptionFragment;
import deviation.gameplay.perception.PerceptionResolver;
import deviation.gameplay.weekend.WeekendActionResolver;
import deviation.gameplay.weekend.WeekendActionResult;
import deviation.gameplay.weekend.WeekendActionSelection;
import deviation.gameplay.weekend.WeekendActionType;
import deviation.school.timetable.WeekendDay;
import deviation.school.timetable.WeekendTimeSlot;
import deviation.ui.UIEventDispatcher;
import deviation.ui.UIEventRegistry;
import deviation.ui.state.UIStateStore;
import deviation.engine.RuleEngine;
import deviation.engine.GrowthTreeEngine;
import deviation.engine.MethodTreeEngine;
import deviation.engine.PredictionEngine;
import deviation.engine.BeliefEngine;
import deviation.engine.InformationPresentationEngine;
import deviation.engine.InformationUnlockEngine;
import deviation.engine.NarrativeMemoryEngine;
import deviation.engine.IdentityEngine;
import deviation.engine.RankingEngine;
import deviation.engine.RelationshipEngine;
import deviation.engine.WorldResponseEngine;
import deviation.engine.PerturbationEngine;
import deviation.engine.GrowthEngine;
import deviation.school.timetable.TimetableSystem;
import deviation.school.timetable.WeekTimetable;
import deviation.engine.AdvanceGuard;
import deviation.engine.GameLogger;
import deviation.model.StateMutationGuard;
import deviation.model.ViewMode;
import deviation.model.ExamType;
import deviation.model.PlayerWeekPlanState;
import deviation.model.StudyAllocation;
import deviation.model.StudyAllocationResolver;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;

public class GameEngine {

    private GameState gameState;
    private GrowthTreeEngine growthTreeEngine;
    private MethodTreeEngine methodTreeEngine;
    private ObservationTreeEngine observationTreeEngine;
    private ResearchManager researchManager;
    private PredictionEngine predictionEngine;
    private BeliefEngine beliefEngine;
    private InformationPresentationEngine presentationEngine;
    private GameContext gameContext;
    private RuleEngine ruleEngine = new RuleEngine();

    // Phase M: 周末行动系统
    private WeekendActionResolver weekendActionResolver;
    // Phase N: 感知反馈系统
    private PerceptionResolver perceptionResolver;
    // 正式随机事件引擎（instance，周推进由 advance() 每周一次驱动）
    private final SimulationRandomContext randomContext;
    private final EventEngine eventEngine;

    // --- Runtime Pipeline ---
    private ObservationBonusRegistry bonusRegistry;
    private NodeRuntimePipeline runtimePipeline;

    // --- 课表系统（独立外部环境生成器） ---
    private TimetableSystem timetableSystem;

    // === 测试观测钩子（仅记录，不改变任何行为 / 随机 / 成绩）：玩家每周围绕着 finalEfficiency 的分量 ===
    // 每行：{ week, baseEfficiency, effectMultiplier, perturbMultiplier, finalEfficiency, finalEfficiencyNeutral(perturb=1.0) }
    private final java.util.List<double[]> playerEffObs = new java.util.ArrayList<>();

    /** 读取玩家每周学习效率观测（只读，供 Balance 测量，不影响模拟）。 */
    public java.util.List<double[]> getPlayerEffObs() {
        return java.util.Collections.unmodifiableList(playerEffObs);
    }

    public GameEngine() {
        this(null);
    }

    /** 从已恢复的 GameState 重建引擎（Snapshot restore 路径）。restoredState 为 null 时创建新局（自动 seed）。 */
    public GameEngine(GameState restoredState) {
        this(restoredState, new Random().nextLong());
    }

    /** 指定 seed：相同初始状态 + 相同 seed + 相同选择 → 可复现同局。 */
    public GameEngine(GameState restoredState, long seed) {
        this.randomContext = new SimulationRandomContext(seed);
        this.eventEngine = new EventEngine(randomContext.get(RandomChannel.EVENT));
        this.gameState = restoredState != null ? restoredState : DemoDataFactory.createInitialGameState(seed);
        this.growthTreeEngine = new GrowthTreeEngine();
        this.methodTreeEngine = new MethodTreeEngine();
        this.observationTreeEngine = new ObservationTreeEngine();
        this.researchManager = new ResearchManager();
        this.timetableSystem = new TimetableSystem(randomContext.get(RandomChannel.TIMETABLE));
        // 生成初始周课表（restore 时若已存在则跳过，避免覆盖已恢复状态）
        if (gameState.getWeekTimetable(gameState.getCurrentWeek()) == null) {
            WeekTimetable initialTimetable = timetableSystem.generate(gameState.getCurrentWeek());
            gameState.setCurrentWeekTimetable(initialTimetable);
        }
        if (gameState.getCurrentWeekPlan() == null) {
            gameState.setCurrentWeekPlan(new deviation.model.PlayerWeekPlanState(gameState.getCurrentWeek()));
        }
        // 注册 EventBus 到 ObservationNodeDatabase（用于热刷新事件通知）
        deviation.config.ObservationNodeDatabase.setEventBus(researchManager.getEventBus());

        // --- 初始化 Runtime Pipeline（唯一状态传播入口） ---
        this.bonusRegistry = new ObservationBonusRegistry();
        ObservationBonusRegistry.setInstance(this.bonusRegistry);
        Map<String, ObservationNodeRuntimeState> runtimeStates = new HashMap<>();
        this.runtimePipeline = new NodeRuntimePipeline(runtimeStates);

        // 统一 Bootstrap（唯一初始化入口：定义注册 → RuntimeState → Subscribers → Pipeline 注入 → UI）
        PipelineBootstrap.init(this, runtimePipeline, bonusRegistry);

        this.predictionEngine = new PredictionEngine();
        this.beliefEngine = new BeliefEngine(randomContext.get(RandomChannel.BELIEF));
        // 初始化所有学生的信念状态
        this.beliefEngine.initializeAllStudents(gameState.getAllStudents());
        this.presentationEngine = new InformationPresentationEngine(predictionEngine, beliefEngine);
        // 初始化NPC信息可见性系统
        InformationUnlockEngine.initializeGameState(gameState);
        // 初始化GameContext
        this.gameContext = new GameContext(this);

        // 注册规则系统
        ruleEngine.registerRule(new RepeatClickRule());
        ruleEngine.registerRule(new Week5EventRule());
        ruleEngine.registerRule(new LowConfidenceRule());

        // Phase M + N: 初始化周末行动和感知反馈系统
        this.weekendActionResolver = new WeekendActionResolver();
        this.perceptionResolver = new PerceptionResolver();
    }

    // ==================== Getter 方法 ====================

    public GameState getGameState() { return gameState; }
    public long getSimulationSeed() { return randomContext.getRootSeed(); }
    public GrowthTreeEngine getGrowthTreeEngine() { return growthTreeEngine; }
    public MethodTreeEngine getMethodTreeEngine() { return methodTreeEngine; }
    public ObservationTreeEngine getObservationTreeEngine() { return observationTreeEngine; }
    public ResearchManager getResearchManager() { return researchManager; }
    public PredictionEngine getPredictionEngine() { return predictionEngine; }
    public BeliefEngine getBeliefEngine() { return beliefEngine; }
    public InformationPresentationEngine getPresentationEngine() { return presentationEngine; }
    public GameContext getGameContext() { return gameContext; }
    public RuleEngine getRuleEngine() { return ruleEngine; }
    public EventEngine getEventEngine() { return eventEngine; }
    public ObservationBonusRegistry getBonusRegistry() { return bonusRegistry; }
    public NodeRuntimePipeline getRuntimePipeline() { return runtimePipeline; }
    public deviation.engine.FeatureGate getFeatureGate() { return researchManager.getFeatureGate(); }
    public TimetableSystem getTimetableSystem() { return timetableSystem; }

    public Student getPlayer() {
        return gameState.getPlayer();
    }

    public List<Student> getAllStudents() {
        return gameState.getAllStudents();
    }

    public int getCurrentWeek() {
        return gameState.getCurrentWeek();
    }

    public void setPlayerPlan(WeeklyPlan plan) {
        if (getPlayer() != null) {
            getPlayer().setCurrentPlan(plan);
        }
    }

    // ==================== 周推进 ====================

    /**
     * 单入口状态推进器（统一 advance 流程）
     * 1. 验证当前状态
     * 2. 确保当前周课表已存在
     * 3. 执行本周逻辑（NPC/学生/排名）
     * 4. currentWeek++
     * 5. 预生成下一周课表
     * 注意：不再自动调用 validate/snapshot，由 EventBus.dispatch 统一处理
     */
    public void advance(double efficiencyBonus) {
        AdvanceGuard.beginAdvance();
        StateMutationGuard.beginMutation();
        try {
            int week = gameState.getCurrentWeek();

            // 防止重复执行期末考试
            if (gameState.isTermCompleted()) {
                throw new IllegalStateException("学期已完成，无法继续推进");
            }

            ensureTimetableExists(week);

            // 本周主逻辑（内含：解析活跃 Effects + Perturbation → 组装 WeeklyLearningModifiers → Growth → Exam...）
            processWeekLogic(week, efficiencyBonus);

            // 消费本周已经生效过的 active Effects（duration 衰减），
            // 必须在 processWeekendActions 之前执行：新 weekend Effect 不会在本周被 tick，可存活到下一周。
            tickAllEffects();

            // 创建下周生效的新 Effect（不在创建周被 tick）
            processWeekendActions(week);

            List<PerceptionFragment> perceptions = perceptionResolver.resolve(gameState);
            for (PerceptionFragment p : perceptions) {
                gameState.addGameLog("[感知] " + p.getText());
            }

            // 本周完整处理一次 → Event/FutureWeeks 前进一次（一周恰好一次，而非按学生/事件次数）
            eventEngine.advanceWeek();

            int totalWeeks = deviation.data.WeekCalendar.getTotalWeeks();

            // 最后一周：标记完成，不再推进到下一周
            if (week == totalWeeks) {
                gameState.markTermCompleted();
                return;
            }

            // 非最后一周：正常推进
            int nextWeek = week + 1;
            gameState.setCurrentWeek(nextWeek);

            ensureTimetableExists(nextWeek);

            ensureWeekPlanExists(nextWeek);

            inheritWeekendActions(week, nextWeek);

            gameState.setCurrentWeekPlan(gameState.getWeekPlan(nextWeek));

            ViewMode nextMode = deviation.data.WeekCalendar.getExamType(nextWeek) != ExamType.NONE
                ? ViewMode.EXAM : ViewMode.NORMAL;
            gameState.setViewMode(nextMode);
        } finally {
            StateMutationGuard.endMutation();
            AdvanceGuard.endAdvance();
        }
    }

    // ==================== Phase M: 周末行动结算 ====================

    /** 处理当前周的周末行动 */
    private void processWeekendActions(int week) {
        deviation.model.PlayerWeekPlanState plan = gameState.getCurrentWeekPlan();
        if (plan == null) return;

        // NPC 自动决策
        for (Student npc : gameState.getAllStudents()) {
            if (npc.isPlayer()) continue;
            processNpcWeekendActions(week, npc);
        }

        // 玩家周末行动
        if (gameState.getPlayer() == null) return;
        
        int[] weekendDayIdxs = {5, 6}; // 周六=5, 周日=6
        String[] periods = {"morning", "afternoon", "evening"};
        
        for (int dayIdx : weekendDayIdxs) {
            String dayName = dayIdx == 5 ? "周六" : "周日";
            for (String period : periods) {
                String periodName = period.equals("morning") ? "上午" 
                    : period.equals("afternoon") ? "下午" : "晚上";
                String actionLabel = plan.getWeekendAction(dayIdx, period);
                if (actionLabel == null) continue;

                // 解析为 typed selection，保留学科身份（Subject.fromChineseName）
                WeekendActionSelection selection = WeekendActionResolver.resolveSelection(actionLabel);
                if (selection == null) continue;

                WeekendDay day = dayIdx == 5 ? WeekendDay.SATURDAY : WeekendDay.SUNDAY;
                WeekendTimeSlot slot = period.equals("morning") ? WeekendTimeSlot.MORNING 
                    : period.equals("afternoon") ? WeekendTimeSlot.AFTERNOON : WeekendTimeSlot.NIGHT;
                
                WeekendActionResult result = WeekendActionResolver.resolve(
                    gameState.getPlayer(), week, day, slot, selection.getType());
                WeekendActionResolver.apply(gameState.getPlayer(), result);
                gameState.addWeekendResult(result);

                // DEEP_STUDY 即时学科成长（仅作用于所选科目，保留 Subject 身份）
                if (selection.getType() == WeekendActionType.DEEP_STUDY && selection.hasSubject()) {
                    WeekendDeepStudyApplier.applySubjectGrowth(gameState.getPlayer(), selection.getSubject());
                }
                
                gameState.getPlayer().addLog(String.format("周末[%s·%s] 选择: %s",
                    dayName, periodName, actionLabel));
            }
        }
    }

    /** NPC 自动周末决策 */
    private void processNpcWeekendActions(int week, Student npc) {
        for (WeekendDay day : WeekendDay.values()) {
            for (WeekendTimeSlot slot : WeekendTimeSlot.values()) {
                // 检查是否已有手动设置
                deviation.gameplay.weekend.WeekendActionType action =
                    WeekendActionResolver.npcChoose(npc, randomContext.get(RandomChannel.WEEKEND));

                WeekendActionResult result = WeekendActionResolver.resolve(
                    npc, week, day, slot, action);
                WeekendActionResolver.apply(npc, result);
                gameState.addWeekendResult(result);
            }
        }
    }

    /** 周末行动继承：将本周的玩家固定选择复制到下周（仅固定UI选择，不继承NPC临时决策） */
    private void inheritWeekendActions(int fromWeek, int toWeek) {
        deviation.model.PlayerWeekPlanState fromPlan = gameState.getWeekPlan(fromWeek);
        deviation.model.PlayerWeekPlanState toPlan = gameState.getWeekPlan(toWeek);
        if (fromPlan == null || toPlan == null) return;
        
        toPlan.copyWeekendActionsFrom(fromPlan);
    }

    // ==================== Phase K: 效果衰减 ====================

    /** 所有实体效果衰减一周 */
    private void tickAllEffects() {
        for (Student s : gameState.getAllStudents()) {
            s.tickEffects();
        }
    }

    /** 确保指定周课表存在（幂等） */
    private void ensureTimetableExists(int week) {
        if (gameState.getWeekTimetable(week) == null) {
            WeekTimetable tt = timetableSystem.generate(week);
            gameState.setCurrentWeekTimetable(tt);
            GameLogger.logTimetableGen(week, tt.getType().toString());
        }
    }

    /** 确保指定周计划存在（幂等） */
    private void ensureWeekPlanExists(int week) {
        if (gameState.getWeekPlan(week) == null) {
            deviation.model.PlayerWeekPlanState plan = new deviation.model.PlayerWeekPlanState(week);
            gameState.setCurrentWeekPlan(plan);
        }
    }

    /** 周逻辑处理（NPC/学生/排名等，从 processCurrentWeek 提取） */
    private void processWeekLogic(int week, double efficiencyBonus) {
        List<Student> allStudents = gameState.getAllStudents();

        // 正式周执行：Rule 时间推进（每周恰好一次自然衰减）
        ruleEngine.onWeekPassed();

        // ============================================
        // 执行顺序 0：捕获本周开始时的官方总分
        // ============================================
        for (Student student : allStudents) {
            student.captureWeekStartScore();
        }

        // ============================================
        // 执行顺序 1：NPC生成计划
        // ============================================
        for (Student student : allStudents) {
            if (!student.isPlayer()) {
                WeeklyPlan plan = NpcEngine.generateNpcPlan(student, week);
                student.setCurrentPlan(plan);
            }
        }

        // ============================================
        // 执行顺序 1.5：扰动层必须在基础成长之前解析
        // 一次调用同时返回 efficiencyMultiplier 并施加状态扰动，结果被后续 Growth 消费
        // ============================================
        java.util.Map<Student, PerturbationEngine.WeeklyPerturbationResult> perturbResults =
            new HashMap<>();
        for (Student student : allStudents) {
            perturbResults.put(student, PerturbationEngine.applyWeeklyPerturbations(student, randomContext.get(RandomChannel.PERTURBATION)));
        }

        // ============================================
        // 执行顺序 2：应用基础成长（GrowthEngine）
        // 组装本周学习修正：baseEfficiency × effect × perturbation → finalEfficiency → Growth
        // ============================================
        for (Student student : allStudents) {
            WeeklyPlan plan = student.getCurrentPlan();
            if (plan != null) {
                // Legacy GrowthTree 已退出正式周成长链（正式认知链为 ResearchManager/ObservationTree/MethodTree/NodeRuntimePipeline），
                // 不再 progressNode(plan.getGrowthNodeId())
                double nodeModifier = 0.0;

                double baseEfficiency = GrowthEngine.calculateEfficiency(student, nodeModifier);

                // 添加外部效率加成
                if (student.isPlayer()) {
                    baseEfficiency += efficiencyBonus;
                }

                // 解析 active LEARNING_EFFICIENCY effects → 学习倍率
                double effectMultiplier = EffectModifierResolver.learningMultiplier(student);

                // 扰动倍率（来自 Growth 之前的一次 perturbation）
                PerturbationEngine.WeeklyPerturbationResult perturb =
                    perturbResults.getOrDefault(student, new PerturbationEngine.WeeklyPerturbationResult());
                double perturbMultiplier = perturb.efficiencyMultiplier;

                // 组装唯一学习效率（base × effect × perturb，clamp）
                WeeklyLearningModifiers modifiers = WeeklyLearningModifiers.compose(
                    baseEfficiency, effectMultiplier, perturbMultiplier);

                // 观测钩子：记录玩家本周效率分量（仅记录，不改行为/随机）
                if (student.isPlayer()) {
                    playerEffObs.add(new double[]{week, baseEfficiency, effectMultiplier, perturbMultiplier,
                        modifiers.getFinalEfficiency(),
                        WeeklyLearningModifiers.compose(baseEfficiency, effectMultiplier, 1.0).getFinalEfficiency()});
                }

                // 为玩家生成 StudyAllocation
                StudyAllocation allocation = StudyAllocation.empty();
                if (student.isPlayer()) {
                    PlayerWeekPlanState weekPlan = gameState.getWeekPlan(week);
                    WeekTimetable timetable = gameState.getWeekTimetable(week);
                    if (weekPlan != null && timetable != null) {
                        allocation = StudyAllocationResolver.resolve(weekPlan, timetable);
                    }
                }

                GrowthEngine.applyWeeklyGrowth(student, modifiers.getFinalEfficiency(), nodeModifier, allocation);
            }
        }

        // ============================================
        // 执行顺序 4：观察树推进
        // ============================================
        for (String nodeId : observationTreeEngine.getAvailableNodeIds()) {
            GrowthNode node = observationTreeEngine.getNode(nodeId);
            if (node != null && !node.isCompleted()) {
                // 推进观察树节点（由节点内部逻辑决定进度）
            }
        }

        // ============================================
        // 执行顺序 5：Research 任务推进（Scheduler → Pipeline）
        // ============================================
        researchManager.onWeekPassed();

        // ============================================
        // 执行顺序 6：考试结算（ExamEngine 批量处理 → 分布锁定 → 分数写入 Student）
        // ============================================
        ExamEngine.processBatchExam(allStudents, week, randomContext);

        // ============================================
        // 执行顺序 6.5：BASELINE 考试后，设置 lastTotalScore = totalScore
        // 防止世界系统将基线建立误解为"突然涨分"
        // ============================================
        deviation.model.ExamType examType = deviation.data.WeekCalendar.getExamType(week);
        if (examType == deviation.model.ExamType.BASELINE) {
            for (Student student : allStudents) {
                student.setLastTotalScore(student.getTotalScore());
            }
        }

        // ============================================
        // 执行顺序 7：NPC行为更新
        // ============================================
        for (Student student : allStudents) {
            if (!student.isPlayer() && student.getCurrentPlan() != null) {
                NpcEngine.applyNpcReactionToPlayer(student, getPlayer(), week, randomContext.get(RandomChannel.NPC_REACTION));
            }
        }

        // ============================================
        // 执行顺序 8：身份权重更新
        // ============================================
        if (getPlayer() != null) {
            IdentityEngine.updateIdentityWeights(getPlayer(), randomContext.get(RandomChannel.IDENTITY));
        }

        // ============================================
        // 执行顺序 9：信息解锁推进（NPC 可见性提升）
        // ============================================
        InformationUnlockEngine.processWeek(gameState, week);

        // ============================================
        // 执行顺序 10：NPC 学业推进结算
        // ============================================
        NpcAcademicSimulator.simulateAll(allStudents, week, randomContext.get(RandomChannel.NPC_ACADEMIC));

        // ============================================
        // 执行顺序 11：排名更新
        // ============================================
        CompetitionRankingService.updateAll(allStudents);

        // ============================================
        // 执行顺序 12：关系更新
        // ============================================
        RelationshipEngine.updateRelationships(gameState, week, randomContext.get(RandomChannel.RELATIONSHIP));

        // ============================================
        // 执行顺序 13：世界响应
        // ============================================
        if (getPlayer() != null) {
            WorldResponseEngine.updateWorldResponse(getPlayer(), week, randomContext.get(RandomChannel.WORLD_RESPONSE));
        }

        // ============================================
        // 执行顺序 14：叙事记忆（必须在排名和世界响应之后）
        // ============================================
        if (getPlayer() != null) {
            NarrativeMemoryEngine.checkAndRecordMemories(getPlayer(), week);
        }

        // ============================================
        // 执行顺序 15：规则系统触发
        // ============================================
        // TODO: ruleEngine 需要适配 processWeek 调用链

        // ============================================
        // 执行顺序 16：消费 Rule 产生的 pending 事件（明确 getAndClear，不空处理再清空）
        // ============================================
        List<deviation.action.ActionEvent> events = ruleEngine.getAndClearActionEvents();
        for (deviation.action.ActionEvent event : events) {
            gameState.addGameLog("[RuleEvent] " + event.getEventType());
        }
    }

    /**
     * 兼容性方法（内部调用 advance）
     */
    public void processCurrentWeek() {
        advance(0.0);
    }

    public void processCurrentWeek(double efficiencyBonus) {
        advance(efficiencyBonus);
    }

    // ==================== 测试方法 ====================

    public void runPhase2Test() {
        deviation.test.structural.Phase2Test.run(this);
    }

    public void runBehaviorLoopTest() {
        deviation.test.structural.BehaviorLoopTest.run(this);
    }

    public void runCrossSystemContainmentTest() {
        deviation.test.structural.CrossSystemContainmentTest.run(this);
    }
}
