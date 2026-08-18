package deviation.ui;

import deviation.ui.Style;
import deviation.ui.UnifiedScrollController;
import deviation.data.WeekCalendar;
import deviation.events.GameEvent;
import deviation.events.GameEventBus;
import deviation.model.*;
import deviation.model.UnifiedNode;
import deviation.model.NodeConverter;
import deviation.engine.GrowthTreeEngine;
import deviation.engine.MethodTreeEngine;
import deviation.engine.ObservationTreeEngine;
import deviation.engine.FeedbackEngine;
import deviation.engine.WorldResponseEngine;
import deviation.engine.RelationshipEngine;
import deviation.engine.PredictionEngine;
import deviation.engine.BeliefEngine;
import deviation.engine.InformationPresentationEngine;
import deviation.engine.GameEngine;
import deviation.core.GameContext;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.geometry.HPos;
import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseButton;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.Scene;
import javafx.application.Platform;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.animation.PauseTransition;
import javafx.util.Duration;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ViewFactory {

    private ComboBox<String> mainSubjectCombo;
    private ComboBox<String> keepSubjectCombo;
    private ComboBox<String> weakSubjectCombo;
    private ComboBox<String> lifeModeCombo;
    private ComboBox<String> strategyCombo;
    private ComboBox<String> growthNodeCombo;
    private Button advanceButton;
    private Label examIndicator;
    private HBox examBlock;

    private TableView<SubjectRow> subjectTable;
    private ScrollPane rankScrollPane;
    private VBox rowsContainer;
    private TextArea logArea;
    private TextArea fullLogArea;
    private TextArea npcChangeArea;

    private Label weekLabel;
    private Label weekTypeLabel;

    private VBox totalScoreBlock;
    private VBox classRankBlock;
    private VBox schoolRankBlock;
    private VBox fatigueBlock;
    private VBox emotionBlock;
    private VBox confidenceBlock;
    private VBox consistencyBlock;
    private VBox identityBlock;
    private VBox classroomBlock;
    private VBox teacherBlock;
    private VBox familyBlock;
    private VBox teacherRelationshipBlock;
    private VBox rivalRelationshipBlock;
    private VBox familyRelationshipBlock;

    private Label fatigueWarn;
    private Label emotionWarn;
    private Label consistencyWarn;

    private Label judgmentHintLabel;

    private boolean logExpanded = false;
    private StringBuilder fullLogText = new StringBuilder();

    /** UI 事务锁：所有 mutation 必须包裹在事务中 */
    private volatile boolean uiTransactionActive = false;
    /** bootstrap 是否已释放 */
    private volatile boolean bootstrapReleased = false;

    private String latestFeedbackText = "";
    private VBox logPanel;
    private Label logSummaryLabel;
    private Button logToggleButton;

    private TabPane mainTabPane; // 主导航 TabPane
    private Node timetablePanel; // 周课表面板（延迟构建）
    private GridPane timetableGrid; // 课表格子（用于刷新）
    private ComboBox<Integer> timetableWeekSelector; // 周选择器（用于刷新触发）
    private Runnable timetableRebuildGrid; // 课表重建逻辑（用于刷新）
    private boolean timetableRebuilding = false; // 防止重复渲染
    private boolean timetableUpdatingCombo = false; // 防止 programmatic setValue 触发 onAction
    private volatile int renderVersion = 0; // 渲染版本号（防抖系统：防止旧 render 覆盖新 render）
    private Label growthSummaryLabel;
    private Label growthNodeLabel;
    private Label growthProgressLabel;
    private Label growthStatusLabel;
    private Label growthHintLabel;
    private GrowthTreeEngine growthTreeEngine;
    private MethodTreeEngine methodTreeEngine;
    private ObservationTreeEngine observationTreeEngine;
    private PredictionEngine predictionEngine;
    private BeliefEngine beliefEngine;
    private InformationPresentationEngine presentationEngine;
    private String selectedMethodNodeId = "M_SWCX";
    private Student player;
    private int currentWeek = 1;
    private VBox subjectPanel;
    private BorderPane cognitiveTreePane;
    private String currentViewMode = "main";
    private String treeType = "observation"; // "observation" 或 "method"
    private boolean rightPanelHidden = false;
    private int lastExamWeek = -1;
    private String lastExamName = "";
    private List<Student> lastExamStudents = null;
    private Button viewLastScoreBtn;
    
    // 认知树当前 UI 引用（供 InteractionRouter 回调使用）
    private Group currentTreeCanvasContent;
    private VBox currentTreeDetailPanel;
    private javafx.scene.control.ScrollPane currentTreeDetailScrollPane;
    private GameEngine engine;          // engine 引用（周末决策页需要）
    private StackPane rootStackPane;    // RootStackPane 架构：主 UI + Modal 层
    private BorderPane mainUI;          // 主 UI 层（原 root BorderPane）
    private Runnable currentTreeRenderFn;
    private java.util.function.Supplier<List<UnifiedNode>> currentTreeNodesSupplier;
    private java.util.function.BiFunction<List<UnifiedNode>, String, UnifiedNode> currentTreeFindNodeById;
    private java.util.function.Consumer<String> currentTreeShowDetail;
    private ToggleButton currentDrawerToggleBtn;
    private String[] currentTreeTypeRef = new String[]{"observation"};
    private VBox currentTreeFocusFeedback;
    private Label currentTreeFocusFeedbackLabel;
    private VBox currentTreeDrawer;
    private HBox currentTreeDrawerHeader;
    
    // 渲染帧计数器（用于控制进度刷新频率）
    private long lastProgressRenderFrame = 0;
    
    // 认知树唯一 viewport 实例（生命周期级，Tab 切换不重建）
    private Pane cognitiveTreeViewport;
    private Pane cognitiveTreeCanvasPane;
    private Group cognitiveTreeCanvasContentGroup;
    private VBox cognitiveTreeDrawer;
    private HBox cognitiveTreeDrawerHeader;
    private VBox cognitiveTreeDetailPanel;
    private BorderPane cognitiveTreeCenterLayout;
    
    // 缩放/拖拽状态（属于唯一 viewport 实例）
    private double cognitiveTreeScale = 1.0;
    private double cognitiveTreeTranslateX = 0.0;
    private double cognitiveTreeTranslateY = 0.0;
    
    // 冻结的 viewport 中心锚点（初始化时计算一次，不随 layout 变化）
    private double cognitiveTreeFixedCenterX = 0.0;
    private double cognitiveTreeFixedCenterY = 0.0;
    
    /** 点击弹跳动画辅助方法 */
    private void applyClickBounce(javafx.scene.layout.VBox card, boolean isFocused, boolean isHovered, String basePadding) {
        // scale 1.03 → 1.0 回弹
        card.setScaleX(1.03);
        card.setScaleY(1.03);
        javafx.animation.ScaleTransition clickBounce = new javafx.animation.ScaleTransition(
            javafx.util.Duration.millis(150), card);
        clickBounce.setToX(1.0);
        clickBounce.setToY(1.0);
        clickBounce.play();
        
        // 白色边框轻闪一次 → 恢复原样式
        String clickStyle = "-fx-background-color: #303038; -fx-border-color: #FFFFFF; -fx-border-width: 2; -fx-padding: " + basePadding + "; -fx-background-radius: 8; -fx-border-radius: 8; -fx-effect: dropshadow(glow, rgba(255,255,255,0.6), 15, 0.5, 0, 0);";
        card.setStyle(clickStyle);
        javafx.animation.PauseTransition flashReset = new javafx.animation.PauseTransition(
            javafx.util.Duration.millis(100));
        flashReset.setOnFinished(ev -> card.setStyle(
            isFocused ? "-fx-background-color: #282830; -fx-border-color: #FFFFFF; -fx-border-width: 2; -fx-padding: " + basePadding + "; -fx-background-radius: 8; -fx-border-radius: 8; -fx-effect: dropshadow(glow, rgba(255,255,255,0.4), 12, 0.4, 0, 0);"
                      : "-fx-background-color: " + (isHovered ? "#242424" : "#1E1E1E") + "; -fx-border-color: " + (isHovered ? "#D8D8D8" : "#C0C0C0") + "; -fx-border-width: 1.5; -fx-padding: " + basePadding + "; -fx-background-radius: 8; -fx-border-radius: 8;"));
        flashReset.play();
    }
    
    /**
     * 绑定 UIEffectDispatcher 回调（使用当前实例字段）
     * 在每次 buildCognitiveTreePage() 完成后调用
     */
    private void bindRouterCallbacks() {
        // 重置旧回调
        InteractionRouter.getInstance().resetCallbacks();
        
        // 绑定 UI 效果分发器回调
        UIEffectDispatcher dispatcher = UIEffectDispatcher.getInstance();
        
        // 强制刷新树回调
        dispatcher.setForceRefreshTreeCallback(() -> {
            System.out.println("[TRACE] ViewFactory.forceRefreshTreeCallback START");
            System.out.println("[Render] start rebuild tree");
            System.out.println("[TRACE] currentTreeRenderFn=" + (this.currentTreeRenderFn != null ? "SET" : "NULL") 
                + ", currentTreeCanvasContent=" + (this.currentTreeCanvasContent != null ? "SET" : "NULL"));
            
            if (this.currentTreeRenderFn != null && this.currentTreeCanvasContent != null) {
                System.out.println("[Render] currentTreeCanvasContent hashCode=" 
                    + this.currentTreeCanvasContent.hashCode());
                // 使用 Platform.runLater 延迟重建，确保当前点击事件完全处理完
                // 避免 UI 重建与点击事件的时序竞争
                javafx.application.Platform.runLater(() -> {
                    System.out.println("[Render] clear UI container (children=" 
                        + this.currentTreeCanvasContent.getChildren().size() + ")");
                    // 先清空，然后重建
                    this.currentTreeCanvasContent.getChildren().clear();
                    this.currentTreeRenderFn.run();
                    int newCount = this.currentTreeCanvasContent.getChildren().size();
                    System.out.println("[Render] rendering nodes = " + newCount);
                    System.out.println("[Render] attach completed");
                    System.out.println("[TRACE] ViewFactory.forceRefreshTreeCallback DONE, children=" + newCount);
                    // 重建完成后强制刷新布局，确保下次点击命中正确
                    this.currentTreeCanvasContent.requestLayout();
                    System.out.println("[Render] layout forced after rebuild");
                });
            } else {
                System.out.println("[TRACE] FAIL: renderFn=" + (this.currentTreeRenderFn != null ? "SET" : "NULL") 
                    + ", canvasContent=" + (this.currentTreeCanvasContent != null ? "SET" : "NULL"));
            }
        });
        
        // 强制打开详情面板回调（两态模型：EXPANDED）
        dispatcher.setForceOpenDetailPanelCallback(nodeId -> {
            System.out.println("[UIEffect] forceOpenDetailPanel for nodeId=" + nodeId);
            if (this.currentTreeDetailPanel != null && this.currentDrawerToggleBtn != null) {
                VBox drawer = this.currentTreeDrawer;
                if (drawer != null) {
                    // EXPANDED 状态：添加 ScrollPane 到 drawer
                    if (!drawer.getChildren().contains(this.currentTreeDetailScrollPane)) {
                        drawer.getChildren().add(this.currentTreeDetailScrollPane);
                    }
                    drawer.setMaxWidth(320);
                    drawer.setPrefWidth(320);
                    System.out.println("[UIEffect] drawer set to EXPANDED state (320px)");
                }
                this.currentDrawerToggleBtn.setText("<");
                this.currentDrawerToggleBtn.setSelected(true);
                System.out.println("[UIEffect] detail panel opened (EXPANDED)");
            } else {
                System.out.println("[UIEffect][ERROR] detailPanel=" + this.currentTreeDetailPanel 
                    + ", drawerToggle=" + this.currentDrawerToggleBtn);
            }
        });
        
        // 强制关闭详情面板回调（两态模型：COLLAPSED）
        dispatcher.setForceCloseDetailPanelCallback(nodeId -> {
            System.out.println("[UIEffect] forceCloseDetailPanel for nodeId=" + nodeId);
            if (this.currentTreeDetailPanel != null && this.currentDrawerToggleBtn != null) {
                VBox drawer = this.currentTreeDrawer;
                if (drawer != null) {
                    // COLLAPSED 状态：从 drawer 移除 ScrollPane
                    drawer.getChildren().remove(this.currentTreeDetailScrollPane);
                    drawer.setMaxWidth(40);
                    drawer.setPrefWidth(40);
                    System.out.println("[UIEffect] drawer set to COLLAPSED state (40px)");
                }
                this.currentDrawerToggleBtn.setText(">");
                this.currentDrawerToggleBtn.setSelected(false);
            }
        });
        
        // 焦点反馈回调（右键点击后更新焦点提示区）
        dispatcher.setShowFocusFeedbackCallback((nodeId, title) -> {
            System.out.println("[UIEffect] showFocusFeedback for: " + title + " (" + nodeId + ")");
            if (this.currentTreeFocusFeedback != null && this.currentTreeFocusFeedbackLabel != null) {
                VBox drawer = this.currentTreeDrawer;
                if (drawer != null) {
                    // 展开 drawer 以显示焦点反馈
                    if (!drawer.getChildren().contains(this.currentTreeFocusFeedback)) {
                        drawer.getChildren().add(this.currentTreeFocusFeedback);
                    }
                    // 确保 ScrollPane 也在（如果需要展开）
                    if (this.currentTreeDetailScrollPane != null && !drawer.getChildren().contains(this.currentTreeDetailScrollPane)) {
                        drawer.getChildren().add(this.currentTreeDetailScrollPane);
                    }
                    drawer.setMaxWidth(320);
                    drawer.setPrefWidth(320);
                    System.out.println("[UIEffect] drawer expanded for focus feedback (320px)");
                }
                // 更新焦点提示文字
                this.currentTreeFocusFeedbackLabel.setText("当前认知焦点：" + title);
                this.currentTreeFocusFeedback.setVisible(true);
                this.currentTreeFocusFeedback.setManaged(true);
                this.currentDrawerToggleBtn.setText("<");
                this.currentDrawerToggleBtn.setSelected(true);
                System.out.println("[UIEffect] focus feedback shown: " + title);
            } else {
                System.out.println("[UIEffect][ERROR] focusFeedback=" + this.currentTreeFocusFeedback + ", focusFeedbackLabel=" + this.currentTreeFocusFeedbackLabel);
            }
        });
        
        // 强制设置详情内容回调（同步执行，确保内容立即填充）
        dispatcher.setForceSetDetailContentCallback((nodeId) -> {
            System.out.println("[UIEffect] forceSetDetailContent for nodeId=" + nodeId);
            if (this.currentTreeShowDetail != null && this.currentTreeDetailPanel != null) {
                this.currentTreeDetailPanel.getChildren().clear();
                this.currentTreeShowDetail.accept(nodeId);
                System.out.println("[UIEffect] detail content set, panel children=" 
                    + this.currentTreeDetailPanel.getChildren().size());
            }
        });
        
        System.out.println("[ViewFactory] UIEffectDispatcher callbacks bound with current UI references");
        dispatcher.logCallbackStatus();
        InteractionRouter.getInstance().logStatus();

        // 注册 DATABASE_RELOADED 监听器 — 热刷新后自动重绘 UI
        deviation.engine.EventBus eventBus = null;
        if (this.gameEngine != null && this.gameEngine.getResearchManager() != null) {
            eventBus = this.gameEngine.getResearchManager().getEventBus();
        }
        if (eventBus != null) {
            final deviation.ui.UIEffectDispatcher dispatcherRef = dispatcher;
            eventBus.subscribe(deviation.engine.GameEventType.DATABASE_RELOADED, (event) -> {
                System.out.println("[DATABASE_RELOADED] 收到事件，版本: " + event.getPayload().get("version"));
                if (this.currentTreeRenderFn != null) {
                    System.out.println("[DATABASE_RELOADED] 强制刷新树 UI");
                    this.currentTreeRenderFn.run();
                }
                if (this.currentTreeDetailPanel != null) {
                    System.out.println("[DATABASE_RELOADED] 清空详情面板（下次点击时重新渲染）");
                    this.currentTreeDetailPanel.getChildren().clear();
                }
            });
        }
    }
    
    // 大画布相关
    private Pane canvasPane;
    private Group canvasContent;
    private double canvasScale = 1.0;
    private double canvasTranslateX = 0.0;
    private double canvasTranslateY = 0.0;
    private boolean isDraggingCanvas = false;
    private double dragStartX = 0.0;
    private double dragStartY = 0.0;
    
    // 右侧抽屉相关
    private VBox detailPanel;
    private ToggleButton drawerToggleBtn;
    private GrowthNode selectedDetailNode;

    private BorderPane root;
    private Scene scene; // Scene 引用（用于验证 Root 一致性）
    private VBox centerContainer;
    private VBox rightPanelNode;
    private boolean rightPanelBuilt = false;
    private VBox fullLogPanel;

    private static final String STYLE_STAT_BLOCK =
        "-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1;";
    private static final String STYLE_STAT_BLOCK_WARN =
        "-fx-background-color: #2A1E22; -fx-border-color: #5A3040; -fx-border-width: 1;";
    private static final String STYLE_STAT_BLOCK_EXAM =
        "-fx-background-color: #1E1C2C; -fx-border-color: #5A4C80; -fx-border-width: 1.5;";
    private static final String NAV_BTN =
        "-fx-background-color: #1E202A; -fx-text-fill: #9BA0B5; -fx-font-size: 13px; -fx-font-weight: bold; "
        + "-fx-padding: 6 16 6 16; -fx-background-radius: 0; -fx-border-color: #3A3D52; -fx-border-width: 0 0 1 0;";
    private static final String NAV_BTN_ON =
        "-fx-background-color: #1E2335; -fx-text-fill: #4C8DFF; -fx-font-size: 13px; -fx-font-weight: bold; "
        + "-fx-padding: 6 16 6 16; -fx-background-radius: 0; -fx-border-color: #4C8DFF; -fx-border-width: 0 0 2 0;";

    private static final String TOGGLE_BTN =
        "-fx-background-color: #1E2335; -fx-text-fill: #E8EAF2; -fx-font-size: 11px; -fx-font-weight: bold; "
        + "-fx-padding: 4 12 4 12; -fx-background-radius: 2; -fx-border-color: #4C8DFF; -fx-border-width: 1;";
    private static final String TOGGLE_BTN_HOVER =
        "-fx-background-color: #283250; -fx-text-fill: #FFFFFF; -fx-font-size: 11px; -fx-font-weight: bold; "
        + "-fx-padding: 4 12 4 12; -fx-background-radius: 2; -fx-border-color: #7AB4FF; -fx-border-width: 1;";

    private static final double LOG_BOTTOM_H = 220;

    // 节点详情：分四段存储 [简介, 效果, 数值效果, 代价]
    private static final Map<String, String[]> NODE_DETAILS = new HashMap<>();
    static {
        // 观察系 - 《回声层》
        NODE_DETAILS.put("ECHO_DUST", new String[]{
            "一切轨迹，最初都像落在纸上的尘。",
            "解锁每周成长日志（基础版）和学习行为记录。",
            "行为记录准确率+15%，一致性成长效率+5%",
            ""
        });
        NODE_DETAILS.put("ECHO_CROWD", new String[]{
            "在排名之外，你第一次意识到别人也在移动。",
            "解锁班级基础动态视图，可看到NPC总分变化箭头。",
            "NPC行为识别率+10%，风险警报触发提前1次判定",
            ""
        });
        NODE_DETAILS.put("ECHO_RIPPLE", new String[]{
            "你开始明白，成绩从来不是一个点。",
            "成绩由单次分数扩展为趋势记录，解锁个人成绩折线图。",
            "考试预测误差-8%，情绪波动降低+5%",
            ""
        });
        NODE_DETAILS.put("ECHO_SIDE_PROFILE", new String[]{
            "你终于看清，有人正在你视线边缘加速。",
            "解锁班级上升者提示，每周自动标记1名高风险竞争者。",
            "关键对手识别率+20%，自信下降速度-5%",
            ""
        });
        NODE_DETAILS.put("ECHO_BLANK_SPACE", new String[]{
            "有些异常，不出现在成绩单上。",
            "解锁异常周提示（状态异常、学习断层等）。",
            "崩溃预警提前1周，疲劳失控概率-6%",
            ""
        });
        NODE_DETAILS.put("ECHO_BACKFLOW", new String[]{
            "结果第一次开始解释自己。",
            "考试后解锁行为回溯，可查看本次成绩主要影响因子。",
            "错误决策概率-12%，周策略收益+8%",
            ""
        });
        NODE_DETAILS.put("ECHO_SHIFT", new String[]{
            "真正拉开差距的，往往不是努力。",
            "解锁NPC成长轨迹预测。",
            "对手趋势预测准确率+18%，排名波动容忍度+5%",
            ""
        });
        NODE_DETAILS.put("ECHO_DISTORTION", new String[]{
            "当所有人都在前进，静止的人反而最明显。",
            "解锁班级生态结构视图，NPC分层显示（爆发/稳定/崩溃）。",
            "周策略成功率+10%，情绪异常识别+15%",
            ""
        });
        NODE_DETAILS.put("ECHO_DARK_VARIABLE", new String[]{
            "决定结果的东西，从不直接出现。",
            "解锁隐藏影响标签（压力、家庭、波动等）。",
            "风险预警准确率+25%，情绪损耗降低+8%",
            ""
        });
        NODE_DETAILS.put("ECHO_STRUCTURE", new String[]{
            "你不再观察别人，你开始观察规则。",
            "解锁完整行为因果链，可预估班级未来趋势。",
            "周决策有效率+15%，排名预测误差-20%，崩溃规避率+12%",
            "情绪消耗+5%"
        });
        NODE_DETAILS.put("ECHO_STATIC_HYPOTHESIS", new String[]{
            "所有判断，本质上都建立在误差之上。",
            "解锁预测置信区间，所有预测附带可信度提示。",
            "错误判断惩罚-15%，极端决策概率-10%",
            ""
        });
        
        // 方法系 - 《拆解法则》
        NODE_DETAILS.put("M_FIRST_PAGE", new String[]{
            "你第一次不再只是翻开书。",
            "解锁学习模式细分（预习 / 听课 / 刷题 / 复盘）。",
            "学习效率 +5%，无效学习概率 -8%",
            ""
        });
        NODE_DETAILS.put("M_FRAGMENT", new String[]{
            "完整的东西，往往从切开开始。",
            "学科拆分为模块学习（概念 / 题型 / 易错）。",
            "单科掌握成长 +8%，遗忘增长 -5%",
            ""
        });
        NODE_DETAILS.put("M_OLD_TRACE", new String[]{
            "错误如果不被留下，它会回来。",
            "解锁错题记录。",
            "同类错误重复率 -12%，熟练度成长 +5%",
            ""
        });
        NODE_DETAILS.put("M_SECTION", new String[]{
            "你开始知道哪里该用力。",
            "每周可设置：主攻科、保底科。",
            "主攻科效率 +15%，保底科退步概率 -8%",
            ""
        });
        NODE_DETAILS.put("M_REWRITE", new String[]{
            "真正的进步，往往像重复。",
            "错题进入复训池。",
            "错题转化率 +20%，考试稳定性 +5%",
            ""
        });
        NODE_DETAILS.put("M_FORK", new String[]{
            "时间从来不够，所以必须舍弃。",
            "每周解锁第三学习位：风险科。",
            "风险科爆发成长 +18%，疲劳增长 +6%",
            "高压周更容易触发状态波动"
        });
        NODE_DETAILS.put("M_INERTIA", new String[]{
            "重复开始自己推动自己。",
            "连续相同学习策略获得连锁加成。",
            "连续2周同策略效率 +10%，一致性成长 +12%",
            ""
        });
        NODE_DETAILS.put("M_SKIP_NEAR", new String[]{
            "有时眼前的问题，不值得解决。",
            "可主动放弃某些低收益内容。",
            "时间利用率 +15%，部分科目短期基础分 -3%",
            ""
        });
        NODE_DETAILS.put("M_BEYOND_MODEL", new String[]{
            "题目第一次不再是题目。",
            "解锁题型抽象系统。",
            "新题适应率 +20%，临场发挥 +8%",
            ""
        });
        NODE_DETAILS.put("M_REHEAT", new String[]{
            "旧错误被重新送回火里。",
            "历史错误再次激活训练。",
            "长期遗忘率 -18%，掌握度成长 +10%",
            ""
        });
        NODE_DETAILS.put("M_METHOD_WEIGHTLESS", new String[]{
            "你终于不再依赖某一种方法。",
            "每周允许中途切换一次学习策略，无损失。",
            "周策略容错 +20%，临场波动 -10%，学习效率 +10%",
            ""
        });
        NODE_DETAILS.put("M_NO_GUIDANCE", new String[]{
            "你开始建立自己的标准。",
            "系统推荐权重下降，玩家自定义权重提高。",
            "自定义策略收益 +18%，错误策略惩罚 +8%",
            "高自由，高风险"
        });
    }

    public static void applyStylesheet(Scene scene) {
        scene.getStylesheets().clear();
        String b64 = Base64.getEncoder().encodeToString(
            Style.TABLE_CSS.getBytes(StandardCharsets.UTF_8));
        scene.getStylesheets().add("data:text/css;base64," + b64);
    }

    public void setScene(Scene scene) {
        this.scene = scene;
    }

    /** Phase UI: 获取根容器（用于浮层叠加） */
    public StackPane getRoot() {
        return rootStackPane;
    }

    public StackPane buildRoot() {
        rootStackPane = new StackPane();
        rootStackPane.setStyle("-fx-background-color: #111217;");

        // 先初始化所有需要的组件（即使不显示），避免NPE
        buildRightPanel();
        buildCenterArea();
        buildLogPanel();

        // 主 UI 层（原 BorderPane 结构）
        mainUI = new BorderPane();
        mainUI.setStyle(Style.CSS_MAIN);
        mainUI.setPadding(new Insets(0, 0, 0, 0));
        mainUI.setSnapToPixel(true);

        // 顶部状态栏 + 右上角轨迹日志按钮
        mainUI.setTop(buildTopBar());

        // 中心内容区：Tab
        TabPane tabPane = buildTabPane();
        mainUI.setCenter(tabPane);

        // Layer 1: 主 UI
        rootStackPane.getChildren().add(mainUI);

        // Layer 2: Modal 层（空，按需创建）
        // Modal 通过 openModal() 添加到 rootStackPane

        return rootStackPane;
    }

    // ======================== TOP: STATUS BAR (HUD) ========================
    private VBox predictionConfidenceBlock;
    private VBox uncertaintyLevelBlock;
    
    private Node buildStatusBar() {
        HBox outer = new HBox(12);
        outer.setStyle("-fx-background-color: #111217; -fx-border-color: #3A3D52; -fx-border-width: 0 0 1 0;");
        outer.setPadding(new Insets(10, 14, 10, 14));
        outer.setAlignment(Pos.CENTER_LEFT);

        weekLabel = new Label("第 1 周 / 20");
        weekLabel.setStyle("-fx-text-fill: #4C8DFF; -fx-font-weight: bold; -fx-font-size: 14px;");

        weekTypeLabel = new Label("入学适应");
        weekTypeLabel.setStyle("-fx-text-fill: #B0B5CC; -fx-font-size: 12px;");

        Separator sep1 = vertSep();

        totalScoreBlock = makeStatBlock("总分", "0");
        classRankBlock = makeStatBlock("班排", "第6名");
        schoolRankBlock = makeStatBlock("校排", "第300名");
        
        predictionConfidenceBlock = makeStatBlock("可信度", "40%");
        predictionConfidenceBlock.setPadding(new Insets(6, 12, 6, 12));
        
        uncertaintyLevelBlock = makeStatBlock("不确定性", "高");
        uncertaintyLevelBlock.setPadding(new Insets(6, 12, 6, 12));

        Separator sep2 = vertSep();

        HBox fatigueWrapper = makeStatBlockW("疲劳", "30", "高风险");
        fatigueBlock = (VBox) fatigueWrapper.getChildren().get(0);
        fatigueWarn = (Label) fatigueBlock.getChildren().get(2);
        fatigueWarn.setTextFill(Style.ACCENT_RED);

        HBox emotionWrapper = makeStatBlockW("情绪", "55", "低情绪");
        emotionBlock = (VBox) emotionWrapper.getChildren().get(0);
        emotionWarn = (Label) emotionBlock.getChildren().get(2);
        emotionWarn.setTextFill(Style.ACCENT_YELLOW);

        confidenceBlock = makeStatBlock("自信", "50");

        Separator sep3 = vertSep();

        // 人格轨迹展示块
        identityBlock = makeStatBlock("人格", "未固化");
        identityBlock.setPadding(new Insets(6, 16, 6, 16));

        Separator sep4 = vertSep();

        examBlock = new HBox(4);
        examBlock.setAlignment(Pos.CENTER);
        examBlock.setStyle(STYLE_STAT_BLOCK_EXAM);
        examBlock.setPadding(new Insets(4, 10, 4, 10));
        examIndicator = new Label("本周有考试");
        examIndicator.setStyle("-fx-text-fill: #B0A0DC; -fx-font-size: 12px; -fx-font-weight: bold;");
        examBlock.getChildren().add(examIndicator);
        examBlock.setVisible(false);
        examBlock.setManaged(false);

        outer.getChildren().addAll(
                weekLabel, weekTypeLabel, sep1,
                totalScoreBlock, classRankBlock, schoolRankBlock, predictionConfidenceBlock, uncertaintyLevelBlock, sep2,
                fatigueWrapper, emotionWrapper, confidenceBlock, sep3, identityBlock, sep4, examBlock);
        return outer;
    }

    // ======================== TOP: TOP BAR (HUD + LOG BUTTON) ========================
    private Node buildTopBar() {
        BorderPane topBar = new BorderPane();
        topBar.setStyle("-fx-background-color: #111217; -fx-border-color: #3A3D52; -fx-border-width: 0 0 1 0;");

        // 左边：状态栏
        Node statusBar = buildStatusBar();
        topBar.setLeft(statusBar);

        // 右边：轨迹日志按钮（受 env_change_record 功能门控）
        HBox rightBox = new HBox(10);
        rightBox.setAlignment(Pos.CENTER_RIGHT);
        rightBox.setPadding(new Insets(10, 14, 10, 14));

        Button logButton = new Button("📜 轨迹日志");
        logButton.setStyle("-fx-background-color: #2A2D3E; -fx-text-fill: #E8EAF2; -fx-font-size: 13px; -fx-font-weight: bold; -fx-background-radius: 4; -fx-padding: 8 16 8 16;");
        logButton.setOnAction(e -> {
            // Feature Gate: 环境变化记录未解锁时，不打开日志窗口
            if (gameEngine != null && gameEngine.getFeatureGate() != null 
                    && !gameEngine.getFeatureGate().isEnvChangeRecordEnabled()) {
                System.out.println("[FeatureGate] 轨迹日志锁定：env_change_record 未解锁");
                return;
            }
            openLogWindow();
        });
        rightBox.getChildren().add(logButton);
        topBar.setRight(rightBox);

        return topBar;
    }

    // ======================== CENTER: TAB PANE ========================
    private TabPane buildTabPane() {
        TabPane tabPane = new TabPane();
        tabPane.setStyle("-fx-background-color: #111217; -fx-tab-min-width: 110; -fx-control-inner-background: #161722; -fx-border-color: #3A3D52; -fx-border-width: 0 0 1 0;");
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // 学习页（默认页）
        Label studyLabel = new Label("📚 学习");
        studyLabel.setStyle("-fx-text-fill: #4C8DFF; -fx-font-weight: bold; -fx-font-size: 13px;");
        Tab studyTab = new Tab();
        studyTab.setGraphic(studyLabel);
        studyTab.setContent(buildStudyPage());
        studyTab.setStyle("-fx-background-color: #1E202A; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 0 0;");

        // 人格页
        Label identityLabel = new Label("🧠 人格");
        identityLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-weight: bold; -fx-font-size: 13px;");
        Tab identityTab = new Tab();
        identityTab.setGraphic(identityLabel);
        identityTab.setContent(buildIdentityPage());
        identityTab.setStyle("-fx-background-color: #1E202A; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 0 0;");

        // 世界页
        Label worldLabel = new Label("🌍 世界");
        worldLabel.setStyle("-fx-text-fill: #B0A0DC; -fx-font-weight: bold; -fx-font-size: 13px;");
        Tab worldTab = new Tab();
        worldTab.setGraphic(worldLabel);
        worldTab.setContent(buildWorldPage());
        worldTab.setStyle("-fx-background-color: #1E202A; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 0 0;");
        
        // 认知树Tab - 每次切换都完全销毁重建
        Label treeLabel = new Label("🌳 认知树");
        treeLabel.setStyle("-fx-text-fill: #4CD0FF; -fx-font-weight: bold; -fx-font-size: 13px;");
        Tab treeTab = new Tab();
        treeTab.setGraphic(treeLabel);
        // 先设置为 null，等 engine 注入后第一次切换时才构建
        treeTab.setContent(null);
        treeTab.setStyle("-fx-background-color: #1E202A; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 0 0;");

        // 记忆页
        Label memoryLabel = new Label("📖 记忆");
        memoryLabel.setStyle("-fx-text-fill: #FF9800; -fx-font-weight: bold; -fx-font-size: 13px;");
        Tab memoryTab = new Tab();
        memoryTab.setGraphic(memoryLabel);
        memoryTab.setContent(buildMemoryPage());
        memoryTab.setStyle("-fx-background-color: #1E202A; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 0 0;");

        // Tab切换监听器 - 单一 viewport 模型：首次构建后缓存，后续只刷新内容
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == treeTab) {
                System.out.println("[Tab切换] 切换到认知树Tab");
                if (cachedCognitiveTreePage == null) {
                    System.out.println("[Tab切换] 首次构建认知树页面");
                    newTab.setContent(buildCognitiveTreePage());
                } else {
                    System.out.println("[Tab切换] 复用已有 viewport 实例，刷新内容");
                    // 只刷新内容，不重建容器
                    bindRouterCallbacks();
                    if (this.currentTreeRenderFn != null) {
                        this.currentTreeRenderFn.run();
                    }
                }
            }
        });

        tabPane.getTabs().addAll(studyTab, identityTab, worldTab, treeTab, memoryTab);

        // === TabPane 调试日志 ===
        java.util.List<String> tabNames = new java.util.ArrayList<>();
        for (Tab t : tabPane.getTabs()) {
            if (t.getGraphic() instanceof Label) {
                tabNames.add(((Label) t.getGraphic()).getText());
            }
        }
        return tabPane;
    }

    // ======================== TIMETABLE GRID (二维课表) ========================

    private static final class TimetableTheme {
        static final int CELL_HEIGHT = 44;      // 普通课程行高
        static final int HEADER_HEIGHT = 26;     // 星期标题行高
        static final int BREAK_HEIGHT = 22;      // 大课间/午休行高
        static final int TIME_COL_WIDTH = 80;    // 时间轴列宽
        static final int DAY_COL_WIDTH = 120;    // 每天列宽
        static final String GRID_LINE = "#2A2D3A";
        static final String GRID_LINE_THIN = "#1E202A";
        static final String BREAK_BG = "#161720";
        static final String BREAK_TEXT = "#555";
        static final String STUDY_BG = "#222222";
        static final String STUDY_TEXT = "#666";
        static final String STUDY_ARRANGED_TEXT = "#BBB";
        static final String QUIZ_BG = "#2A1818";
        static final String QUIZ_TEXT = "#FF5252";
        static final String FREE_BG = "#2C2818";
        static final String FREE_TEXT = "#FFB74D";
        static final String SCIENCE_BG = "#1A2030";
        static final String SCIENCE_TEXT = "#6AA0FF";
        static final String ARTS_BG = "#2A1A28";
        static final String ARTS_TEXT = "#D080C0";
        static final String HEADER_BG = "#2A2518";
        static final String HEADER_TEXT = "#FFB74D";
        static final String TIME_COL_BG = "#1A1C28";
        static final String TIME_SLOT_TEXT = "#555";
        static final String PERIOD_TEXT = "#777";
        // 字号分层
        static final int FONT_SUBJECT = 13;       // 主课程名
        static final int FONT_TIME = 10;          // 时间文本
        static final int FONT_PERIOD = 11;        // 节次名
        static final int FONT_STUDY_TITLE = 11;   // 自习标题
        static final int FONT_STUDY_SUB = 9;      // 自习副标题
        static final int FONT_UNARRANGED = 10;    // 未安排
        static final int FONT_HEADER = 12;        // 星期标题
    }

    private static final String[] TIMETABLE_TIME_LABELS = {
        "早读", "早测", "第一节", "大课间", "第二节", "第三节", "第四节", "第五节",
        "午休", "下午第一节", "下午第二节", "下午第三节", "下午第四节",
        "晚读", "晚自习①", "晚自习②", "晚自习③"
    };
    private static final String[] TIMETABLE_TIME_RANGES = {
        "07:00-07:15", "07:15-07:50", "07:50-08:30", "08:30-09:00",
        "09:00-09:40", "09:50-10:30", "10:40-11:20", "11:30-12:05",
        "12:05-14:20", "14:20-15:00", "15:10-15:50", "16:00-16:40",
        "16:50-17:35", "18:50-19:05", "19:00-19:55", "20:05-21:00", "21:10-22:05"
    };
    private static final int[] TIMETABLE_BLOCK_INDICES = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16
    };
    private static final boolean[] TIMETABLE_IS_BREAK = {
        false, false, false, true,  false, false, false, false,
        true,  false, false, false, false, false, false, false, false
    };

    // 周课表面板（学习页导航切换用，由 buildCenterArea 的导航按钮触发）
    private Node buildTimetablePanel() {
        VBox root = new VBox(4);
        root.setPadding(new Insets(4, 4, 4, 4));
        root.setStyle("-fx-background-color: #161722;");
        HBox headerBar = new HBox(12);
        headerBar.setAlignment(Pos.CENTER_LEFT);
        headerBar.setPadding(new Insets(2, 4, 2, 4));

        Label weekInfoLabel = new Label();
        weekInfoLabel.setStyle("-fx-text-fill: #AAAAAA; -fx-font-size: 12px; -fx-font-weight: bold;");

        HBox historySelector = new HBox(8);
        historySelector.setAlignment(Pos.CENTER_LEFT);
        Label historyLbl = new Label("历史周:");
        historyLbl.setStyle("-fx-text-fill: #666; -fx-font-size: 10px;");
        ComboBox<Integer> weekSelector = new ComboBox<>();
        weekSelector.setStyle("-fx-background-color: #242632; -fx-text-fill: #CCC; -fx-font-size: 10px;");
        weekSelector.setMaxWidth(70);
        this.timetableWeekSelector = weekSelector;
        if (gameEngine != null && gameEngine.getGameState() != null) {
            java.util.Map<Integer, deviation.school.timetable.WeekTimetable> all = gameEngine.getGameState().getAllTimetables();
            java.util.List<Integer> weeks = new java.util.ArrayList<>(all.keySet());
            java.util.Collections.sort(weeks);
            weekSelector.getItems().addAll(weeks);
            weekSelector.setValue(gameEngine.getGameState().getCurrentWeek());
        }
        historySelector.getChildren().addAll(historyLbl, weekSelector);
        headerBar.getChildren().addAll(weekInfoLabel, historySelector);

        // 二维课表 GridPane
        GridPane grid = new GridPane();
        this.timetableGrid = grid;
        // 防止 JavaFX layout 缓存导致旧 cell 残留
        grid.setCache(false);
        grid.setHgap(0);
        grid.setVgap(0);
        grid.setPadding(new Insets(0, 0, 0, 0));
        grid.setStyle("-fx-background-color: transparent; "
            + "-fx-border-color: " + TimetableTheme.GRID_LINE + "; "
            + "-fx-border-width: 1;");
        grid.setGridLinesVisible(false);

        // === viewport + ScrollPane 结构 ===
        Pane contentRoot = new Pane();
        contentRoot.getChildren().add(grid);

        ScrollPane scrollWrapper = new ScrollPane(contentRoot);
        scrollWrapper.setPannable(false);
        scrollWrapper.setFitToWidth(false);
        scrollWrapper.setFitToHeight(false);
        scrollWrapper.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollWrapper.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollWrapper.setMinWidth(0);
        scrollWrapper.setMinHeight(0);
        scrollWrapper.setStyle("-fx-background-color: #161722; -fx-background: #161722;");
        UnifiedScrollController.install(scrollWrapper);
        // 课表需要横向滚动，不能被 fitToWidth 压缩（install() 会强制设为 true）
        scrollWrapper.setFitToWidth(false);

        // 刷新逻辑：唯一可信数据源 = weekSelector.getValue()，无 fallback
        timetableRebuildGrid = () -> {
            if (timetableRebuilding) return;
            timetableRebuilding = true;
            int myVersion = ++renderVersion; // Phase C: render version guard
            try {
            Integer selectedWeek = weekSelector.getValue();
            if (selectedWeek == null) return;
            deviation.school.timetable.WeekTimetable tt = (gameEngine != null && gameEngine.getGameState() != null) ? gameEngine.getGameState().getWeekTimetable(selectedWeek) : null;
            // Phase C: 如果版本号已过期，跳过渲染（防止旧 render 覆盖新 render）
            if (myVersion != renderVersion) return;
            grid.getChildren().clear();
            grid.getColumnConstraints().clear();
            grid.getRowConstraints().clear();

            if (tt == null) {
                weekInfoLabel.setText("周 " + selectedWeek + " 课表尚未生成");
                Label placeholder = new Label("课表数据不存在");
                placeholder.setStyle("-fx-text-fill: #666; -fx-font-size: 13px;");
                GridPane.setHalignment(placeholder, HPos.CENTER);
                grid.add(placeholder, 0, 0);
                return;
            }

            deviation.school.timetable.WeekType wt = tt.getType();
            weekInfoLabel.setText("周 " + selectedWeek + " | 类型: " + wt.getDisplayName() + " | " + wt.getDescription());

            final String[] dayNames = {"周一", "周二", "周三", "周四", "周五", "周六", "周日"};
            final int TOTAL_DAYS = 7;
            final int ROW_COUNT = TIMETABLE_TIME_LABELS.length;

            // Column constraints: col 0 = time axis, col 1~7 = 7 days (strong fixed width, no shrink)
            ColumnConstraints timeCol = new ColumnConstraints();
            timeCol.setPrefWidth(TimetableTheme.TIME_COL_WIDTH);
            timeCol.setMinWidth(TimetableTheme.TIME_COL_WIDTH);
            timeCol.setMaxWidth(TimetableTheme.TIME_COL_WIDTH);
            grid.getColumnConstraints().add(timeCol);
            for (int c = 0; c < TOTAL_DAYS; c++) {
                ColumnConstraints dayCol = new ColumnConstraints();
                dayCol.setMinWidth(120);
                dayCol.setPrefWidth(150);
                dayCol.setMaxWidth(180);
                dayCol.setHgrow(Priority.NEVER);
                dayCol.setFillWidth(true);
                grid.getColumnConstraints().add(dayCol);
            }

            // Row 0: header row
            RowConstraints headerRow = new RowConstraints();
            headerRow.setPrefHeight(TimetableTheme.HEADER_HEIGHT);
            headerRow.setMinHeight(TimetableTheme.HEADER_HEIGHT);
            headerRow.setMaxHeight(TimetableTheme.HEADER_HEIGHT);
            grid.getRowConstraints().add(headerRow);

            // Header row: time axis corner (empty) + weekday headers
            Label cornerLabel = new Label();
            cornerLabel.setStyle("-fx-background-color: " + TimetableTheme.TIME_COL_BG + "; "
                + "-fx-border-color: " + TimetableTheme.GRID_LINE_THIN + "; "
                + "-fx-border-width: 0 1 1 0;");
            cornerLabel.setPrefWidth(TimetableTheme.TIME_COL_WIDTH);
            cornerLabel.setMinWidth(TimetableTheme.TIME_COL_WIDTH);
            cornerLabel.setMaxWidth(TimetableTheme.TIME_COL_WIDTH);
            cornerLabel.setPrefHeight(TimetableTheme.HEADER_HEIGHT);
            grid.add(cornerLabel, 0, 0);

            for (int d = 0; d < TOTAL_DAYS; d++) {
                Label dayHdr = new Label(dayNames[d]);
                dayHdr.setAlignment(Pos.CENTER);
                dayHdr.setMaxWidth(Double.MAX_VALUE);
                dayHdr.setPrefHeight(TimetableTheme.HEADER_HEIGHT);
                String hdrStyle = d >= 5
                    ? "-fx-text-fill: #B890D8; -fx-font-size: " + TimetableTheme.FONT_HEADER + "px; -fx-font-weight: bold; "
                      + "-fx-background-color: #1A1420; -fx-border-color: #3A2A50; -fx-border-width: 0 1 1 1; -fx-alignment: center;"
                    : "-fx-text-fill: " + TimetableTheme.HEADER_TEXT + "; -fx-font-size: " + TimetableTheme.FONT_HEADER + "px; -fx-font-weight: bold; "
                      + "-fx-background-color: " + TimetableTheme.HEADER_BG + "; -fx-border-color: " + TimetableTheme.GRID_LINE_THIN + "; -fx-border-width: 0 1 1 1; -fx-alignment: center;";
                dayHdr.setStyle(hdrStyle);
                GridPane.setHalignment(dayHdr, HPos.CENTER);
                grid.add(dayHdr, d + 1, 0);
            }

            // === 构建 Sat/Sun 大模块行约束（上午/下午/晚上，各跨多个 row） ===
            // 统计非 break 行总数
            int totalClassRows = 0;
            for (int r = 0; r < ROW_COUNT; r++) {
                if (!TIMETABLE_IS_BREAK[r]) totalClassRows++;
            }
            int rowsPerModule = Math.max(1, totalClassRows / 3); // 每个模块跨的行数

            // Rows 1..ROW_COUNT: time axis labels + cells
            int currentRow = 1; // grid row counter (0 = header)
            int weekendModuleRowStart = -1;
            int weekendClassRowsSeen = 0; // 当前模块内已遇到的 class 行数
            int weekendModuleIdx = 0; // 当前模块索引 (0=上午, 1=下午, 2=晚上)

            for (int r = 0; r < ROW_COUNT; r++) {
                boolean isBreakRow = TIMETABLE_IS_BREAK[r];
                int rowHeight = isBreakRow ? TimetableTheme.BREAK_HEIGHT : TimetableTheme.CELL_HEIGHT;

                RowConstraints rc = new RowConstraints();
                rc.setPrefHeight(rowHeight);
                rc.setMinHeight(rowHeight);
                rc.setMaxHeight(rowHeight);
                grid.getRowConstraints().add(rc);

                // Time axis cell (col 0)
                VBox timeAxisCell = buildTimeAxisCell(TIMETABLE_TIME_LABELS[r], TIMETABLE_TIME_RANGES[r], isBreakRow);
                grid.add(timeAxisCell, 0, currentRow);

                if (isBreakRow) {
                    // Break row: single cell spanning all 7 days
                    Label breakLbl = new Label(TIMETABLE_TIME_LABELS[r]
                        + (r == 3 ? " · 跑操" : " · 午休"));
                    breakLbl.setAlignment(Pos.CENTER);
                    breakLbl.setMaxWidth(Double.MAX_VALUE);
                    breakLbl.setPrefHeight(rowHeight);
                    breakLbl.setStyle("-fx-text-fill: " + TimetableTheme.BREAK_TEXT + "; "
                        + "-fx-font-size: 11px; "
                        + "-fx-background-color: " + TimetableTheme.BREAK_BG + "; "
                        + "-fx-border-color: " + TimetableTheme.GRID_LINE_THIN + "; "
                        + "-fx-border-width: 0 1 1 1; "
                        + "-fx-alignment: center;");
                    GridPane.setColumnSpan(breakLbl, TOTAL_DAYS);
                    GridPane.setHalignment(breakLbl, HPos.CENTER);
                    GridPane.setValignment(breakLbl, VPos.CENTER);
                    grid.add(breakLbl, 1, currentRow);
                } else {
                    // Mon-Fri: normal timetable cells
                    int blockIdx = TIMETABLE_BLOCK_INDICES[r];
                    for (int d = 0; d < 5; d++) {
                        deviation.school.timetable.BlockType type = deviation.school.timetable.BlockType.CLASS;
                        deviation.model.Subject subject = null;

                        if (d < tt.getDays().size()) {
                            deviation.school.timetable.DaySchedule day = tt.getDays().get(d);
                            if (blockIdx >= 0 && blockIdx < day.getBlocks().size()) {
                                deviation.school.timetable.ClassBlock block = day.getBlocks().get(blockIdx);
                                type = block.getType();
                                subject = block.getSubject();
                            }
                        }

                        if (type == deviation.school.timetable.BlockType.STUDY) {
                            subject = null;
                        }

                        Node cell = buildClassCell(subject, type, selectedWeek, d, blockIdx);
                        GridPane.setHgrow(cell, Priority.ALWAYS);
                        GridPane.setValignment(cell, VPos.CENTER);
                        grid.add(cell, d + 1, currentRow);
                    }

                    // === Sat/Sun: 大模块（上午/下午/晚上） ===
                    // 第一个非 break 行开始大模块
                    if (weekendModuleRowStart == -1) {
                        weekendModuleRowStart = currentRow;
                    }

                    weekendClassRowsSeen++;

                    // 模块结束条件：
                    // 第3模块（晚上）：只在课表末尾结束，捕获所有剩余行
                    // 第1/2模块：行数达标 + 下一行不是break时才结束
                    boolean nextIsBreak = (r + 1 < ROW_COUNT && TIMETABLE_IS_BREAK[r + 1]);
                    boolean nextIsEnd = (r + 1 >= ROW_COUNT);
                    
                    boolean moduleFull = weekendModuleIdx < 2 && weekendClassRowsSeen >= rowsPerModule;
                    
                    // 模块2（晚上）只在课表末尾结束
                    boolean shouldEndModule;
                    if (weekendModuleIdx == 2) {
                        shouldEndModule = nextIsEnd;
                    } else {
                        boolean fullAndNoBreakAfter = moduleFull && !nextIsBreak;
                        shouldEndModule = nextIsEnd || fullAndNoBreakAfter;
                    }

                    if (shouldEndModule) {
                        String[] periods = {"上午", "下午", "晚上"};
                        String period = periods[weekendModuleIdx];

                        // 计算大格子实际像素高度（考虑 break 行高度不同）
                        int moduleRowSpan = currentRow - weekendModuleRowStart + 1;
                        int modulePixelHeight = 0;
                        for (int rr = weekendModuleRowStart; rr <= currentRow; rr++) {
                            // rr 是 grid 行索引（0=header），实际 timetablerow = rr - 1
                            int timeRowIdx = rr - 1;
                            int rowH = (timeRowIdx >= 0 && timeRowIdx < ROW_COUNT && TIMETABLE_IS_BREAK[timeRowIdx])
                                ? TimetableTheme.BREAK_HEIGHT
                                : TimetableTheme.CELL_HEIGHT;
                            modulePixelHeight += rowH;
                        }

                        for (int d = 5; d < 7; d++) { // 周六=5, 周日=6
                            Node weekendCell = buildWeekendModuleCell(selectedWeek, d, period, modulePixelHeight);
                            GridPane.setValignment(weekendCell, VPos.CENTER);
                            GridPane.setColumnIndex(weekendCell, d + 1);
                            GridPane.setRowIndex(weekendCell, weekendModuleRowStart);
                            GridPane.setRowSpan(weekendCell, moduleRowSpan);
                            grid.add(weekendCell, d + 1, weekendModuleRowStart);
                        }

                        weekendModuleRowStart = -1;
                        weekendClassRowsSeen = 0;
                        weekendModuleIdx = Math.min(weekendModuleIdx + 1, 2);
                    }
                }
                currentRow++;
            }

            GridPane.setVgrow(grid, Priority.ALWAYS);

            // 网格线始终关闭（周末大方块不需要 grid lines）
            grid.setGridLinesVisible(false);

            // 修复 header z-order：header 添加在最后确保不被 cell 遮挡
            // 先把 header labels 从 GridPane 移除，再重新添加到最后面（z-order 最高）
            List<Label> headerLabels = new java.util.ArrayList<>();
            for (javafx.scene.Node child : new java.util.ArrayList<>(grid.getChildren())) {
                Integer rowIdx = GridPane.getRowIndex(child);
                if (rowIdx != null && rowIdx == 0) {
                    headerLabels.add((Label) child);
                    grid.getChildren().remove(child);
                }
            }
            // 重新添加到最后面（z-order 最高，最后绘制）
            for (Label label : headerLabels) {
                grid.getChildren().add(label);
            }

            // 强制参与 layout pass
            grid.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            grid.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
            grid.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            // 修复：contentRoot/viewport 必须跟随 grid 实际尺寸（防止右侧裁切）
            // 延迟绑定：grid 完成 layout 后才生效
            javafx.application.Platform.runLater(() -> {
                double gw = grid.getWidth();
                double gh = grid.getHeight();
                if (gw > 0 && gh > 0) {
                    contentRoot.setPrefSize(gw, gh);
                }
            });
            } finally { timetableRebuilding = false; }
        };

        weekSelector.setOnAction(e -> {
            // 用户手动切换周：通过 EventBus 发送 WEEK_SELECTED 事件
            if (timetableUpdatingCombo) return;
            Integer selectedWeek = weekSelector.getValue();
            if (selectedWeek != null && eventBus != null) {
                java.util.Map<String, Object> payload = new java.util.HashMap<>();
                payload.put("week", selectedWeek);
                eventBus.emit(GameEvent.WEEK_SELECTED, payload);
            }
            // 本地重建 grid（保持 UI 响应性）
            timetableRebuildGrid.run();
            // 仅在用户主动切换周时重置滚动位置
            javafx.application.Platform.runLater(() -> {
                scrollWrapper.setVvalue(0);
            });
        });

        // === 课表放入 ScrollPane ===
        root.getChildren().setAll(headerBar, scrollWrapper);
        VBox.setVgrow(scrollWrapper, Priority.ALWAYS);

        // === 自定义工业风横向时间轴拖拽条 ===
        Pane hScrollbar = buildTimetableHScrollbar(scrollWrapper, contentRoot, grid);
        root.getChildren().add(hScrollbar);

        // === Scene ready gate：首次 render 必须在 scene attach 之后 ===
        final GridPane finalGrid = grid;
        final ScrollPane finalScrollWrapper = scrollWrapper;

        rootStackPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                javafx.application.Platform.runLater(() -> {
                    timetableRebuildGrid.run();
                });
            }
        });

        // === Runtime attach 校验 ===
        assert finalScrollWrapper.getContent() == contentRoot : "scrollWrapper content mismatch";
        assert contentRoot.getChildren().contains(grid) : "contentRoot does not contain grid";

        return root;
    }

    /**
     * 构建课表底部自定义工业风横向时间轴拖拽条
     * TrackPane + ThumbPane 结构，直接控制 scrollWrapper.hvalue
     */
    private Pane buildTimetableHScrollbar(ScrollPane scrollWrapper, Pane contentRoot, GridPane grid) {
        final double TRACK_HEIGHT = 12;
        final double THUMB_RADIUS = 6;
        final String TRACK_COLOR = "#161722";
        final String THUMB_COLOR = "#2A2D38";
        final String THUMB_HOVER = "#414A5C";
        final String THUMB_PRESSED = "#626D84";

        Pane track = new Pane();
        track.setMinHeight(TRACK_HEIGHT);
        track.setPrefHeight(TRACK_HEIGHT);
        track.setMaxHeight(TRACK_HEIGHT);
        track.setStyle("-fx-background-color: " + TRACK_COLOR + ";");
        track.setPickOnBounds(false);

        Pane thumb = new Pane();
        thumb.setMinHeight(TRACK_HEIGHT);
        thumb.setPrefHeight(TRACK_HEIGHT);
        thumb.setMaxHeight(TRACK_HEIGHT);
        thumb.setStyle("-fx-background-color: " + THUMB_COLOR + "; -fx-background-radius: " + THUMB_RADIUS + ";");
        thumb.setCursor(javafx.scene.Cursor.H_RESIZE);
        thumb.setPickOnBounds(true);

        track.getChildren().add(thumb);
        thumb.toFront();

        // 更新 thumb 宽度和位置
        final boolean[] logging = {true};
        Runnable updateThumb = () -> {
            double contentWidth = grid.getWidth();
            double viewportWidth = scrollWrapper.getViewportBounds().getWidth();

            if (logging[0]) {
                System.out.println("[HSCROLLBAR] contentWidth=" + contentWidth + " viewportWidth=" + viewportWidth);
                logging[0] = false;
            }

            if (contentWidth <= 0 || viewportWidth <= 0 || contentWidth <= viewportWidth) {
                thumb.setVisible(false);
                return;
            }

            thumb.setVisible(true);

            double thumbWidth = Math.max(56, (viewportWidth / contentWidth) * viewportWidth);
            thumb.setPrefWidth(thumbWidth);
            thumb.setMinWidth(thumbWidth);
            thumb.setMaxWidth(thumbWidth);

            double maxTrackMove = viewportWidth - thumbWidth;
            double hvalue = scrollWrapper.getHvalue();
            double thumbX = hvalue * maxTrackMove;
            thumb.setLayoutX(Math.max(0, thumbX));
        };

        // hvalue 变化时反向驱动 thumb 位置
        scrollWrapper.hvalueProperty().addListener((obs, oldVal, newVal) -> {
            updateThumb.run();
        });

        // viewport/content 尺寸变化时更新 thumb
        grid.widthProperty().addListener((obs, oldVal, newVal) -> {
            updateThumb.run();
        });
        scrollWrapper.viewportBoundsProperty().addListener((obs, oldVal, newVal) -> {
            updateThumb.run();
        });

        // === Thumb 拖动逻辑 ===
        final double[] dragStartX = new double[1];
        final double[] dragStartHvalue = new double[1];
        final boolean[] isDragging = {false};

        thumb.setOnMousePressed(e -> {
            System.out.println("[THUMB PRESS] sceneX=" + e.getSceneX());
            dragStartX[0] = e.getSceneX();
            dragStartHvalue[0] = scrollWrapper.getHvalue();
            isDragging[0] = true;
            thumb.setStyle("-fx-background-color: " + THUMB_PRESSED + "; -fx-background-radius: " + THUMB_RADIUS + ";");
            e.consume();
        });

        thumb.setOnMouseReleased(e -> {
            isDragging[0] = false;
            thumb.setStyle("-fx-background-color: " + THUMB_COLOR + "; -fx-background-radius: " + THUMB_RADIUS + ";");
            e.consume();
        });

        thumb.setOnMouseDragged(e -> {
            if (!isDragging[0]) return;

            double contentWidth = grid.getWidth();
            double viewportWidth = scrollWrapper.getViewportBounds().getWidth();

            System.out.println("[THUMB DRAG] sceneX=" + e.getSceneX() + " contentWidth=" + contentWidth + " viewportWidth=" + viewportWidth);

            if (contentWidth <= viewportWidth || viewportWidth <= 0) {
                System.out.println("[THUMB DRAG] SKIP: contentWidth <= viewportWidth");
                return;
            }

            double thumbW = thumb.getWidth();
            double maxTrackMove = viewportWidth - thumbW;
            System.out.println("[THUMB DRAG] maxTrackMove=" + maxTrackMove + " thumbWidth=" + thumbW);

            if (maxTrackMove <= 0) {
                System.out.println("[THUMB DRAG] SKIP: maxTrackMove <= 0");
                return;
            }

            double dx = e.getSceneX() - dragStartX[0];
            double dhvalue = dx / maxTrackMove;
            double newHvalue = dragStartHvalue[0] + dhvalue;
            newHvalue = Math.max(0, Math.min(1, newHvalue));

            System.out.println("[THUMB DRAG] dx=" + dx + " dhvalue=" + dhvalue + " newHvalue=" + newHvalue);
            System.out.println("[THUMB DRAG] hvalue BEFORE=" + scrollWrapper.getHvalue());

            scrollWrapper.setHvalue(newHvalue);

            System.out.println("[THUMB DRAG] hvalue AFTER=" + scrollWrapper.getHvalue());

            e.consume();
        });

        // === Track 点击：跳转到对应位置 ===
        track.setOnMouseClicked(e -> {
            if (e.getTarget() == thumb) return;

            double contentWidth = grid.getWidth();
            double viewportWidth = scrollWrapper.getViewportBounds().getWidth();

            if (contentWidth <= viewportWidth || viewportWidth <= 0) return;

            double maxTrackMove = viewportWidth - thumb.getWidth();
            if (maxTrackMove <= 0) return;

            double clickX = e.getX();
            double halfThumb = thumb.getWidth() / 2;
            double newHvalue = (clickX - halfThumb) / maxTrackMove;
            newHvalue = Math.max(0, Math.min(1, newHvalue));

            scrollWrapper.setHvalue(newHvalue);
            e.consume();
        });

        // === Hover 效果 ===
        thumb.setOnMouseEntered(e -> {
            if (!isDragging[0]) {
                thumb.setStyle("-fx-background-color: " + THUMB_HOVER + "; -fx-background-radius: " + THUMB_RADIUS + ";");
            }
            e.consume();
        });
        thumb.setOnMouseExited(e -> {
            if (!isDragging[0]) {
                thumb.setStyle("-fx-background-color: " + THUMB_COLOR + "; -fx-background-radius: " + THUMB_RADIUS + ";");
            }
            e.consume();
        });

        // 首次 layout 后初始化
        javafx.application.Platform.runLater(updateThumb);

        return track;
    }

    /**
     * 构建周末大模块单元格（课表格子 extended version）
     * 点击打开 OverlayModal 选择周末行动
     */
    private Node buildWeekendModuleCell(int week, int dayIdx, String period, int heightPx) {
        StackPane cell = new StackPane();
        cell.setMinHeight(heightPx);
        cell.setPrefHeight(heightPx);
        cell.setMaxHeight(heightPx);
        cell.setPickOnBounds(true);
        cell.setMouseTransparent(false);

        String dayName = dayIdx == 5 ? "周六" : "周日";

        // 读取指定周的周末行动（修复历史周显示问题）
        PlayerWeekPlanState plan = gameEngine != null ? gameEngine.getGameState().getWeekPlan(week) : null;
        String currentAction = plan != null ? plan.getWeekendAction(dayIdx, period) : null;

        // 继承课表色板，根据行动类型微调
        String bg, text, accent;
        if (currentAction == null) {
            bg = TimetableTheme.STUDY_BG;
            text = TimetableTheme.STUDY_TEXT;
            accent = "#888";
        } else if (currentAction.equals("补觉") || currentAction.equals("自由放松")) {
            bg = "#1A2218";
            text = "#88B878";
            accent = text;
        } else if (currentAction.equals("社交") || currentAction.equals("观察")) {
            bg = TimetableTheme.ARTS_BG;
            text = TimetableTheme.ARTS_TEXT;
            accent = text;
        } else if (currentAction.contains("数学") || currentAction.contains("物理") || currentAction.contains("化学")) {
            bg = TimetableTheme.SCIENCE_BG;
            text = TimetableTheme.SCIENCE_TEXT;
            accent = text;
        } else if (currentAction.contains("语文") || currentAction.contains("英语") || currentAction.contains("历史")) {
            bg = TimetableTheme.ARTS_BG;
            text = TimetableTheme.ARTS_TEXT;
            accent = text;
        } else if (currentAction.contains("生物") || currentAction.contains("地理")) {
            bg = "#1A2218";
            text = "#78B898";
            accent = text;
        } else if (currentAction.contains("政治")) {
            bg = "#241820";
            text = "#C88888";
            accent = text;
        } else {
            bg = TimetableTheme.STUDY_BG;
            text = TimetableTheme.STUDY_ARRANGED_TEXT;
            accent = "#AAA";
        }

        final String finalBg = bg;
        final String finalText = text;
        final String finalAccent = accent;
        final String normalBorder = TimetableTheme.GRID_LINE_THIN;
        final String hoverBg = "#242632";
        final String hoverBorder = "#3A3D52";

        // 简洁背景：纯色 + 薄边框（课表格子风格）
        String baseStyle = "-fx-background-color: " + bg + ";"
            + "-fx-border-color: " + normalBorder + ";"
            + "-fx-border-width: 1;"
            + "-fx-cursor: hand;";

        cell.setStyle(baseStyle);

        // === 内容布局：顶部时段 / 中间行动标题 / 底部提示 ===
        VBox contentBox = new VBox();
        contentBox.setAlignment(Pos.CENTER);
        contentBox.setPadding(new Insets(10, 8, 10, 12));
        contentBox.setSpacing(4);
        contentBox.setMaxWidth(140);

        // --- 顶部：时段标签 ---
        Label periodLabel = new Label(period);
        periodLabel.setStyle(
            "-fx-text-fill: #666;"
            + "-fx-font-family: 'Microsoft YaHei UI';"
            + "-fx-font-size: 11px;"
        );

        // --- 中间：行动标题 ---
        Label actionLabel = new Label(currentAction != null ? currentAction : "未安排");
        String actionStyle =
            "-fx-text-fill: " + text + ";"
            + "-fx-font-family: 'Microsoft YaHei UI';"
            + "-fx-font-size: 13px;";
        actionLabel.setStyle(actionStyle);

        // --- 底部：提示或副标题 ---
        if (currentAction == null) {
            Label hintLabel = new Label("点击安排");
            hintLabel.setStyle(
                "-fx-text-fill: #555;"
                + "-fx-font-family: 'Microsoft YaHei UI';"
                + "-fx-font-size: 10px;"
            );
            contentBox.getChildren().addAll(periodLabel, actionLabel, hintLabel);
        } else {
            String desc = getWeekendActionDesc(currentAction);
            Label descLabel = new Label(desc);
            descLabel.setStyle(
                "-fx-text-fill: #666;"
                + "-fx-font-family: 'Microsoft YaHei UI';"
                + "-fx-font-size: 9px;"
            );
            contentBox.getChildren().addAll(periodLabel, actionLabel, descLabel);
        }

        cell.getChildren().add(contentBox);

        // === 简洁 hover 效果 ===
        final String finalActionStyle = actionStyle;
        cell.setOnMouseEntered(e -> {
            cell.setStyle("-fx-background-color: " + hoverBg + ";"
                + "-fx-border-color: " + hoverBorder + ";"
                + "-fx-border-width: 1;"
                + "-fx-cursor: hand;");
            actionLabel.setStyle(
                "-fx-text-fill: " + finalAccent + ";"
                + "-fx-font-family: 'Microsoft YaHei UI';"
                + "-fx-font-size: 13px;"
            );
        });
        cell.setOnMouseExited(e -> {
            cell.setStyle(baseStyle);
            actionLabel.setStyle(finalActionStyle);
        });

        // 点击：打开周末行动选择弹窗
        cell.setOnMouseClicked(e -> {
            e.consume();
            if (gameEngine == null) return;

            // 检查是否已有弹窗
            boolean hasModal = rootStackPane != null && rootStackPane.getChildren().stream()
                .anyMatch(n -> n.getStyleClass().contains("modal-dimmer") || n.getId() == "modal-root");
            if (hasModal) return;

            // B2: 检查是否可编辑（只有当前周且学期未完成才能编辑）
            int currentWeek = gameEngine.getGameState().getCurrentWeek();
            boolean isTermCompleted = gameEngine.getGameState().isTermCompleted();
            boolean canEdit = (week == currentWeek) && !isTermCompleted;

            if (!canEdit) {
                // 历史周或学期已完成，不打开编辑弹窗
                return;
            }

            // 构建 OverlayModal
            OverlayModal modal = new OverlayModal(
                OverlayModal.Mode.WEEKEND,
                week,  // B3: 明确传入 targetWeek
                dayIdx,
                dayName,
                period,
                cell,
                new OverlayModal.GameEngineProvider() {
                    @Override
                    public PlayerWeekPlanState getWeekPlan(int week) {
                        return gameEngine.getGameState().getWeekPlan(week);
                    }
                    @Override
                    public PlayerWeekPlanState getCurrentWeekPlan() {
                        return gameEngine.getGameState().getCurrentWeekPlan();
                    }
                    @Override
                    public deviation.engine.GameEngine getEngine() {
                        return gameEngine;
                    }
                },
                new OverlayModal.GridRebuildCallback() {
                    @Override
                    public void refreshCell(StackPane c, deviation.school.timetable.BlockType t, int w, int d, int b) {
                        if (timetableRebuildGrid != null) timetableRebuildGrid.run();
                    }
                },
                rootStackPane
            );
            modal.show();
        });

        return cell;
    }

    private String getWeekendActionDesc(String action) {
        switch (action) {
            case "语文": return "持续强化表达与理解";
            case "数学": return "持续强化逻辑结构";
            case "英语": return "持续强化语言能力";
            case "物理": return "持续强化物理直觉";
            case "化学": return "持续强化实验思维";
            case "生物": return "持续强化生命认知";
            case "历史": return "持续强化历史洞察";
            case "地理": return "持续强化空间思维";
            case "政治": return "持续强化辩证思维";
            case "深度刷题": return "高强度题目训练";
            case "错题回顾": return "查漏补缺，巩固薄弱";
            case "自由放松": return "恢复疲劳";
            case "补觉": return "深度恢复精力";
            case "社交": return "人际互动缓慢提升";
            case "观察": return "观察敏感度缓慢提升";
            case "信息收集": return "信息获取能力提升";
            case "独自思考": return "内在认知缓慢提升";
            case "随意走走": return "感知能力缓慢提升";
            default: return "";
        }
    }

    private VBox buildTimeAxisCell(String label, String timeRange, boolean isBreak) {
        VBox box = new VBox(0);
        box.setAlignment(Pos.CENTER_RIGHT);
        box.setPrefWidth(TimetableTheme.TIME_COL_WIDTH);
        box.setMinWidth(TimetableTheme.TIME_COL_WIDTH);
        box.setMaxWidth(TimetableTheme.TIME_COL_WIDTH);
        if (isBreak) {
            box.setPrefHeight(TimetableTheme.BREAK_HEIGHT);
            box.setMinHeight(TimetableTheme.BREAK_HEIGHT);
        } else {
            box.setPrefHeight(TimetableTheme.CELL_HEIGHT);
            box.setMinHeight(TimetableTheme.CELL_HEIGHT);
        }
        box.setPadding(new Insets(2, 4, 2, 4));

        Label timeLabel = new Label(timeRange);
        timeLabel.setStyle("-fx-text-fill: " + TimetableTheme.TIME_SLOT_TEXT + "; -fx-font-size: " + TimetableTheme.FONT_TIME + "px;");
        timeLabel.setAlignment(Pos.CENTER_RIGHT);
        timeLabel.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHalignment(timeLabel, HPos.RIGHT);

        Label periodLabel = new Label(label);
        periodLabel.setStyle("-fx-text-fill: " + TimetableTheme.PERIOD_TEXT + "; -fx-font-size: " + TimetableTheme.FONT_PERIOD + "px; -fx-font-weight: bold;");
        periodLabel.setAlignment(Pos.CENTER_RIGHT);
        periodLabel.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHalignment(periodLabel, HPos.RIGHT);

        if (isBreak) {
            timeLabel.setVisible(false);
            periodLabel.setText(label + (label.equals("大课间") ? " · 跑操" : " · 午休"));
            box.getChildren().add(periodLabel);
        } else {
            box.getChildren().addAll(timeLabel, periodLabel);
        }

        box.setStyle("-fx-background-color: " + TimetableTheme.TIME_COL_BG + "; "
            + "-fx-border-color: " + TimetableTheme.GRID_LINE_THIN + "; "
            + "-fx-border-width: 0 1 1 0;");
        return box;
    }


    // 自习安排候选池（真实行为，非抽象标签）
    private static final String[][] STUDY_OPTIONS = {
        // 学习类
        {"语文", "arts"}, {"数学", "science"}, {"英语", "arts"},
        {"物理", "science"}, {"化学", "science"}, {"地理", "arts"},
        {"历史", "arts"}, {"政治", "arts"}, {"生物", "science"},
        // 行为类
        {"娱乐/休息", "rest"}, {"观察", "observe"}
    };

    private Node buildClassCell(deviation.model.Subject subject, deviation.school.timetable.BlockType type,
                                int week, int dayIdx, int blockIdx) {
        StackPane cell = new StackPane();
        cell.setPrefHeight(TimetableTheme.CELL_HEIGHT);
        cell.setMinHeight(TimetableTheme.CELL_HEIGHT);
        cell.setMaxHeight(TimetableTheme.CELL_HEIGHT);
        cell.setPickOnBounds(true);   // 确保空白区域也能捕获点击
        cell.setMouseTransparent(false);

        // 硬约束: STUDY 强制无 subject，渲染层不得补值
        if (type == deviation.school.timetable.BlockType.STUDY) {
            subject = null;
        }

        String normalBg, normalText, normalBorder, hoverBorder;
        boolean clickable = false;

        // 判断是否可以点击修改：只有当前周且学期未完成才能修改
        boolean isCurrentWeek = (gameEngine != null && gameEngine.getGameState().getCurrentWeek() == week);
        boolean isTermCompleted = (gameEngine != null && gameEngine.getGameState().isTermCompleted());
        boolean canEdit = isCurrentWeek && !isTermCompleted;

        switch (type) {
            case BREAK:
                normalBg = TimetableTheme.BREAK_BG;
                normalText = TimetableTheme.BREAK_TEXT;
                normalBorder = TimetableTheme.GRID_LINE_THIN;
                hoverBorder = TimetableTheme.GRID_LINE_THIN;
                break;
            case STUDY:
                normalBg = TimetableTheme.STUDY_BG;
                normalText = TimetableTheme.STUDY_TEXT;
                normalBorder = TimetableTheme.GRID_LINE_THIN;
                hoverBorder = TimetableTheme.FREE_TEXT;
                clickable = canEdit;  // 只有当前周且学期未完成才能点击
                break;
            case FREE_TIME:
                normalBg = TimetableTheme.FREE_BG;
                normalText = TimetableTheme.FREE_TEXT;
                normalBorder = TimetableTheme.GRID_LINE_THIN;
                hoverBorder = TimetableTheme.FREE_TEXT;
                clickable = canEdit;  // 只有当前周且学期未完成才能点击
                break;
            case QUIZ:
                normalBg = TimetableTheme.QUIZ_BG;
                normalText = TimetableTheme.QUIZ_TEXT;
                normalBorder = TimetableTheme.GRID_LINE_THIN;
                hoverBorder = TimetableTheme.GRID_LINE_THIN;
                break;
            default:
                // CLASS - determine by subject type
                if (subject != null) {
                    if (subject.isScience()) {
                        normalBg = TimetableTheme.SCIENCE_BG;
                        normalText = TimetableTheme.SCIENCE_TEXT;
                    } else if (subject.isArts()) {
                        normalBg = TimetableTheme.ARTS_BG;
                        normalText = TimetableTheme.ARTS_TEXT;
                    } else {
                        normalBg = TimetableTheme.STUDY_BG;
                        normalText = TimetableTheme.STUDY_ARRANGED_TEXT;
                    }
                } else {
                    normalBg = TimetableTheme.STUDY_BG;
                    normalText = TimetableTheme.STUDY_TEXT;
                }
                normalBorder = TimetableTheme.GRID_LINE_THIN;
                hoverBorder = TimetableTheme.GRID_LINE_THIN;
                break;
        }

        // Build the content
        Node contentNode = buildCellContent(type, subject, week, dayIdx, blockIdx);
        cell.getChildren().add(contentNode);

        // Apply style
        String borderStyle = "-fx-border-color: " + normalBorder + "; -fx-border-width: 0 1 1 1;";
        if (type == deviation.school.timetable.BlockType.STUDY) {
            borderStyle = "-fx-border-color: " + getStudyBorderColor(week, dayIdx, blockIdx) + "; -fx-border-width: 1;";
        }
        cell.setStyle("-fx-background-color: " + normalBg + "; " + borderStyle);

        // Clickable cells with hover effect + overlay
        if (clickable) {
            cell.setCursor(javafx.scene.Cursor.HAND);
            final String[] normalStyle = { cell.getStyle() };
            final String hBorderFinal = hoverBorder;

            cell.setOnMouseEntered(e -> {
                cell.setStyle("-fx-background-color: " + normalBg + "; "
                    + "-fx-border-color: " + hBorderFinal + "; "
                    + "-fx-border-width: 1;");
            });
            cell.setOnMouseExited(e -> cell.setStyle(normalStyle[0]));

            cell.setOnMouseClicked(e -> {
                e.consume();  // 阻止事件冒泡
                // RootStackPane 架构：弹窗作为顶层子节点，不挂在课表内部
                if (rootStackPane == null) return;

                String timeLabel = TIMETABLE_TIME_LABELS[blockIdx];
                String dayName = new String[]{"周一", "周二", "周三", "周四", "周五"}[dayIdx];

                // 检查是否已有弹窗
                boolean hasModal = rootStackPane.getChildren().stream()
                    .anyMatch(n -> n.getStyle().contains("linear-gradient"));
                if (hasModal) {
                    rootStackPane.getChildren().removeIf(n ->
                        n.getStyle().contains("linear-gradient"));
                    ScrollContextManager.closeModal();
                    return;
                }

                // B2: 检查是否可编辑（只有当前周且学期未完成才能编辑）
                int currentWeekLocal = gameEngine.getGameState().getCurrentWeek();
                boolean isTermCompletedLocal = gameEngine.getGameState().isTermCompleted();
                boolean canEditLocal = (week == currentWeekLocal) && !isTermCompletedLocal;

                if (!canEditLocal) {
                    // 历史周或学期已完成，不打开编辑弹窗
                    return;
                }

                // 创建并显示弹窗
                OverlayModal modal = new OverlayModal(
                    week,  // B3: 明确传入 targetWeek
                    dayIdx, blockIdx, dayName, timeLabel,
                    type, cell,
                    new OverlayModal.GameEngineProvider() {
                        @Override
                        public PlayerWeekPlanState getWeekPlan(int week) {
                            return gameEngine != null ? gameEngine.getGameState().getWeekPlan(week) : null;
                        }
                        @Override
                        public PlayerWeekPlanState getCurrentWeekPlan() {
                            return gameEngine != null ? gameEngine.getGameState().getCurrentWeekPlan() : null;
                        }
                        @Override
                        public deviation.engine.GameEngine getEngine() {
                            return gameEngine;
                        }
                    },
                    (c, t, w, d, b) -> refreshCell(c, t, w, d, b),
                    rootStackPane
                );
                modal.show();
            });
        }

        return cell;
    }

    private Node buildCellContent(deviation.school.timetable.BlockType type,
                                  deviation.model.Subject subject,
                                  int week, int dayIdx, int blockIdx) {
        if (type == deviation.school.timetable.BlockType.STUDY) {
            String arrangedChoice = getStudyChoice(week, dayIdx, blockIdx);

            VBox content = new VBox(1);
            content.setAlignment(Pos.CENTER);
            content.setPadding(new Insets(2, 2, 2, 2));

            Label topLabel = new Label("自习");
            topLabel.setStyle("-fx-text-fill: " + TimetableTheme.STUDY_ARRANGED_TEXT + "; -fx-font-size: " + TimetableTheme.FONT_STUDY_TITLE + "px; -fx-font-weight: bold;");
            topLabel.setAlignment(Pos.CENTER);

            String subText = (arrangedChoice != null) ? arrangedChoice : "点击安排";
            String subColor = (arrangedChoice != null) ? TimetableTheme.FREE_TEXT : "#555";
            Label subLabel = new Label(subText);
            subLabel.setStyle("-fx-text-fill: " + subColor + "; -fx-font-size: " + TimetableTheme.FONT_STUDY_SUB + "px;");
            subLabel.setAlignment(Pos.CENTER);

            content.getChildren().addAll(topLabel, subLabel);
            return content;

        } else if (type == deviation.school.timetable.BlockType.BREAK) {
            Label label = new Label("休息");
            label.setStyle("-fx-text-fill: " + TimetableTheme.BREAK_TEXT + "; -fx-font-size: 10px;");
            return label;

        } else if (type == deviation.school.timetable.BlockType.FREE_TIME) {
            Label label = new Label("自由");
            label.setStyle("-fx-text-fill: " + TimetableTheme.FREE_TEXT + "; -fx-font-size: 11px; -fx-font-weight: bold;");
            return label;

        } else if (type == deviation.school.timetable.BlockType.QUIZ) {
            String quizText = subject != null ? "测验·" + subject.getChineseName() : "测验";
            Label label = new Label(quizText);
            label.setStyle("-fx-text-fill: " + TimetableTheme.QUIZ_TEXT + "; -fx-font-size: 11px; -fx-font-weight: bold;");
            return label;

        } else {
            // CLASS
            if (subject != null) {
                Label label = new Label(subject.getChineseName());
                label.setStyle("-fx-text-fill: " + getSubjectTextColor(subject) + "; -fx-font-size: " + TimetableTheme.FONT_SUBJECT + "px; -fx-font-weight: bold;");
                label.setAlignment(Pos.CENTER);
                return label;
            } else {
                Label label = new Label("—");
                label.setStyle("-fx-text-fill: " + TimetableTheme.STUDY_TEXT + "; -fx-font-size: " + TimetableTheme.FONT_SUBJECT + "px;");
                return label;
            }
        }
    }

    private String getStudyBorderColor(int week, int dayIdx, int blockIdx) {
        String choice = getStudyChoice(week, dayIdx, blockIdx);
        if (choice == null) return TimetableTheme.GRID_LINE_THIN;

        // Determine color based on choice type
        for (String[] opt : STUDY_OPTIONS) {
            if (opt[0].equals(choice)) {
                switch (opt[1]) {
                    case "science": return "#6AA0FF";  // 蓝边
                    case "arts":    return "#D080C0";  // 红/粉边
                    case "observe": return "#A070E0";  // 紫边
                    case "rest":    return "#60C060";  // 绿边
                }
            }
        }
        return TimetableTheme.GRID_LINE_THIN;
    }

    private String getSubjectTextColor(deviation.model.Subject subject) {
        if (subject.isScience()) return TimetableTheme.SCIENCE_TEXT;
        if (subject.isArts()) return TimetableTheme.ARTS_TEXT;
        return TimetableTheme.STUDY_ARRANGED_TEXT;
    }

    private String getStudyChoice(int week, int dayIdx, int blockIdx) {
        if (gameEngine != null && gameEngine.getGameState() != null) {
            deviation.model.PlayerWeekPlanState plan = gameEngine.getGameState().getWeekPlan(week);
            if (plan != null) {
                return plan.getStudyChoice(dayIdx, blockIdx);
            }
        }
        return null;
    }

    private void refreshCell(StackPane cell, deviation.school.timetable.BlockType type, int week, int dayIdx, int blockIdx) {
        // 局部刷新: 替换 cell 内容，不重建整个课表
        cell.getChildren().clear();
        Node newContent = buildCellContent(type, null, week, dayIdx, blockIdx);
        cell.getChildren().add(newContent);

        // 更新边框颜色
        String borderColor = getStudyBorderColor(week, dayIdx, blockIdx);
        cell.setStyle("-fx-background-color: " + TimetableTheme.STUDY_BG + "; "
            + "-fx-border-color: " + borderColor + "; -fx-border-width: 1;");
    }

    // ======================== STUDY PAGE ========================
    private Node buildStudyPage() {
        // 学习页：完整的原来布局
        BorderPane studyPage = new BorderPane();
        studyPage.setStyle("-fx-background-color: #161722;");
        
        // 左边：策略面板
        Node strategyPanel = buildStrategyPanel();
        studyPage.setLeft(strategyPanel);
        
        // 右边：班级排名+NPC面板
        Node rightPanel = buildRightPanel();
        studyPage.setRight(rightPanel);
        
        // 中心：科目监控面板
        Node centerArea = buildCenterArea();
        VBox.setVgrow(centerArea, Priority.ALWAYS);
        studyPage.setCenter(centerArea);
        
        return studyPage;
    }

    // ======================== IDENTITY PAGE ========================
    private Node buildIdentityPage() {
        VBox page = new VBox(20);
        page.setStyle("-fx-background-color: #161722;");
        page.setPadding(new Insets(20, 20, 20, 20));

        // ============ ① 状态层（顶部） ============
        VBox statusBox = new VBox(15);
        statusBox.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-background-radius: 4; -fx-border-radius: 4;");
        statusBox.setPadding(new Insets(15, 15, 15, 15));

        Label statusTitle = new Label("当前状态");
        statusTitle.setStyle("-fx-text-fill: #4C8DFF; -fx-font-size: 16px; -fx-font-weight: bold;");
        identityBlock = makeStatBlock("人格", "未固化");
        identityBlock.setPadding(new Insets(12, 32, 12, 32));

        HBox statusDetails = new HBox(30);
        statusDetails.setAlignment(Pos.CENTER_LEFT);
        VBox strengthBlock = makeStatBlock("强度", "0%");
        VBox crisisBlock = makeStatBlock("危机", "否");
        statusDetails.getChildren().addAll(strengthBlock, crisisBlock);

        statusBox.getChildren().addAll(statusTitle, identityBlock, statusDetails);

        // ============ ② 倾向层（中部） ============
        VBox tendencyBox = new VBox(15);
        tendencyBox.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-background-radius: 4; -fx-border-radius: 4;");
        tendencyBox.setPadding(new Insets(15, 15, 15, 15));

        Label tendencyTitle = new Label("倾向分布");
        tendencyTitle.setStyle("-fx-text-fill: #B0A0DC; -fx-font-size: 16px; -fx-font-weight: bold;");
        
        HBox tendencyRow1 = new HBox(20);
        tendencyRow1.setAlignment(Pos.CENTER_LEFT);
        VBox aggroBlock = makeStatBlock("冲分", "0%");
        VBox stableBlock = makeStatBlock("稳定", "0%");
        tendencyRow1.getChildren().addAll(aggroBlock, stableBlock);
        
        HBox tendencyRow2 = new HBox(20);
        tendencyRow2.setAlignment(Pos.CENTER_LEFT);
        VBox recovBlock = makeStatBlock("恢复", "0%");
        VBox infoBlock = makeStatBlock("探索", "0%");
        tendencyRow2.getChildren().addAll(recovBlock, infoBlock);
        
        tendencyBox.getChildren().addAll(tendencyTitle, tendencyRow1, tendencyRow2);

        // ============ ③ 轨迹层（底部） ============
        VBox historyBox = new VBox(10);
        historyBox.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-background-radius: 4; -fx-border-radius: 4;");
        historyBox.setPadding(new Insets(15, 15, 15, 15));

        Label historyTitle = new Label("最近轨迹");
        historyTitle.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 16px; -fx-font-weight: bold;");
        Label historyHint = new Label("暂无历史记录");
        historyHint.setStyle("-fx-text-fill: #B0B5CC; -fx-font-size: 13px;");
        historyBox.getChildren().addAll(historyTitle, historyHint);

        page.getChildren().addAll(statusBox, tendencyBox, historyBox);
        VBox.setVgrow(page, Priority.ALWAYS);
        return page;
    }

    // ======================== WORLD PAGE ========================
    private Node buildWorldPage() {
        VBox page = new VBox(20);
        page.setStyle("-fx-background-color: #161722;");
        page.setPadding(new Insets(20, 20, 20, 20));

        // 世界响应
        VBox worldBox = new VBox(15);
        worldBox.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-background-radius: 4; -fx-border-radius: 4;");
        worldBox.setPadding(new Insets(15, 15, 15, 15));

        Label worldTitle = new Label("世界响应");
        worldTitle.setStyle("-fx-text-fill: #4C8DFF; -fx-font-size: 16px; -fx-font-weight: bold;");

        HBox worldStateBox = new HBox(15);
        classroomBlock = makeStatBlock("班级", "一般");
        teacherBlock = makeStatBlock("老师", "正常");
        familyBlock = makeStatBlock("家庭", "支持");
        worldStateBox.getChildren().addAll(classroomBlock, teacherBlock, familyBlock);

        worldBox.getChildren().addAll(worldTitle, worldStateBox);

        // 关系线
        VBox relationBox = new VBox(15);
        relationBox.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-background-radius: 4; -fx-border-radius: 4;");
        relationBox.setPadding(new Insets(15, 15, 15, 15));

        Label relationTitle = new Label("关系线");
        relationTitle.setStyle("-fx-text-fill: #4C8DFF; -fx-font-size: 16px; -fx-font-weight: bold;");

        HBox relationStateBox = new HBox(15);
        teacherRelationshipBlock = makeStatBlock("师缘", "尚可");
        rivalRelationshipBlock = makeStatBlock("对手", "竞争");
        familyRelationshipBlock = makeStatBlock("家庭缘", "和睦");
        relationStateBox.getChildren().addAll(teacherRelationshipBlock, rivalRelationshipBlock, familyRelationshipBlock);

        relationBox.getChildren().addAll(relationTitle, relationStateBox);
        
        // 记忆回响/最近事件区域
        VBox eventBox = new VBox(10);
        eventBox.setStyle("-fx-background-color: #161722; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-background-radius: 4; -fx-border-radius: 4;");
        eventBox.setPadding(new Insets(12, 12, 12, 12));
        Label eventTitle = new Label("最近关键事件");
        eventTitle.setStyle("-fx-text-fill: #B0A0DC; -fx-font-size: 14px; -fx-font-weight: bold;");
        
        Label noEventHint = new Label("尚未发生关键事件");
        noEventHint.setStyle("-fx-text-fill: #B0B5CC; -fx-font-size: 13px;");
        eventBox.getChildren().addAll(eventTitle, noEventHint);

        page.getChildren().addAll(worldBox, relationBox, eventBox);
        VBox.setVgrow(page, Priority.ALWAYS);
        return page;
    }

    // ======================== MEMORY PAGE ========================
    private Node buildMemoryPage() {
        VBox page = new VBox(20);
        page.setStyle("-fx-background-color: #161722;");
        page.setPadding(new Insets(20, 20, 20, 20));

        Label memoryTitle = new Label("记忆时间轴");
        memoryTitle.setStyle("-fx-text-fill: #4C8DFF; -fx-font-size: 16px; -fx-font-weight: bold;");

        Label memoryHint = new Label("你的人生轨迹尚未留下关键记忆。");
        memoryHint.setStyle("-fx-text-fill: #B0B5CC; -fx-font-size: 14px;");

        page.getChildren().addAll(memoryTitle, memoryHint);
        return page;
    }

    // ======================== LOG WINDOW ========================
    private void openLogWindow() {
        Stage logStage = new Stage();
        logStage.setTitle("📜 轨迹日志");
        logStage.setWidth(800);
        logStage.setHeight(600);

        VBox logRoot = new VBox(10);
        logRoot.setStyle("-fx-background-color: #161722;");
        logRoot.setPadding(new Insets(15, 15, 15, 15));

        Label logTitle = new Label("轨迹日志");
        logTitle.setStyle("-fx-text-fill: #4C8DFF; -fx-font-size: 18px; -fx-font-weight: bold;");

        // 统一滚动控制器 — 无惯性、无阻尼
        VBox logContent = new VBox(4);
        logContent.setPadding(new Insets(10, 10, 10, 10));

        // 填充日志内容
        if (fullLogText.length() > 0) {
            String[] lines = fullLogText.toString().split("\n");
            for (String line : lines) {
                Label label = new Label(line);
                label.setStyle("-fx-text-fill: #E8EAF2; -fx-font-family: Consolas; -fx-font-size: 13px;");
                label.setWrapText(true);
                VBox.setVgrow(label, Priority.NEVER);
                logContent.getChildren().add(label);
            }
        } else {
            Label empty = new Label("暂无轨迹记录。");
            empty.setStyle("-fx-text-fill: #B0B5CC; -fx-font-size: 13px;");
            logContent.getChildren().add(empty);
        }

        // 统一滚动控制器 — 无惯性、无阻尼
        ScrollPane logScrollPane = new ScrollPane(logContent);
        logScrollPane.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        logScrollPane.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        logScrollPane.setStyle("-fx-background-color: transparent; -fx-background: #111217;");
        logScrollPane.setVvalue(0);
        VBox.setVgrow(logScrollPane, Priority.ALWAYS);
        UnifiedScrollController.install(logScrollPane);

        logRoot.getChildren().addAll(logTitle, logScrollPane);

        Scene logScene = new Scene(logRoot);
        logStage.setScene(logScene);
        logStage.show();
    }

    private Separator vertSep() {
        Separator s = new Separator();
        s.setOrientation(Orientation.VERTICAL);
        s.setStyle("-fx-background-color: #3A3D52;");
        return s;
    }

    private VBox makeStatBlock(String title, String value) {
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER);
        box.setStyle(STYLE_STAT_BLOCK);
        box.setPadding(new Insets(6, 12, 6, 12));
        box.setMinWidth(70);
        box.setSnapToPixel(true);

        Label t = new Label(title);
        t.setFont(Style.blockTitleFont());
        t.setTextFill(Style.TEXT_MUTED);
        Label v = new Label(value);
        v.setFont(Style.blockValueFont());
        v.setTextFill(Style.TEXT_PRIMARY);

        box.getChildren().addAll(t, v);
        return box;
    }

    private HBox makeStatBlockW(String title, String value, String warnText) {
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER);
        box.setStyle(STYLE_STAT_BLOCK);
        box.setPadding(new Insets(6, 12, 6, 12));
        box.setMinWidth(70);
        box.setSnapToPixel(true);

        Label t = new Label(title);
        t.setFont(Style.blockTitleFont());
        t.setTextFill(Style.TEXT_MUTED);
        Label v = new Label(value);
        v.setFont(Style.blockValueFont());
        v.setTextFill(Style.TEXT_PRIMARY);
        Label w = new Label(warnText);
        w.setFont(Style.blockTitleFont());
        w.setVisible(false);
        w.setManaged(false);

        box.getChildren().addAll(t, v, w);
        return new HBox(box);
    }

    // ======================== LEFT: STRATEGY (w=310) ========================
    private Node buildStrategyPanel() {
        VBox panel = new VBox(6);
        panel.setStyle(Style.CSS_PANEL);
        panel.setPadding(new Insets(8));
        panel.setPrefWidth(310);
        panel.setMinWidth(310);

        Label title = new Label("本周决策");
        title.setFont(Style.titleFont());
        title.setTextFill(Style.ACCENT_BLUE);

        // ======================== 1️⃣ 战略层 ========================
        Label strategyTitle = new Label("战略层");
        strategyTitle.setFont(Style.subtitleFont());
        strategyTitle.setTextFill(Style.TEXT_MUTED);

        List<String> strategyNames = new ArrayList<>();
        for (Strategy s : Strategy.values()) strategyNames.add(s.getName());

        Map<String, String> strategyTT = new HashMap<>();
        strategyTT.put("冲分型", "高风险高收益，追求快速涨分。主攻权重提升显著，但疲劳和波动增加。");
        strategyTT.put("稳定型", "均衡发展，稳中求进。各科目权重平衡，疲劳和效率适中。");
        strategyTT.put("修复型", "降低疲劳，恢复状态。补弱优先，主攻权重下降，疲劳恢复加快。");
        strategyTT.put("探索型", "信息收集，观察NPC。信息权重上升，学习效率略低。");

        strategyCombo = makeCombo(strategyNames, "稳定型", strategyTT);

        Label strategyDesc = new Label("本周方向：均衡发展");
        strategyDesc.setFont(Style.bodyFont());
        strategyDesc.setTextFill(Style.TEXT_SECONDARY);
        strategyDesc.setWrapText(true);
        strategyDesc.setMaxWidth(280);

        VBox strategyLayer = new VBox(4);
        strategyLayer.setStyle("-fx-background-color: #14161E; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6;");
        strategyLayer.setPadding(new Insets(8, 8, 8, 8));
        strategyLayer.getChildren().addAll(strategyTitle, strategyCombo, strategyDesc);

        // ======================== 2️⃣ 战术层 ========================
        Label tacticalTitle = new Label("战术层");
        tacticalTitle.setFont(Style.subtitleFont());
        tacticalTitle.setTextFill(Style.TEXT_MUTED);

        List<String> coreNames = new ArrayList<>();
        for (Subject s : Subject.values()) {
            if (s.isCore()) coreNames.add(s.getName());
        }

        Map<String, String> subjectTT = new HashMap<>();
        subjectTT.put("数学", "逻辑推理与计算核心，理科基础。提升较慢但上限高，遗忘风险中等。");
        subjectTT.put("语文", "语言理解与表达，长期积累型。分数波动小，短期冲刺效果有限。");
        subjectTT.put("英语", "词汇与语感并重，稳定型科目。保持手感即可维持分数，遗忘后恢复较快。");
        subjectTT.put("物理", "逻辑建模与公式应用，高上限高波动。适合数学好的玩家冲刺，但熟练度不足时易崩。");
        subjectTT.put("化学", "记忆与计算兼有，中等波动。需要平衡记忆和理解，冲刺和维持效果相近。");
        subjectTT.put("生物", "记忆为主，理解辅助。稳定型科目，适合保底维持，不易大崩。");
        subjectTT.put("历史", "时序与因果推理，后劲型科目。前期收益慢，后期结构化后可大幅提升。");
        subjectTT.put("地理", "空间与规律理解，中等上升。掌握后遗忘慢，适合中期投入。");
        subjectTT.put("政治", "概念与框架记忆，波动中等。短期可冲刺，但深度理解需要长期积累。");

        mainSubjectCombo = makeCombo(coreNames, "数学", subjectTT);
        keepSubjectCombo = makeCombo(coreNames, "英语", subjectTT);
        weakSubjectCombo = makeCombo(coreNames, "历史", subjectTT);

        VBox tacticalLayer = new VBox(4);
        tacticalLayer.setStyle("-fx-background-color: #14161E; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6;");
        tacticalLayer.setPadding(new Insets(8, 8, 8, 8));
        tacticalLayer.getChildren().addAll(tacticalTitle,
                fieldBox("主攻", mainSubjectCombo,
                    "主要发力科目，权重受战略影响"),
                fieldBox("保底", keepSubjectCombo,
                    "维持手感科目，权重受战略影响"),
                fieldBox("补弱", weakSubjectCombo,
                    "强化短板科目，权重受战略影响"));

        // ======================== 3️⃣ 执行层 ========================
        Label executionTitle = new Label("执行层");
        executionTitle.setFont(Style.subtitleFont());
        executionTitle.setTextFill(Style.TEXT_MUTED);

        List<String> lifeModeNames = new ArrayList<>();
        for (LifeMode m : LifeMode.values()) lifeModeNames.add(m.getName());

        Map<String, String> lifeTT = new HashMap<>();
        lifeTT.put("稳定作息", "降低疲劳积累速度，学习收益中等。适合考试前控制波动或长期维持。代价：短期爆发不足。");
        lifeTT.put("冲刺模式", "短期显著提高学习收益，但大幅增加疲劳和考试波动。适合关键考试前搏一把。代价：后续几周状态可能崩盘。");
        lifeTT.put("观察模式", "提升信息获取和风险识别能力，直接分数收益较低。适合月考后调整策略时使用。代价：本周学习收益偏低。");
        lifeTT.put("社交模式", "改善情绪状态，学习收益较低。适合情绪低位时止损或高压后恢复。代价：学习时间被压缩。");
        lifeTT.put("低耗维持", "控制疲劳积累，收益偏低。适合连续冲刺后的修复周。代价：本周几乎不涨分。");

        lifeModeCombo = makeCombo(lifeModeNames, "稳定作息", lifeTT);

        VBox executionLayer = new VBox(4);
        executionLayer.setStyle("-fx-background-color: #14161E; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-border-radius: 6; -fx-background-radius: 6;");
        executionLayer.setPadding(new Insets(8, 8, 8, 8));
        executionLayer.getChildren().addAll(executionTitle,
                fieldBox("作息", lifeModeCombo,
                    "学习节奏，战略延伸"));

        Label hintTitle = new Label("风险简报");
        hintTitle.setFont(Style.subtitleFont());
        hintTitle.setTextFill(Style.ACCENT_YELLOW);

        judgmentHintLabel = new Label("");
        judgmentHintLabel.setFont(Style.smallFont());
        judgmentHintLabel.setWrapText(true);
        judgmentHintLabel.setStyle(Style.CSS_HINT);
        judgmentHintLabel.setPrefHeight(120);
        judgmentHintLabel.setMaxHeight(120);
        judgmentHintLabel.setMinHeight(120);

        advanceButton = new Button("执行本周计划");
        advanceButton.setStyle(Style.CSS_BUTTON);
        advanceButton.setOnMouseEntered(e -> advanceButton.setStyle(Style.CSS_BUTTON_HOVER));
        advanceButton.setOnMouseExited(e -> advanceButton.setStyle(Style.CSS_BUTTON));
        advanceButton.setPrefHeight(48);
        advanceButton.setMaxWidth(Double.MAX_VALUE);

        // 绑定战略选择，更新战术和执行层
        strategyCombo.setOnAction(e -> {
            Strategy selected = getSelectedStrategy();
            if (selected == Strategy.AGGRESSIVE) {
                strategyDesc.setText("本周方向：高风险高收益");
            } else if (selected == Strategy.STABLE) {
                strategyDesc.setText("本周方向：均衡发展");
            } else if (selected == Strategy.RECOVERY) {
                strategyDesc.setText("本周方向：修复恢复");
            } else if (selected == Strategy.EXPLORATORY) {
                strategyDesc.setText("本周方向：观察探索");
            }
        });

        panel.getChildren().addAll(title,
                strategyLayer,
                tacticalLayer,
                executionLayer,
                spacer(2),
                hintTitle,
                judgmentHintLabel,
                spacer(4),
                advanceButton);
        return panel;
    }



    private ComboBox<String> makeCombo(List<String> items, String defaultVal, Map<String, String> tooltips) {
        ComboBox<String> combo = new ComboBox<>(FXCollections.observableArrayList(items));
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1;");
        combo.setCellFactory(lv -> {
            ListCell<String> cell = new ListCell<String>() {
                @Override protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty ? null : item);
                    setTextFill(Color.rgb(232, 234, 242));
                    setStyle("-fx-background-color: #1C1E28;");
                    if (!empty && item != null && tooltips != null && tooltips.containsKey(item)) {
                        Tooltip cellTT = new Tooltip(tooltips.get(item));
                        cellTT.setStyle("-fx-background-color: #1E202A; -fx-text-fill: #E8EAF2; -fx-font-size: 11px; "
                                + "-fx-border-color: #4C8DFF; -fx-border-width: 1; -fx-background-radius: 4; "
                                + "-fx-border-radius: 4; -fx-padding: 6;");
                        cellTT.setMaxWidth(300);
                        cellTT.setWrapText(true);
                        cellTT.setShowDelay(javafx.util.Duration.millis(300));
                        setTooltip(cellTT);
                        Tooltip.install(this, cellTT);
                    } else {
                        setTooltip(null);
                    }
                }
            };
            cell.setOnMouseEntered(e -> cell.setStyle("-fx-background-color: #2C2E3E;"));
            cell.setOnMouseExited(e -> cell.setStyle("-fx-background-color: #1C1E28;"));
            return cell;
        });
        combo.setButtonCell(new ListCell<String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTextFill(Color.rgb(240, 242, 248));
                setStyle("-fx-background-color: #1E202A;");
            }
        });
        if (defaultVal != null) combo.getSelectionModel().select(defaultVal);
        return combo;
    }

    private VBox fieldBox(String labelText, ComboBox<String> combo, String tooltipText) {
        Label l = new Label(labelText);
        l.setFont(Style.subtitleFont());
        l.setTextFill(Style.TEXT_SECONDARY);
        Tooltip tt = buildTooltip(tooltipText);
        Tooltip.install(l, tt);
        combo.setTooltip(tt);
        Tooltip.install(combo, tt);
        VBox box = new VBox(2);
        box.getChildren().addAll(l, combo);
        return box;
    }

    private Tooltip buildTooltip(String text) {
        Tooltip tt = new Tooltip(text);
        tt.setStyle("-fx-background-color: #1E202A; -fx-text-fill: #E8EAF2; -fx-font-size: 12px; "
                + "-fx-border-color: #4C8DFF; -fx-border-width: 1; -fx-background-radius: 6; "
                + "-fx-border-radius: 6; -fx-padding: 8;");
        tt.setMaxWidth(360);
        tt.setWrapText(true);
        tt.setShowDelay(javafx.util.Duration.millis(250));
        return tt;
    }

    // ======================== CENTER: MAIN TAB PANE (主监控 / 周课表 / 周末) ========================

    private Node buildCenterArea() {
        mainTabPane = new TabPane();
        mainTabPane.setStyle(
            "-fx-background-color: #111217;"
            + "-fx-tab-min-width: 100;"
            + "-fx-tab-min-height: 30;"
            + "-fx-control-inner-background: #161722;"
            + "-fx-border-color: #3A3D52; -fx-border-width: 0 0 1 0;"
        );
        mainTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // === 主监控 Tab ===
        Label monitorLabel = new Label("📊 主监控");
        monitorLabel.setStyle("-fx-text-fill: #4C8DFF; -fx-font-weight: bold; -fx-font-size: 12px;");
        Tab monitorTab = new Tab();
        monitorTab.setGraphic(monitorLabel);
        subjectPanel = new VBox(6);
        subjectPanel.setPadding(new Insets(0));
        subjectPanel.setStyle(Style.CSS_PANEL);
        subjectPanel.getChildren().addAll(buildSubjectTableNode());
        monitorTab.setContent(subjectPanel);
        monitorTab.setStyle("-fx-background-color: #1E202A; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 0 0;");

        // === 周课表 Tab ===
        Label timetableLabel = new Label("📅 周课表");
        timetableLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-weight: bold; -fx-font-size: 12px;");
        Tab timetableTab = new Tab();
        timetableTab.setGraphic(timetableLabel);
        timetableTab.setContent(buildTimetablePanel()); // 预先构建，确保 refreshTimetable 能找到 timetableRebuildGrid
        timetableTab.setStyle("-fx-background-color: #1E202A; -fx-border-color: #2A2D3A; -fx-border-width: 0 1 0 0;");

        mainTabPane.getTabs().addAll(monitorTab, timetableTab);
        return mainTabPane;
    }

    private Node buildSubjectTableNode() {
        subjectTable = new TableView<>();
        subjectTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        subjectTable.setMinHeight(340);
        subjectTable.setPrefHeight(370);

        subjectTable.getColumns().addAll(
                pctCol("科目", "subjectName", 13),
                pctCol("分数", "currentScoreStr", 13),
                pctCol("涨跌", "changeStr", 13),
                pctCol("掌握", "masteryStr", 13),
                pctCol("熟练", "proficiencyStr", 13),
                pctCol("遗忘", "forgettingStr", 13),
                pctCol("风险", "riskTag", 22)
        );

        TableColumn<SubjectRow, String> changeCol = (TableColumn<SubjectRow, String>) subjectTable.getColumns().get(2);
        changeCol.setCellFactory(tc -> new TableCell<SubjectRow, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item);
                if (item.startsWith("+")) setTextFill(Style.ACCENT_GREEN);
                else if (item.startsWith("-")) setTextFill(Style.ACCENT_RED);
                else if ("基线".equals(item) || "—".equals(item)) setTextFill(Style.TEXT_MUTED);
                else setTextFill(Style.TEXT_TABLE);
            }
        });

        TableColumn<SubjectRow, String> riskCol = (TableColumn<SubjectRow, String>) subjectTable.getColumns().get(6);
        riskCol.setCellFactory(tc -> new TableCell<SubjectRow, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item);
                if (item.contains("下滑")) setTextFill(Style.ACCENT_RED);
                else if (item.contains("遗忘")) setTextFill(Style.ACCENT_ORANGE);
                else if (item.contains("不足")) setTextFill(Style.ACCENT_YELLOW);
                else if (item.contains("上升")) setTextFill(Style.ACCENT_GREEN);
                else if (item.contains("偏弱")) setTextFill(Style.ACCENT_ORANGE);
                else if (item.contains("隐患")) setTextFill(Style.ACCENT_YELLOW);
                else setTextFill(Style.TEXT_SECONDARY);
            }
        });

        return subjectTable;
    }

    // ======================== COGNITIVE TREE PAGE — 单一 viewport 实例模型 ========================
    // viewport / canvasPane / drawer / drawerHeader / detailPanel 在首次构建时创建，
    // 后续 Tab 切换只刷新内容（renderTree），不重建容器。
    // 缩放/拖拽状态属于实例字段（cognitiveTreeScale / cognitiveTreeTranslateX / cognitiveTreeTranslateY），
    // 不被 renderTree 或 Tab 切换重置。
    private BorderPane cachedCognitiveTreePage;
    
    private BorderPane buildCognitiveTreePage() {
        // 首次构建后缓存，后续 Tab 切换直接复用，不重建 viewport/pane/drawer
        if (cachedCognitiveTreePage != null) {
            System.out.println("[CognitiveTree] 复用已有 viewport 实例，不重建");
            // 只重新绑定 Router 回调（确保指向当前实例字段）
            bindRouterCallbacks();
            // 强制刷新树内容
            if (this.currentTreeRenderFn != null) {
                this.currentTreeRenderFn.run();
            }
            return cachedCognitiveTreePage;
        }
        
        System.out.println("[Build] 首次构建认知树页面，observationEngine=" + observationTreeEngine);
        BorderPane page = new BorderPane();
        page.setStyle("-fx-background-color: #111217;");

        // 顶部栏
        HBox topBar = new HBox(10);
        topBar.setPadding(new Insets(10, 16, 10, 16));
        topBar.setStyle("-fx-background-color: #16171F; -fx-border-color: #2A2D3A; -fx-border-width: 0 0 1 0;");
        topBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("认知成长树");
        title.setFont(Style.titleFont());
        title.setTextFill(Style.ACCENT_BLUE);

        // 观察系/方法系切换按钮
        ToggleGroup treeToggleGroup = new ToggleGroup();
        ToggleButton obsBtn = new ToggleButton("观察系");
        ToggleButton methodBtn = new ToggleButton("方法系");
        obsBtn.setToggleGroup(treeToggleGroup);
        methodBtn.setToggleGroup(treeToggleGroup);
        obsBtn.setStyle("-fx-background-color: #1E202A; -fx-text-fill: #9BA0B5; -fx-font-size: 12px; -fx-padding: 6 14 6 14; -fx-background-radius: 4 0 0 4; -fx-border-color: #3A3D52; -fx-border-width: 1;");
        methodBtn.setStyle("-fx-background-color: #1E202A; -fx-text-fill: #9BA0B5; -fx-font-size: 12px; -fx-padding: 6 14 6 14; -fx-background-radius: 0 4 4 0; -fx-border-color: #3A3D52; -fx-border-width: 1 1 1 0;");
        
        // 默认选择观察系
        final String[] currentTreeType = { "observation" };
        obsBtn.setSelected(true);
        obsBtn.setStyle("-fx-background-color: #223045; -fx-text-fill: #4C8DFF; -fx-font-size: 12px; -fx-padding: 6 14 6 14; -fx-background-radius: 4 0 0 4; -fx-border-color: #4C8DFF; -fx-border-width: 1;");
        
        // 初始化时只打印treeType
        System.out.println("[TreeType] 当前treeType=" + currentTreeType[0] + "（初始化时）");
        
        // 全新的视口和画布
        Pane viewport = new Pane();
        viewport.setStyle("-fx-background-color: #0D0E14; -fx-border-color: #2A2D3A; -fx-border-width: 1 0 0 0;");
        
        Pane localCanvasPane = new Pane();
        localCanvasPane.setStyle("-fx-background-color: #0D0E14;");
        localCanvasPane.setPrefSize(2000, 1600);
        Group localCanvasContent = new Group();
        localCanvasPane.getChildren().add(localCanvasContent);
        viewport.getChildren().add(localCanvasPane);
        
        // 全新的右侧抽屉（两态模型：COLLAPSED / EXPANDED）
        VBox drawer = new VBox(0);
        drawer.setStyle("-fx-background-color: #16171F; -fx-border-color: #2A2D3A; -fx-border-width: 0 0 0 1;");
        drawer.setPrefWidth(40);
        drawer.setMinWidth(40);
        drawer.setMaxWidth(40);
        
        HBox drawerHeader = new HBox();
        drawerHeader.setAlignment(Pos.CENTER);
        drawerHeader.setStyle("-fx-background-color: #1E202A; -fx-padding: 10 0 10 0;");
        drawerHeader.setMinWidth(40);
        drawerHeader.setMaxWidth(Double.MAX_VALUE);
        
        ToggleButton localDrawerToggleBtn = new ToggleButton(">");
        localDrawerToggleBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #9BA0B5; -fx-font-size: 16px; -fx-padding: 5 10 5 10;");
        localDrawerToggleBtn.setSelected(false);
        drawerHeader.getChildren().add(localDrawerToggleBtn);
        
        VBox localDetailPanel = new VBox(12);
        localDetailPanel.setPadding(new Insets(15, 15, 15, 15));
        localDetailPanel.setMinWidth(260);
        localDetailPanel.setMaxWidth(260);
        localDetailPanel.setStyle("-fx-background-color: #1A1B25;");
        
        Label initialHint = new Label("点击节点查看详情\n右键点击设为研发目标");
        initialHint.setFont(Font.font("Microsoft YaHei", 13));
        initialHint.setTextFill(Style.TEXT_MUTED);
        initialHint.setWrapText(true);
        localDetailPanel.getChildren().add(initialHint);
        
        ScrollPane detailScrollPane = new ScrollPane(localDetailPanel);
        detailScrollPane.setPannable(false);
        detailScrollPane.setFitToWidth(true);
        detailScrollPane.setFitToHeight(false);
        detailScrollPane.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        detailScrollPane.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        detailScrollPane.setMinWidth(280);
        detailScrollPane.setMaxWidth(280);
        detailScrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        UnifiedScrollController.install(detailScrollPane);
        
        // 焦点反馈 UI 区域（独立于详情面板）
        VBox localFocusFeedback = new VBox(8);
        localFocusFeedback.setPadding(new Insets(12, 12, 12, 12));
        localFocusFeedback.setMinWidth(280);
        localFocusFeedback.setMaxWidth(280);
        localFocusFeedback.setStyle("-fx-background-color: #1F1B35; -fx-border-color: #B48DFF; -fx-border-width: 1; -fx-background-radius: 4; -fx-border-radius: 4;");
        localFocusFeedback.setVisible(false);
        localFocusFeedback.setManaged(false);
        
        Label focusFeedbackLabel = new Label("当前认知焦点：未设置");
        focusFeedbackLabel.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 14));
        focusFeedbackLabel.setTextFill(Color.web("#B48DFF"));
        focusFeedbackLabel.setWrapText(true);
        localFocusFeedback.getChildren().add(focusFeedbackLabel);
        
        // COLLAPSED 状态：只添加 header
        drawer.getChildren().add(drawerHeader);
        
        // 拖拽和缩放状态变量（首次构建后持久化在 lambda 闭包中，Tab 切换不重置）
        final double[] canvasScale = { cognitiveTreeScale };
        final double[] canvasTranslateX = { cognitiveTreeTranslateX };
        final double[] canvasTranslateY = { cognitiveTreeTranslateY };
        final boolean[] isDraggingCanvas = { false };
        final double[] dragStartX = { 0.0 };
        final double[] dragStartY = { 0.0 };

        // ScrollPane 作为 detailPanel 引用（VBox 在 ScrollPane 内部）
        final VBox[] currentDetailPanel = { localDetailPanel };
        final ScrollPane[] currentDetailScrollPane = { detailScrollPane };
        final ToggleButton[] currentDrawerToggleBtn = { localDrawerToggleBtn };
        final Runnable[] renderTree = { null };
        
        // ====================== 辅助方法 - findNodeById ======================
        final java.util.function.BiFunction<List<UnifiedNode>, String, UnifiedNode>[] findNodeById = new java.util.function.BiFunction[1];
        findNodeById[0] = (List<UnifiedNode> nodes, String id) -> {
            if (nodes == null || id == null) return null;
            for (UnifiedNode node : nodes) {
                if (id.equals(node.getId())) {
                    return node;
                }
            }
            return null;
        };
        
        // ====================== 辅助方法 - showUnifiedNodeDetail ======================
        // 使用 NodeInfoRenderer 五层认知结构语义面板（替代旧数值面板）
        final java.util.function.Consumer<String>[] showUnifiedNodeDetail = new java.util.function.Consumer[1];
        showUnifiedNodeDetail[0] = (String nodeId) -> {
            if (currentDetailPanel[0] == null) return;
            VBox detailPanel = currentDetailPanel[0];
            detailPanel.getChildren().clear();
            
            // 切换节点时重置滚动位置
            if (currentDetailScrollPane[0] != null) {
                UnifiedScrollController.reset(currentDetailScrollPane[0]);
            }
            
            // 面板刷新动画：opacity 0 → 1（淡入感）
            detailPanel.setOpacity(0);
            detailPanel.setTranslateY(6);
            
            if (nodeId == null) {
                Label hint = new Label("点击节点查看详情\n右键点击设为观察焦点");
                hint.setFont(Font.font("Microsoft YaHei", 13));
                hint.setTextFill(Style.TEXT_MUTED);
                hint.setWrapText(true);
                detailPanel.getChildren().add(hint);
            } else {
                System.out.println("[FRESH_RENDER] " + nodeId);
                // 委托给 NodeInfoRenderer 构建五层结构面板（纯 nodeId 驱动）
                NodeInfoRenderer.renderNodeDetail(nodeId, detailPanel);
            }
            
            // 淡入 + 滑动动画（120ms）
            javafx.animation.FadeTransition fade = new javafx.animation.FadeTransition(
                javafx.util.Duration.millis(120), detailPanel);
            fade.setFromValue(0);
            fade.setToValue(1);
            javafx.animation.TranslateTransition slide = new javafx.animation.TranslateTransition(
                javafx.util.Duration.millis(120), detailPanel);
            slide.setFromY(6);
            slide.setToY(0);
            
            javafx.animation.ParallelTransition parallel = new javafx.animation.ParallelTransition(fade, slide);
            parallel.play();
        };

        // ====================== 统一节点获取方法 - getCurrentUnifiedNodes ======================
        final java.util.function.Supplier<List<UnifiedNode>>[] getCurrentUnifiedNodes = new java.util.function.Supplier[1];
        getCurrentUnifiedNodes[0] = () -> {
            if (methodTreeEngine == null || observationTreeEngine == null) {
                System.out.println("[TreeError] Engine未初始化");
                return new ArrayList<>();
            }

            String type = currentTreeType[0];
            switch (type) {
                case "method":
                    return methodTreeEngine.getAllUnifiedNodes();
                case "observation":
                    return observationTreeEngine.getAllUnifiedNodes();
                case "identity":
                    return new ArrayList<>();
                case "shadow":
                    return new ArrayList<>();
                default:
                    System.out.println("[TreeWarn] 未知treeType: " + type);
                    return new ArrayList<>();
            }
        };

        // ====================== 统一节点UI构建方法 - buildUnifiedNodeCard ======================
        final java.util.function.Function<UnifiedNode, VBox>[] buildUnifiedNodeCard = new java.util.function.Function[1];
        buildUnifiedNodeCard[0] = (UnifiedNode node) -> {
            // 外层容器（仅定位，不参与视觉）
            VBox outerCard = new VBox(0);
            outerCard.setMinWidth(220);
            outerCard.setPrefWidth(220);
            outerCard.setMaxWidth(220);
            
            // 检查是否为当前焦点节点
            String currentFocus = deviation.engine.CognitiveFocusManager.getCurrentFocus();
            boolean isFocused = node.getId().equals(currentFocus);
            
            // 节点阶数判定 → 阶段颜色体系
            final String tier;
            final String stageName;     // 阶段语义名称
            final String stageBorderColor;  // 阶段边框色
            final String stageBgColor;      // 阶段背景色
            final String stageHoverBorderColor;
            final String stageHoverBgColor;
            
            String nodeIdForTier = node.getId();
            if (nodeIdForTier.equals("OBS_MEMORY_DEVIATION") || nodeIdForTier.equals("OBS_ANSWER_UNNAMED")) {
                tier = "third";
                stageName = "解释重构";
                stageBorderColor = "#6FA8FF";  // 蓝色（抽象解释）
                stageBgColor = "#161E30";
                stageHoverBorderColor = "#8BC0FF";
                stageHoverBgColor = "#1A2438";
            } else if (nodeIdForTier.equals("OBS_IGNORED_MOMENT") || nodeIdForTier.equals("OBS_EYE_CONTACT")) {
                tier = "second";
                stageName = "社会观察";
                stageBorderColor = "#7BCB8A";  // 绿色（观察增强）
                stageBgColor = "#16281E";
                stageHoverBorderColor = "#98DBA8";
                stageHoverBgColor = "#1A3026";
            } else {
                tier = "first";
                stageName = "感知异常";
                stageBorderColor = "#C0C0C0";  // 白灰（基础认知）
                stageBgColor = "#1E1E1E";
                stageHoverBorderColor = "#D8D8D8";
                stageHoverBgColor = "#242424";
            }
            
            // 研究状态指示器（必须在构建前声明）
            final deviation.model.ResearchStatus researchStatus;
            if (gameEngine != null && gameEngine.getResearchManager() != null) {
                researchStatus = gameEngine.getResearchManager().getResearchStatus(node.getId());
            } else {
                researchStatus = deviation.model.ResearchStatus.LOCKED;
            }
            
            // ===== 视觉层：StackPane（纯 layout 驱动） =====
            StackPane visualRoot = new StackPane();
            visualRoot.setMinWidth(220);
            visualRoot.setPrefWidth(220);
            visualRoot.setMaxWidth(220);
            visualRoot.setManaged(true);
            
            // 卡片级裁剪约束（防止子节点溢出边界）
            javafx.scene.shape.Rectangle cardClip = new javafx.scene.shape.Rectangle();
            cardClip.setArcWidth(16);
            cardClip.setArcHeight(16);
            visualRoot.setClip(cardClip);
            cardClip.widthProperty().bind(visualRoot.widthProperty());
            cardClip.heightProperty().bind(visualRoot.heightProperty());
            
            // 背景层（setManaged=false，不参与 layout 计算）
            javafx.scene.shape.Rectangle bgRect = new javafx.scene.shape.Rectangle();
            bgRect.setManaged(false); // 关键：排除 layout bounds
            bgRect.setArcWidth(16);
            bgRect.setArcHeight(16);
            
            // 边框层（setManaged=false，不参与 layout 计算）
            javafx.scene.shape.Rectangle borderRect = new javafx.scene.shape.Rectangle();
            borderRect.setManaged(false); // 关键：排除 layout bounds
            borderRect.setArcWidth(16);
            borderRect.setArcHeight(16);
            borderRect.setFill(javafx.scene.paint.Color.TRANSPARENT);
            
            visualRoot.getChildren().addAll(bgRect, borderRect);
            
            // 绑定尺寸（布局完成后同步，不影响 layout pass）
            visualRoot.widthProperty().addListener((obs, old, w) -> {
                bgRect.setWidth(w.doubleValue());
                borderRect.setWidth(w.doubleValue());
            });
            visualRoot.heightProperty().addListener((obs, old, h) -> {
                bgRect.setHeight(h.doubleValue());
                borderRect.setHeight(h.doubleValue());
            });
            
            // 统一样式应用函数（单帧一致性：同时更新 bg + border）
            final int[] borderWidth = {1};
            final String[] borderColor = {stageBorderColor};
            final String[] bgColor = {stageBgColor};
            
            // applyStyle: 每次调用都实时查询 runtime 状态（不使用闭包捕获的旧值）
            java.util.function.BiFunction<Boolean, Boolean, Void> applyStyle = (Boolean focused, Boolean hovered) -> {
                // 实时查询 runtime 状态（关键：不用闭包捕获的 researchStatus）
                deviation.model.ResearchStatus rtStatus = (gameEngine != null && gameEngine.getResearchManager() != null)
                    ? gameEngine.getResearchManager().getResearchStatus(node.getId())
                    : deviation.model.ResearchStatus.LOCKED;
                // 运行时状态优先级 > 交互状态
                if (rtStatus == deviation.model.ResearchStatus.RESEARCHING) {
                    bgColor[0] = "#2A2518";
                    borderColor[0] = "#FFB74D";
                    borderWidth[0] = 2;
                } else if (rtStatus == deviation.model.ResearchStatus.COMPLETED) {
                    bgColor[0] = "#1A2A1E";
                    borderColor[0] = "#4CAF50";
                    borderWidth[0] = 2;
                } else if (focused) {
                    bgColor[0] = "#282830";
                    borderColor[0] = "#FFFFFF";
                    borderWidth[0] = 2;
                } else if (hovered && rtStatus != deviation.model.ResearchStatus.LOCKED
                        && rtStatus != deviation.model.ResearchStatus.RESEARCHING
                        && rtStatus != deviation.model.ResearchStatus.COMPLETED) {
                    bgColor[0] = stageHoverBgColor;
                    borderColor[0] = stageHoverBorderColor;
                    borderWidth[0] = 1;
                } else {
                    bgColor[0] = stageBgColor;
                    borderColor[0] = stageBorderColor;
                    borderWidth[0] = 1;
                }
                bgRect.setFill(javafx.scene.paint.Color.web(bgColor[0]));
                borderRect.setStroke(javafx.scene.paint.Color.web(borderColor[0]));
                borderRect.setStrokeWidth(borderWidth[0]);
                return null;
            };
            
            applyStyle.apply(isFocused, false);
            
            // 内容层
            VBox contentBox = new VBox(4);
            contentBox.setPadding(new Insets(12, 15, 12, 15));
            contentBox.setMinWidth(220);
            contentBox.setPrefWidth(220);
            contentBox.setMaxWidth(220);
            
            visualRoot.getChildren().add(contentBox);
            
            outerCard.setOpacity(researchStatus == deviation.model.ResearchStatus.LOCKED ? 0.55 : 1.0);
            outerCard.getChildren().add(visualRoot);

            // 节点标题：阶段色标题（名称统一从 ObservationNodeDatabase 读取）
            String displayName = node.getDisplayName(); // fallback
            if (deviation.config.ObservationNodeDatabase.hasConfig(node.getId())) {
                displayName = deviation.config.ObservationNodeDatabase.getConfig(node.getId()).getTitle();
            }
            Label nodeTitle = new Label(displayName);
            nodeTitle.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 16));
            nodeTitle.setTextFill(Color.web(stageBorderColor)); // 标题颜色与阶段边框一致
            nodeTitle.setWrapText(true);
            nodeTitle.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            nodeTitle.setMaxWidth(220);
            nodeTitle.setMaxHeight(40);
            nodeTitle.setAlignment(Pos.CENTER);
            nodeTitle.setPadding(new Insets(6, 0, 6, 0));
            
            contentBox.getChildren().add(nodeTitle);
            
            // 状态标签
            String statusText;
            String statusColor;
            switch (researchStatus) {
                case COMPLETED:
                    statusText = "✓ 已完成";
                    statusColor = "#4CAF50";
                    break;
                case RESEARCHING:
                    statusText = "⚙ 研究中";
                    statusColor = "#FFB74D";
                    break;
                case AVAILABLE:
                    statusText = "可研究";
                    statusColor = "#64B5F6";
                    break;
                case LOCKED:
                default:
                    statusText = "未解锁";
                    statusColor = "#757575";
                    break;
            }
            Label statusLabel = new Label(statusText);
            statusLabel.setFont(Font.font(Style.FONT_FAMILY, 10));
            statusLabel.setTextFill(Color.web(statusColor));
            statusLabel.setAlignment(Pos.CENTER);
            statusLabel.setMaxWidth(220);
            statusLabel.setStyle("-fx-padding: 0 0 4 0;");
            contentBox.getChildren().add(statusLabel);
            
            // 研发进度条（仅 RESEARCHING / COMPLETED 显示）
            if (researchStatus == deviation.model.ResearchStatus.RESEARCHING 
                    || researchStatus == deviation.model.ResearchStatus.COMPLETED) {
                // 从 ResearchManager 读取真实进度（唯一数据源）
                double progressRatio = 0.0;
                int remainingWeeks = 0;
                int totalWeeks = 0;
                if (gameEngine != null && gameEngine.getResearchManager() != null) {
                    deviation.engine.ResearchManager rm = gameEngine.getResearchManager();
                    deviation.engine.ResearchState state = rm.getState();
                    
                    // progressRatio 统一用 getTaskProgress（COMPLETED 返回 1.0，RESEARCHING 返回实际进度）
                    progressRatio = rm.getTaskProgress(node.getId());
                    
                    if (researchStatus == deviation.model.ResearchStatus.RESEARCHING) {
                        remainingWeeks = state.getRemainingWeeks(node.getId());
                        deviation.model.ResearchNodeData data = rm.getResearchData(node.getId());
                        totalWeeks = (data != null) ? data.getResearchTime() : 0;
                    } else {
                        // COMPLETED：剩余0周，总周数从 config 读取
                        remainingWeeks = 0;
                        deviation.model.ResearchNodeData data = rm.getResearchData(node.getId());
                        totalWeeks = (data != null) ? data.getResearchTime() : 0;
                    }
                }
                progressRatio = Math.max(0.0, Math.min(1.0, progressRatio));
                
                // ===== 纯 layout 驱动进度条（方案A：完全交给 JavaFX） =====
                int fillWidth = (int) Math.round(190 * progressRatio); // 190 = 220 - 2*15 padding
                
                String progressColor = researchStatus == deviation.model.ResearchStatus.COMPLETED ? "#4CAF50" : "#FFB74D";
                
                // 单 Region 用 linear-gradient 同时绘制进度+轨道（无间隙）
                String gradient = String.format(
                    "-fx-background-color: linear-gradient(to right, %s 0px, %s %dpx, #333 %dpx, #333 190px); "
                    + "-fx-background-radius: 2;",
                    progressColor, progressColor, fillWidth, fillWidth
                );
                
                Region progressBar = new Region();
                progressBar.setStyle(gradient);
                progressBar.setMinWidth(190);
                progressBar.setPrefWidth(190);
                progressBar.setMaxWidth(190);
                progressBar.setMinHeight(3);
                progressBar.setPrefHeight(3);
                progressBar.setMaxHeight(3);
                
                // 研发周期文本标签
                Label weekLabel = new Label();
                weekLabel.setFont(Font.font(Style.FONT_FAMILY, 9));
                weekLabel.setTextFill(Color.web("#9BA0B5"));
                if (researchStatus == deviation.model.ResearchStatus.COMPLETED) {
                    weekLabel.setText("✓ 已完成");
                    weekLabel.setTextFill(Color.web("#4CAF50"));
                } else {
                    int completedWeeks = totalWeeks - remainingWeeks;
                    weekLabel.setText(completedWeeks + " / " + totalWeeks + " 周");
                }
                
                // 进度条容器（VBox 垂直排列）
                VBox progressContainer = new VBox(4, progressBar, weekLabel);
                progressContainer.setMaxWidth(190);
                progressContainer.setAlignment(Pos.CENTER_LEFT);
                
                contentBox.getChildren().add(progressContainer);
            }
            
            // Tooltip 承载阶段 + 状态信息（hover 显示，名称/描述统一从 ObservationNodeDatabase 读取）
            StringBuilder tooltip = new StringBuilder();
            tooltip.append("阶段：").append(stageName).append("\n");
            tooltip.append(displayName).append("\n");
            if (deviation.config.ObservationNodeDatabase.hasConfig(node.getId())) {
                String configDesc = deviation.config.ObservationNodeDatabase.getConfig(node.getId()).getDescription();
                if (configDesc != null && !configDesc.isEmpty()) {
                    tooltip.append(configDesc).append("\n");
                }
            }
            int progress = node.getProgress();
            int required = node.getRequiredProgress();
            double ratio = required == 0 ? 0.0 : (double) progress / required;
            String stateText;
            if (progress == 0) stateText = "尚未接触";
            else if (ratio < 0.3) stateText = "初次接触";
            else if (ratio < 0.6) stateText = "持续观察中";
            else if (ratio < 1.0) stateText = "结构已建立";
            else if (ratio == 1.0) stateText = "长期沉淀";
            else stateText = "认知稳定";
            tooltip.append("状态：").append(stateText);
            if (isFocused) tooltip.append("\n观察中...");
            javafx.scene.control.Tooltip cardTooltip = new javafx.scene.control.Tooltip(tooltip.toString());
            cardTooltip.setFont(Font.font(Style.FONT_FAMILY, 11));
            cardTooltip.setStyle("-fx-background-color: #2A2035; -fx-text-fill: #CCC; -fx-background-radius: 4;");
            Tooltip.install(outerCard, cardTooltip);
            
            String nodeId = node.getId();
            InteractionRouter.getInstance().registerNode(node);
            
            // ==================== 交互反馈（重构：左键查看 / 右键研发） ====================
            final boolean[] isHovered = { false };
            
            outerCard.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    // 左键：仅查看节点详情
                    System.out.println("[Click Routed] nodeId=" + nodeId + " left (view detail)");
                    InteractionRouter.getInstance().onLeftClick(nodeId);
                } else if (e.getButton() == MouseButton.SECONDARY) {
                    // 右键：开始/切换研发（核心交互）
                    System.out.println("[Click Routed] nodeId=" + nodeId + " right (start/switch research)");
                    
                    if (gameEngine != null && gameEngine.getResearchManager() != null) {
                        deviation.model.ResearchStatus status = gameEngine.getResearchManager().getResearchStatus(nodeId);
                        deviation.engine.ResearchManager rm = gameEngine.getResearchManager();
                        if (status == deviation.model.ResearchStatus.AVAILABLE) {
                            boolean started = rm.switchResearch(nodeId);
                            if (started) {
                                // 立即重建树以显示新状态（renderTree 会销毁所有旧卡片并重建）
                                if (currentTreeRenderFn != null) {
                                    currentTreeRenderFn.run();
                                }
                            }
                        } else if (status == deviation.model.ResearchStatus.LOCKED) {
                            System.out.println("[Research] locked: " + nodeId);
                        } else if (status == deviation.model.ResearchStatus.RESEARCHING) {
                            System.out.println("[Research] already researching: " + nodeId);
                        } else if (status == deviation.model.ResearchStatus.COMPLETED) {
                            System.out.println("[Research] already completed: " + nodeId);
                        }
                    }
                }
                e.consume();
            });
            
            outerCard.setOnMouseEntered(e -> {
                isHovered[0] = true;
                applyStyle.apply(isFocused, true);
            });
            outerCard.setOnMouseExited(e -> {
                isHovered[0] = false;
                applyStyle.apply(isFocused, false);
            });
            
            return outerCard;
        };

        // ====================== 统一渲染方法 - renderTree ======================
        renderTree[0] = () -> {
            System.out.println("[TreeType] 当前treeType=" + currentTreeType[0] + "（renderTree执行前）");
            System.out.println("[Render] localCanvasContent hashCode=" + localCanvasContent.hashCode());
            System.out.println("[Render] clear UI container (children=" + localCanvasContent.getChildren().size() + ")");
            
            // 【1】销毁所有旧 NodeCard 的完整生命周期
            // 遍历所有已注册的卡片，强制解除所有事件绑定
            for (javafx.scene.Node child : new ArrayList<>(localCanvasContent.getChildren())) {
                // 只有 VBox 类型是 NodeCard
                if (child instanceof VBox) {
                    VBox card = (VBox) child;
                    // 停止所有事件 handler
                    card.setOnMouseEntered(null);
                    card.setOnMouseExited(null);
                    card.setOnMouseClicked(null);
                    card.setOnMousePressed(null);
                    card.setOnMouseReleased(null);
                    card.setOnMouseMoved(null);
                    card.setOnMouseDragged(null);
                    // 停止所有动画
                    Object userData = card.getUserData();
                    if (userData instanceof javafx.animation.Timeline) {
                        ((javafx.animation.Timeline) userData).stop();
                    }
                    card.setUserData(null);
                    // 清除所有 children 引用
                    card.getChildren().clear();
                }
            }
            // 【2】清空容器
            localCanvasContent.getChildren().clear();
            
            String treeTypeToRender = currentTreeType[0];
            System.out.println("[无状态渲染] 渲染树类型: " + treeTypeToRender);
            
            List<UnifiedNode> allNodes = getCurrentUnifiedNodes[0].get();
            
            System.out.println("[TreeRender] treeType=" + treeTypeToRender + "，nodeCount=" + allNodes.size());
            
            if (allNodes.isEmpty()) {
                localCanvasContent.getChildren().clear();
                Label emptyLabel = new Label("观察树数据未加载");
                emptyLabel.setStyle("-fx-text-fill: #9BA0B5; -fx-font-size: 16px;");
                emptyLabel.setLayoutX(150);
                emptyLabel.setLayoutY(100);
                localCanvasContent.getChildren().add(emptyLabel);
                System.out.println("[无状态渲染] 无节点数据");
                return;
            }
            
            Map<Integer, List<UnifiedNode>> layerMap = new HashMap<>();
            for (UnifiedNode node : allNodes) {
                int layer = node.getLayer();
                layerMap.computeIfAbsent(layer, k -> new ArrayList<>()).add(node);
            }
            
            Map<Integer, String> layerNames = new HashMap<>();
            layerNames.put(0, treeTypeToRender.equals("method") ? "起始" : "第一阶");
            layerNames.put(1, treeTypeToRender.equals("method") ? "执行" : "第二阶");
            layerNames.put(2, treeTypeToRender.equals("method") ? "策略" : "第三阶");
            layerNames.put(3, "重构");
            layerNames.put(4, "顶层");
            
            Map<Integer, String[]> layerColors = new HashMap<>();
            layerColors.put(0, new String[]{"#C0C0C0", "#E6E6E6"}); // 阶段1：白灰
            layerColors.put(1, new String[]{"#7BCB8A", "#5BA86A"}); // 阶段2：绿色
            layerColors.put(2, new String[]{"#6FA8FF", "#4C88E0"}); // 阶段3：蓝色
            layerColors.put(3, new String[]{"#BB54FF", "#DB54CF"});
            layerColors.put(4, new String[]{"#E0548D", "#FF7070"});
            
            double startX = 150;
            double startY = 100;
            double layerGap = 180;  // 卡片极简化后间距收紧
            double nodeGap = 280;   // 宽度不变
            int maxLayer = layerMap.keySet().stream().mapToInt(i -> i).max().orElse(0);
            
            for (UnifiedNode toNode : allNodes) {
                if (toNode.getPrerequisites() == null) continue;
                
                for (String fromId : toNode.getPrerequisites()) {
                    UnifiedNode fromNode = findNodeById[0].apply(allNodes, fromId);
                    if (fromNode == null) continue;
                    
                    List<UnifiedNode> fromLayer = layerMap.get(fromNode.getLayer());
                    List<UnifiedNode> toLayer = layerMap.get(toNode.getLayer());
                    if (fromLayer == null || toLayer == null) continue;
                    
                    int fromIndex = fromLayer.indexOf(fromNode);
                    int toIndex = toLayer.indexOf(toNode);
                    
                    if (fromIndex >= 0 && toIndex >= 0) {
                        double fromCenterX = startX + (fromLayer.size() - 1) * nodeGap / 2.0;
                        double toCenterX = startX + (toLayer.size() - 1) * nodeGap / 2.0;
                        
                        // 连线终点：节点中心 = 节点 x + width/2 = 节点 x + 110
                        // y 偏移：卡片高度约 40px（仅标题 + padding），中心约 20 + padding 12 ≈ 32
                        double x1 = fromCenterX + (fromIndex - (fromLayer.size() - 1) / 2.0) * nodeGap + 110;
                        double y1 = startY + fromNode.getLayer() * layerGap + 32;
                        double x2 = toCenterX + (toIndex - (toLayer.size() - 1) / 2.0) * nodeGap + 110;
                        double y2 = startY + toNode.getLayer() * layerGap + 30;
                        
                        Line line = new Line(x1, y1, x2, y2);
                        line.setStroke(Color.web("#3A3D52"));
                        line.setStrokeWidth(2);
                        localCanvasContent.getChildren().add(line);
                    }
                }
            }
            
            for (int li = 0; li <= maxLayer; li++) {
                List<UnifiedNode> layerNodes = layerMap.get(li);
                if (layerNodes == null || layerNodes.isEmpty()) continue;
                
                String layerName = layerNames.getOrDefault(li, "层级" + li);
                String[] colors = layerColors.getOrDefault(li, new String[]{"#6BA3FF", "#4C8DFF"});
                
                Label layerLabel = new Label(layerName);
                layerLabel.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 18));
                Stop[] stops = new Stop[]{
                    new Stop(0, Color.web(colors[0])),
                    new Stop(1, Color.web(colors[1]))
                };
                LinearGradient lg = new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, stops);
                layerLabel.setTextFill(lg);
                layerLabel.setLayoutX(50);
                layerLabel.setLayoutY(startY + li * layerGap + 35);
                localCanvasContent.getChildren().add(layerLabel);
                
                int nodeCount = layerNodes.size();
                double thisLayerCenterX = startX + (nodeCount - 1) * nodeGap / 2.0;
                
                for (int ni = 0; ni < nodeCount; ni++) {
                    UnifiedNode node = layerNodes.get(ni);
                    
                    VBox card = buildUnifiedNodeCard[0].apply(node);
                    card.setId(node.getId()); // 同时设置 JavaFX id
                    
                    double nodeX = thisLayerCenterX + (ni - (nodeCount - 1) / 2.0) * nodeGap;
                    card.setLayoutX(nodeX);
                    card.setLayoutY(startY + li * layerGap + 30);
                    
                    // 右键焦点高亮已集成到 buildUnifiedNodeCard 的 applyStyle 中，无需重复设置
                    
                    localCanvasContent.getChildren().add(card);
                }
            }
            
            // 更新焦点反馈面板（renderTree 每次重绘时检查焦点状态）
            String currentFocus = deviation.engine.CognitiveFocusManager.getCurrentFocus();
            if (currentFocus != null && !currentFocus.isEmpty()) {
                // 统一使用 UnifiedNode.getDisplayName()，禁止 config.title 参与渲染
                String focusTitle = currentFocus;
                if (observationTreeEngine != null) {
                    for (deviation.model.UnifiedNode n : observationTreeEngine.getAllUnifiedNodes()) {
                        if (n.getId().equals(currentFocus)) {
                            focusTitle = n.getDisplayName();
                            break;
                        }
                    }
                }
                localFocusFeedback.setVisible(true);
                localFocusFeedback.setManaged(true);
                // 在 drawer 中显示反馈面板
                if (!drawer.getChildren().contains(localFocusFeedback)) {
                    drawer.getChildren().add(localFocusFeedback);
                }
                focusFeedbackLabel.setText("当前认知焦点：" + focusTitle);
                if (this.currentTreeFocusFeedbackLabel != null) {
                    this.currentTreeFocusFeedbackLabel.setText("当前认知焦点：" + focusTitle);
                }
            }
            
            // 保存当前视图状态（防止重建树时视角跳回初始位置）
            double savedScale = canvasScale[0];
            double savedTranslateX = canvasTranslateX[0];
            double savedTranslateY = canvasTranslateY[0];
            
            // 恢复视图状态
            localCanvasPane.setScaleX(savedScale);
            localCanvasPane.setScaleY(savedScale);
            localCanvasPane.setTranslateX(savedTranslateX);
            localCanvasPane.setTranslateY(savedTranslateY);
            
            System.out.println("[TreeType] 当前treeType=" + currentTreeType[0] + "（renderTree执行后）");
            System.out.println("[无状态渲染] 完成，添加了 " + localCanvasContent.getChildren().size() + " 个元素");
            System.out.println("[Render] renderTree completed, total children=" + localCanvasContent.getChildren().size());
            System.out.println("[View] viewport state restored: scale=" + savedScale + ", translate=(" + savedTranslateX + ", " + savedTranslateY + ")");
        };
        
        // 更新抽屉内容的本地方法（兼容旧代码，但优先使用showUnifiedNodeDetail）
        final java.util.function.Consumer<UnifiedNode>[] updateDrawer = (java.util.function.Consumer<UnifiedNode>[]) new java.util.function.Consumer[1];
        updateDrawer[0] = (UnifiedNode node) -> {
            if (currentDetailPanel[0] == null) return;
            showUnifiedNodeDetail[0].accept(node != null ? node.getId() : null);
        };
        
        // 切换按钮逻辑
        obsBtn.setOnAction(e -> {
            // 【3】treeType一致性验证 - 点击标签前
            System.out.println("[TreeType] 当前treeType=" + currentTreeType[0] + "（点击观察系前）");
            currentTreeType[0] = "observation";
            // 【3】treeType一致性验证 - 点击标签后
            System.out.println("[TreeType] 当前treeType=" + currentTreeType[0] + "（点击观察系后）");
            obsBtn.setStyle("-fx-background-color: #223045; -fx-text-fill: #4C8DFF; -fx-font-size: 12px; -fx-padding: 6 14 6 14; -fx-background-radius: 4 0 0 4; -fx-border-color: #4C8DFF; -fx-border-width: 1;");
            methodBtn.setStyle("-fx-background-color: #1E202A; -fx-text-fill: #9BA0B5; -fx-font-size: 12px; -fx-padding: 6 14 6 14; -fx-background-radius: 0 4 4 0; -fx-border-color: #3A3D52; -fx-border-width: 1 1 1 0;");
            renderTree[0].run();
        });
        methodBtn.setOnAction(e -> {
            // 【3】treeType一致性验证 - 点击标签前
            System.out.println("[TreeType] 当前treeType=" + currentTreeType[0] + "（点击方法系前）");
            currentTreeType[0] = "method";
            // 【3】treeType一致性验证 - 点击标签后
            System.out.println("[TreeType] 当前treeType=" + currentTreeType[0] + "（点击方法系后）");
            methodBtn.setStyle("-fx-background-color: #2A2035; -fx-text-fill: #B48DFF; -fx-font-size: 12px; -fx-padding: 6 14 6 14; -fx-background-radius: 0 4 4 0; -fx-border-color: #B48DFF; -fx-border-width: 1 1 1 0;");
            obsBtn.setStyle("-fx-background-color: #1E202A; -fx-text-fill: #9BA0B5; -fx-font-size: 12px; -fx-padding: 6 14 6 14; -fx-background-radius: 4 0 0 4; -fx-border-color: #3A3D52; -fx-border-width: 1;");
            renderTree[0].run();
        });

        Button backBtn = new Button("返回科目监控");
        backBtn.setStyle(TOGGLE_BTN);
        backBtn.setOnMouseEntered(e -> backBtn.setStyle(TOGGLE_BTN_HOVER));
        backBtn.setOnMouseExited(e -> backBtn.setStyle(TOGGLE_BTN));
        backBtn.setOnAction(e -> restoreFromWideView());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label zoomHint = new Label("拖拽画布移动 · 滚轮缩放 · 左键点击节点查看详情");
        zoomHint.setFont(Style.smallFont());
        zoomHint.setTextFill(Style.TEXT_MUTED);

        topBar.getChildren().addAll(title, obsBtn, methodBtn, spacer, zoomHint, backBtn);
        page.setTop(topBar);
        
        // 拖拽和缩放事件 — 统一使用 viewport 局部坐标（中心参考系）
        viewport.setOnMousePressed(e -> {
            if (e.getButton() == MouseButton.PRIMARY) {
                isDraggingCanvas[0] = true;
                dragStartX[0] = e.getX() - canvasTranslateX[0];
                dragStartY[0] = e.getY() - canvasTranslateY[0];
            }
        });
        viewport.setOnMouseReleased(e -> isDraggingCanvas[0] = false);
        viewport.setOnMouseDragged(e -> {
            if (isDraggingCanvas[0]) {
                canvasTranslateX[0] = e.getX() - dragStartX[0];
                canvasTranslateY[0] = e.getY() - dragStartY[0];
                localCanvasPane.setTranslateX(canvasTranslateX[0]);
                localCanvasPane.setTranslateY(canvasTranslateY[0]);
                cognitiveTreeTranslateX = canvasTranslateX[0];
                cognitiveTreeTranslateY = canvasTranslateY[0];
            }
        });
        viewport.addEventFilter(ScrollEvent.SCROLL, e -> {
            // modal 打开时，禁止认知树缩放
            if (ScrollContextManager.shouldRouteToModal()) {
                e.consume();
                return;
            }
            // 锚点缩放：使用冻结的 viewport 中心锚点，不随 layout 变化
            double mouseX = e.getX();
            double mouseY = e.getY();
            double anchorX = cognitiveTreeFixedCenterX;
            double anchorY = cognitiveTreeFixedCenterY;
            
            double mouseOffsetX = mouseX - anchorX;
            double mouseOffsetY = mouseY - anchorY;
            
            double delta = e.getDeltaY();
            double scaleFactor = delta > 0 ? 1.1 : 0.9;
            double oldScale = canvasScale[0];
            double newScale = oldScale * scaleFactor;
            if (newScale >= 0.3 && newScale <= 3.0) {
                double worldX = (mouseOffsetX - canvasTranslateX[0]) / oldScale;
                double worldY = (mouseOffsetY - canvasTranslateY[0]) / oldScale;
                
                canvasScale[0] = newScale;
                localCanvasPane.setScaleX(newScale);
                localCanvasPane.setScaleY(newScale);
                
                canvasTranslateX[0] = mouseOffsetX - worldX * newScale;
                canvasTranslateY[0] = mouseOffsetY - worldY * newScale;
                
                localCanvasPane.setTranslateX(canvasTranslateX[0]);
                localCanvasPane.setTranslateY(canvasTranslateY[0]);
                
                cognitiveTreeScale = newScale;
                cognitiveTreeTranslateX = canvasTranslateX[0];
                cognitiveTreeTranslateY = canvasTranslateY[0];
            }
            e.consume();
        });
        
        // 抽屉切换逻辑（两态模型：COLLAPSED ↔ EXPANDED）
        currentDrawerToggleBtn[0].setOnAction(e -> {
            if (currentDrawerToggleBtn[0].isSelected()) {
                // EXPANDED 状态
                currentDrawerToggleBtn[0].setText("<");
                drawer.setMaxWidth(320);
                drawer.setPrefWidth(320);
                if (!drawer.getChildren().contains(currentDetailPanel[0])) {
                    drawer.getChildren().add(currentDetailPanel[0]);
                }
                System.out.println("[Drawer] state → EXPANDED (320px)");
            } else {
                // COLLAPSED 状态
                currentDrawerToggleBtn[0].setText(">");
                drawer.getChildren().remove(currentDetailPanel[0]);
                drawer.setMaxWidth(40);
                drawer.setPrefWidth(40);
                System.out.println("[Drawer] state → COLLAPSED (40px)");
            }
        });
        
        // 给viewport设置clip + 冻结中心锚点（只捕获一次）
        final boolean[] centerFrozen = { false };
        viewport.layoutBoundsProperty().addListener((obs, oldBounds, newBounds) -> {
            Rectangle clip = new Rectangle(newBounds.getWidth(), newBounds.getHeight());
            viewport.setClip(clip);
            // 首次 layout 时冻结中心锚点，后续不再随 layout 变化
            if (!centerFrozen[0] && newBounds.getWidth() > 0 && newBounds.getHeight() > 0) {
                centerFrozen[0] = true;
                cognitiveTreeFixedCenterX = newBounds.getWidth() / 2.0;
                cognitiveTreeFixedCenterY = newBounds.getHeight() / 2.0;
                System.out.println("[Viewport] 冻结中心锚点: center=(" + cognitiveTreeFixedCenterX + ", " + cognitiveTreeFixedCenterY + ")");
            }
        });
        
        // 主布局
        BorderPane centerLayout = new BorderPane();
        centerLayout.setCenter(viewport);
        centerLayout.setRight(drawer);
        page.setCenter(centerLayout);

        // 强制初始化刷新
        System.out.println("[无状态渲染] 初始化强制刷新");
        renderTree[0].run();

        // ====================== 更新实例字段（供 Router 回调使用当前 UI 引用）======================
        this.currentTreeCanvasContent = localCanvasContent;
        this.currentTreeDetailPanel = localDetailPanel;
        this.currentTreeDetailScrollPane = detailScrollPane;
        this.currentTreeRenderFn = renderTree[0];
        this.currentTreeNodesSupplier = getCurrentUnifiedNodes[0];
        this.currentTreeFindNodeById = findNodeById[0];
        this.currentTreeShowDetail = showUnifiedNodeDetail[0];
        if (localDrawerToggleBtn != null) {
            this.currentDrawerToggleBtn = localDrawerToggleBtn;
        }
        this.currentTreeTypeRef = currentTreeType;
        this.currentTreeFocusFeedback = localFocusFeedback;
        this.currentTreeFocusFeedbackLabel = focusFeedbackLabel;
        this.currentTreeDrawer = drawer;
        this.currentTreeDrawerHeader = drawerHeader;
        
        // 缓存 viewport 实例（首次构建后不重建）
        this.cognitiveTreeViewport = viewport;
        this.cognitiveTreeCanvasPane = localCanvasPane;
        this.cognitiveTreeCanvasContentGroup = localCanvasContent;
        this.cognitiveTreeDrawer = drawer;
        this.cognitiveTreeDrawerHeader = drawerHeader;
        this.cognitiveTreeDetailPanel = localDetailPanel;
        this.cachedCognitiveTreePage = page;
        
        // 重新绑定 Router 回调（使用最新实例字段）
        bindRouterCallbacks();

        return page;
    }
    
    
    private Object getCurrentEngine() {
        if ("method".equals(treeType) && methodTreeEngine != null) {
            return methodTreeEngine;
        } else if (growthTreeEngine != null) {
            return growthTreeEngine;
        }
        return null;
    }

    // 已删除旧方法，使用统一的 renderTree()

    public void showMainView() {
        if (logExpanded) {
            logExpanded = false;
            logToggleButton.setText("展开日志");
        }
        currentViewMode = "main";

        // 切回主监控 Tab
        if (mainTabPane != null && !mainTabPane.getTabs().isEmpty()) {
            mainTabPane.getSelectionModel().select(0);
        }

        if (rightPanelHidden && rightPanelNode != null) {
            rightPanelNode.setVisible(true);
            rightPanelNode.setManaged(true);
            rightPanelHidden = false;
        }
        
        // 重建 subjectPanel 内容
        if (subjectPanel != null) {
            subjectPanel.getChildren().clear();
            subjectPanel.getChildren().addAll(buildSubjectTableNode());
            subjectPanel.setVisible(true);
        }
        if (cognitiveTreePane != null) {
            cognitiveTreePane.setVisible(false);
        }
    }

    public void showCognitiveTree() {
        if (logExpanded) {
            logExpanded = false;
            logToggleButton.setText("展开日志");
        }
        currentViewMode = "tree";
        
        // 隐藏右侧面板
        if (rightPanelNode != null) {
            rightPanelNode.setVisible(false);
            rightPanelNode.setManaged(false);
            rightPanelHidden = true;
        }
        
        // 内容已在 buildCognitiveTreePage() 中通过 renderTree() 渲染
    }

    // ======================== RIGHT: RANK + NPC (industrial dashboard) ========================
    private Node buildRightPanel() {
        // 如果已经构建过，只返回已保存的 panel
        if (rightPanelBuilt && rightPanelNode != null) {
            return (Node) rightPanelNode;
        }

        VBox panel = new VBox(8);
        panel.setStyle("-fx-background-color: #0D0F15;");
        panel.setPadding(new Insets(10));
        panel.setPrefWidth(400);
        panel.setMinWidth(380);
        panel.setMaxWidth(440);

        Label rankTitle = new Label("⚡ 班级竞争");
        rankTitle.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 15));
        rankTitle.setTextFill(Style.ACCENT_BLUE);

        // 排名表：ScrollPane + VBox（替代 TableView，消除 VirtualFlow 黑盒）
        // 只初始化一次
        if (rowsContainer == null) {
            rowsContainer = new VBox();
            rowsContainer.setStyle("-fx-background-color: #0A0C10;");
            rowsContainer.setMinHeight(360);

            rankScrollPane = new ScrollPane(rowsContainer);
            rankScrollPane.setFitToWidth(true);
            rankScrollPane.setStyle("-fx-background: #0A0C10; -fx-background-color: #0A0C10;");
            rankScrollPane.setMinHeight(360);
            rankScrollPane.setPrefHeight(450);
            rankScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        }

        System.out.println("[DEBUG-VBOX-ID] " + System.identityHashCode(rowsContainer));
        System.out.println("[DEBUG-SCROLL-CONTENT] " + System.identityHashCode(rankScrollPane.getContent()));

        System.out.println("[SCROLLPANE] content=" + rankScrollPane.getContent());

        // 布局尺寸正常，数据已就绪，直接触发 render
        UIFacade.getInstance().releaseBootstrapPending();
        bootstrapReleased = true;



        viewLastScoreBtn = new Button("查看最近成绩单");
        viewLastScoreBtn.setStyle(TOGGLE_BTN);
        viewLastScoreBtn.setOnMouseEntered(e -> viewLastScoreBtn.setStyle(TOGGLE_BTN_HOVER));
        viewLastScoreBtn.setOnMouseExited(e -> viewLastScoreBtn.setStyle(TOGGLE_BTN));
        viewLastScoreBtn.setVisible(false);
        viewLastScoreBtn.setManaged(false);
        viewLastScoreBtn.setMaxWidth(Double.MAX_VALUE);
        viewLastScoreBtn.setOnAction(e -> {
            if (lastExamStudents != null) {
                showExamScoreSheet(lastExamStudents, lastExamWeek, lastExamName);
            }
        });

        Label npcTitle = new Label("⚡ 对手动向");
        npcTitle.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 14));
        npcTitle.setTextFill(Style.ACCENT_BLUE);

        npcChangeArea = new TextArea();
        npcChangeArea.setEditable(false);
        npcChangeArea.setWrapText(true);
        npcChangeArea.setPrefHeight(150);
        npcChangeArea.setMinHeight(120);
        npcChangeArea.setStyle("-fx-background-color: #0D0F15; -fx-text-fill: #8890A0; -fx-font-size: 12; -fx-font-family: '" + Style.FONT_FAMILY + "';");

        panel.getChildren().addAll(rankTitle, rankScrollPane, viewLastScoreBtn, npcTitle, npcChangeArea);

        // 窗口显示后打印
        Platform.runLater(() -> {
            System.out.println("[PARENT] " + rankScrollPane.getParent());
            System.out.println("[SIZE] visible=" + rankScrollPane.isVisible()
                + " width=" + rankScrollPane.getWidth()
                + " height=" + rankScrollPane.getHeight());
        });

        rightPanelNode = panel;
        rightPanelBuilt = true;
        return panel;
    }

    // ======================== BOTTOM: FEEDBACK TERMINAL (latest only) ========================
    private Node buildLogPanel() {
        logPanel = new VBox();
        logPanel.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1;");

        HBox titleBar = new HBox(10);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(6, 10, 6, 10));
        titleBar.setStyle("-fx-background-color: #1E202A;");

        Label title = new Label("阶段反馈");
        title.setFont(Style.subtitleFont());
        title.setTextFill(Style.ACCENT_BLUE);

        logSummaryLabel = new Label("");
        logSummaryLabel.setFont(Style.smallFont());
        logSummaryLabel.setTextFill(Style.TEXT_TABLE);
        logSummaryLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(logSummaryLabel, Priority.ALWAYS);

        logToggleButton = new Button("展开日志");
        logToggleButton.setStyle(TOGGLE_BTN);
        logToggleButton.setOnMouseEntered(e -> logToggleButton.setStyle(TOGGLE_BTN_HOVER));
        logToggleButton.setOnMouseExited(e -> logToggleButton.setStyle(TOGGLE_BTN));
        logToggleButton.setOnAction(e -> toggleLogExpanded());

        titleBar.getChildren().addAll(title, logSummaryLabel, logToggleButton);

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.setStyle("-fx-background-color: #111217; -fx-control-inner-background: #111217; "
                + "-fx-text-fill: #E8EAF2; -fx-font-size: 13px; -fx-border-color: #3A3D52; -fx-border-width: 1 0 0 0;");

        logPanel.getChildren().addAll(titleBar, logArea);
        VBox.setVgrow(logArea, Priority.ALWAYS);
        logPanel.setPrefHeight(LOG_BOTTOM_H);
        logPanel.setMinHeight(LOG_BOTTOM_H);
        logPanel.setMaxHeight(LOG_BOTTOM_H + 60);
        return logPanel;
    }

    private void toggleLogExpanded() {
        logExpanded = !logExpanded;
        refreshLayout();
    }

    public boolean isLogExpanded() { return logExpanded; }

    public void setLogSummary(String summary) {
        logSummaryLabel.setText(summary);
    }

    private void refreshLayout() {
        logToggleButton.setText(logExpanded ? "收起日志" : "展开日志");

        if (mainTabPane == null) return;

        // 获取主监控 Tab（第一个 Tab）
        Tab monitorTab = mainTabPane.getTabs().isEmpty() ? null : mainTabPane.getTabs().get(0);
        if (monitorTab == null) return;

        if (logExpanded) {
            fullLogPanel = buildFullLogPanel();
            monitorTab.setContent(fullLogPanel);
        } else {
            if ("tree".equals(currentViewMode)) {
                BorderPane treePane = buildCognitiveTreePage();
                monitorTab.setContent(treePane);
            } else {
                // 重建 subjectPanel 内容
                subjectPanel.getChildren().clear();
                subjectPanel.getChildren().addAll(buildSubjectTableNode());
                monitorTab.setContent(subjectPanel);
            }
        }
        // 切回主监控 Tab
        mainTabPane.getSelectionModel().select(monitorTab);
    }

    public void refreshFullLogPanel() {
        if (!logExpanded) return;
        if (fullLogArea != null) {
            fullLogArea.setText(fullLogText.toString());
            fullLogArea.setScrollTop(Double.MAX_VALUE);
        }
    }

    private VBox buildFullLogPanel() {
        VBox panel = new VBox(6);
        panel.setStyle("-fx-background-color: #1E202A;");
        panel.setPadding(new Insets(8));
        panel.setMaxHeight(Double.MAX_VALUE);

        HBox topBar = new HBox(10);
        topBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("完整阶段日志");
        title.setFont(Style.titleFont());
        title.setTextFill(Style.ACCENT_BLUE);

        Button backBtn = new Button("返回科目监控");
        backBtn.setStyle(TOGGLE_BTN);
        backBtn.setOnMouseEntered(e -> backBtn.setStyle(TOGGLE_BTN_HOVER));
        backBtn.setOnMouseExited(e -> backBtn.setStyle(TOGGLE_BTN));
        backBtn.setOnAction(e -> {
            logExpanded = false;
            logToggleButton.setText("展开日志");
            restoreFromWideView();
        });

        topBar.getChildren().addAll(title, backBtn);

        fullLogArea = new TextArea();
        fullLogArea.setEditable(false);
        fullLogArea.setWrapText(true);
        fullLogArea.setMaxHeight(Double.MAX_VALUE);
        fullLogArea.setPrefHeight(Region.USE_COMPUTED_SIZE);
        fullLogArea.setStyle("-fx-background-color: #111217; -fx-control-inner-background: #111217; "
                + "-fx-text-fill: #E8EAF2; -fx-font-size: 14px; -fx-border-color: #3A3D52; "
                + "-fx-border-width: 1 0 0 0; -fx-padding: 8;");
        fullLogArea.setText(fullLogText.toString());
        fullLogArea.setScrollTop(Double.MAX_VALUE);

        panel.getChildren().addAll(topBar, fullLogArea);
        VBox.setVgrow(fullLogArea, Priority.ALWAYS);
        return panel;
    }

    private Node spacer(double height) {
        Region r = new Region();
        r.setPrefHeight(height);
        return r;
    }

    private Button navButton(String text, boolean active) {
        Button btn = new Button(text);
        btn.setStyle(active ? NAV_BTN_ON : NAV_BTN);
        return btn;
    }

    // 这个方法现在不用了，用 showCognitiveTree 替代
    public void switchToWideView(Node content) {
        showCognitiveTree();
    }

    public void restoreFromWideView() {
        if (rightPanelNode != null) {
            rightPanelNode.setVisible(true);
            rightPanelNode.setManaged(true);
            rightPanelHidden = false;
        }
        showMainView();
    }

    private <S, T> TableColumn<S, T> pctCol(String title, String prop, double ratio) {
        TableColumn<S, T> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(prop));
        c.setPrefWidth(ratio * 10);
        return c;
    }

    // ======================== PUBLIC API ========================
    public void setGrowthNodeItems(GrowthTreeEngine engine) {
        // 不再使用该功能，直接返回
        growthTreeEngine = engine;
    }

    public void setMethodTreeEngine(MethodTreeEngine engine) {
        methodTreeEngine = engine;
    }
    
    public void setObservationTreeEngine(ObservationTreeEngine engine) {
        observationTreeEngine = engine;
        // NodeInfoRenderer now reads directly from ObservationNodeDatabase (no engine registration needed)
    }
    
    public void setPredictionEngine(PredictionEngine engine) {
        this.predictionEngine = engine;
    }
    
    public void setBeliefEngine(BeliefEngine engine) {
        this.beliefEngine = engine;
    }
    
    public void setPresentationEngine(InformationPresentationEngine engine) {
        this.presentationEngine = engine;
    }
    
    private GameEngine gameEngine; // 用于引用我们的引擎和信息解锁
    private GameEventBus eventBus; // 统一事件总线（UI 通过 emit 发送事件）
    
    /** 公开方法：过周后刷新课表面板（直接更新，不再委托 render 避免循环） */
    public void refreshTimetable() {
        if (gameEngine == null || timetableWeekSelector == null || timetableRebuildGrid == null) return;
        // 防护：空 timetable 静默出现
        if (gameEngine.getGameState().getCurrentWeekTimetable() == null) {
            System.err.println("[TIMETABLE] refresh blocked: getCurrentWeekTimetable() == null");
            return;
        }
        javafx.application.Platform.runLater(() -> {
            UiStateGuard.assertFxThread();
            try {
                java.util.Map<Integer, deviation.school.timetable.WeekTimetable> all = gameEngine.getGameState().getAllTimetables();
                java.util.List<Integer> weeks = new java.util.ArrayList<>(all.keySet());
                java.util.Collections.sort(weeks);
                // 更新周选择器选项（屏蔽 onAction）
                timetableUpdatingCombo = true;
                timetableWeekSelector.getItems().clear();
                timetableWeekSelector.getItems().addAll(weeks);
                int latestWeek = weeks.isEmpty() ? 1 : weeks.get(weeks.size() - 1);
                timetableWeekSelector.setValue(latestWeek);
                timetableUpdatingCombo = false;
                // 屏蔽结束后直接 rebuild（唯一入口）
                timetableRebuildGrid.run();
            } catch (Exception e) {
                System.err.println("[TIMETABLE] refresh error: " + e.getMessage());
            }
        });
    }
    
    /** 设置 EventBus 实例，用于 UI 事件发送 */
    public void setEventBus(GameEventBus bus) {
        this.eventBus = bus;
    }

    /** Phase UI: 注入 engine 引用（周末决策页需要） */
    public void setEngine(GameEngine engine) { this.engine = engine; }


    /**
     * 统一渲染入口：接收 GameState，根据当前状态重新渲染所有 UI 组件。
     * UI 层唯一的状态渲染入口，替代分散的多路径调用。
     */
    public void render(deviation.model.GameState state) {
        if (state == null) return;
        deviation.model.Student player = state.getPlayer();
        int week = state.getCurrentWeek();
        
        // 更新内部状态
        this.player = player;
        this.currentWeek = week;
        
        // 刷新课表（复用现有刷新逻辑）
        refreshTimetable();
    }
    
    /** 公开方法：供外部在过周后主动刷新研发树（进度条更新） */
    public void refreshResearchTree() {
        if (currentTreeRenderFn != null) {
            javafx.application.Platform.runLater(() -> {
                currentTreeRenderFn.run();
            });
        }
    }
    
    public void setInformationUnlockEngine(GameEngine engine) {
        this.gameEngine = engine;
    }

    public void setCurrentWeekData(Student p, int w) { this.player = p; this.currentWeek = w; }

    private ViewMode getCurrentViewMode() {
        if (gameEngine != null && gameEngine.getGameState() != null) {
            return gameEngine.getGameState().getViewMode();
        }
        return ViewMode.NORMAL;
    }

    public void refreshJudgmentHint() {
        if (player != null && judgmentHintLabel != null) {
            judgmentHintLabel.setText(FeedbackEngine.generateJudgmentHint(player, currentWeek));
        }
    }

    private void refreshGrowthSummary() {
        // 不再使用该功能，直接返回
    }

    public WeeklyPlan getSelectedPlan() {
        WeeklyPlan plan = new WeeklyPlan();
        plan.setStrategy(getSelectedStrategy());
        plan.setMainSubject(subjectFromName(mainSubjectCombo.getValue()));
        plan.setKeepSubject(subjectFromName(keepSubjectCombo.getValue()));
        plan.setWeakSubject(subjectFromName(weakSubjectCombo.getValue()));
        plan.setLifeMode(lifeModeFromName(lifeModeCombo.getValue()));
        // 不再设置 growthNodeId
        return plan;
    }

    public Strategy getSelectedStrategy() {
        String name = strategyCombo.getValue();
        for (Strategy s : Strategy.values()) {
            if (s.getName().equals(name)) return s;
        }
        return Strategy.STABLE;
    }

    private Subject subjectFromName(String name) {
        for (Subject s : Subject.values()) if (s.getName().equals(name)) return s;
        return Subject.MATH;
    }

    private LifeMode lifeModeFromName(String name) {
        for (LifeMode m : LifeMode.values()) if (m.getName().equals(name)) return m;
        return LifeMode.STABLE_ROUTINE;
    }

    // ======================== UPDATE METHODS ========================
    public void updateStatusBar(Student player, int week) {
        updateStatusBarCallCount++;
        System.out.println("[DIAG-UI] updateStatusBar call #" + updateStatusBarCallCount + " | week=" + week);

        weekLabel.setText("第 " + week + " 周 / 20");
        weekTypeLabel.setText(WeekCalendar.getWeekDescription(week));

        ViewMode mode = getCurrentViewMode();
        StudentPerceptionView playerPv = new StudentPerceptionView(player, week, player.getClassRank(), mode);
        System.out.println("[STATUSBAR] playerScore=" + playerPv.getDisplayScoreStr() + " mode=" + mode);
        setBlockVal(totalScoreBlock, playerPv.getDisplayScoreStr());
        setBlockVal(classRankBlock, ScoreFormatter.formatRank(player.getClassRank()));
        setBlockVal(schoolRankBlock, "未知");

        // 其他 block 仍走 presentationEngine（如果可用）
        if (presentationEngine != null) {
            setBlockVal(predictionConfidenceBlock, presentationEngine.getConfidenceDisplay(player));
            String uncertaintyLevel = presentationEngine.getUncertaintyLevel(player);
            String levelText = "高";
            if ("low".equals(uncertaintyLevel)) {
                levelText = "低";
            } else if ("medium".equals(uncertaintyLevel)) {
                levelText = "中";
            }
            setBlockVal(uncertaintyLevelBlock, levelText);
        } else {
            setBlockVal(predictionConfidenceBlock, "40%");
            setBlockVal(uncertaintyLevelBlock, "高");
        }

        Label fl = (Label) fatigueBlock.getChildren().get(1);
        double fv = player.getFatigue();
        fl.setText(String.format("%.0f", fv));
        boolean fh = fv >= 70;
        fatigueWarn.setVisible(fh);
        fatigueWarn.setManaged(fh);
        fl.setTextFill(fh ? Style.ACCENT_RED : (fv > 50 ? Style.ACCENT_ORANGE : Style.TEXT_PRIMARY));
        fatigueBlock.setStyle(fh ? STYLE_STAT_BLOCK_WARN : STYLE_STAT_BLOCK);

        Label el = (Label) emotionBlock.getChildren().get(1);
        double ev = player.getEmotion();
        el.setText(String.format("%.0f", ev));
        boolean elow = ev <= 35;
        emotionWarn.setVisible(elow);
        emotionWarn.setManaged(elow);
        el.setTextFill(elow ? Style.ACCENT_RED : (ev < 50 ? Style.ACCENT_YELLOW : Style.TEXT_PRIMARY));
        emotionBlock.setStyle(elow ? STYLE_STAT_BLOCK_WARN : STYLE_STAT_BLOCK);

        setBlockVal(confidenceBlock, String.format("%.0f", player.getConfidence()));

        // 人格展示（生命周期系统）
        Identity identity = player.getIdentity();
        String identityText;
        boolean isCrisis = player.isIdentityCrisis();
        double strength = player.getIdentityStrength();
        int transitionWeeks = player.getIdentityTransitionWeeks();
        Identity previousIdentity = player.getPreviousIdentity();
        
        if (identity == Identity.NONE) {
            // 未固化时，显示占比最高的倾向
            double aggressive = player.getAggressiveTendency();
            double stable = player.getStableTendency();
            double recovery = player.getRecoveryTendency();
            double exploration = player.getExplorationTendency();
            double max = Math.max(Math.max(aggressive, stable), Math.max(recovery, exploration));
            if (max == aggressive) {
                identityText = String.format("极限执行中 %.0f%%", aggressive * 100);
            } else if (max == stable) {
                identityText = String.format("稳定管理中 %.0f%%", stable * 100);
            } else if (max == recovery) {
                identityText = String.format("恢复规划中 %.0f%%", recovery * 100);
            } else {
                identityText = String.format("信息猎手中 %.0f%%", exploration * 100);
            }
        } else {
            // 已固化，展示详细状态
            if (isCrisis && transitionWeeks > 0) {
                // 正在人格转变
                identityText = String.format("转变中 %.0f%%", (double)transitionWeeks / 8.0 * 100);
            } else if (isCrisis) {
                // 人格危机
                identityText = String.format("危机中 %d周", player.getCrisisWeeks());
            } else {
                // 稳定状态
                identityText = String.format("%s %.0f%%", identity.getName(), strength);
            }
            
            // 给已固化的人格上色
            Label identityVal = (Label) identityBlock.getChildren().get(1);
            if (isCrisis) {
                identityVal.setTextFill(Style.ACCENT_YELLOW);
            } else if (identity == Identity.EXTREME_EXECUTOR) {
                identityVal.setTextFill(Style.ACCENT_RED);
            } else if (identity == Identity.STEADY_MANAGER) {
                identityVal.setTextFill(Style.ACCENT_GREEN);
            } else if (identity == Identity.RECOVERY_PLANNER) {
                identityVal.setTextFill(Style.ACCENT_BLUE);
            } else if (identity == Identity.INFO_HUNTER) {
                identityVal.setTextFill(Style.ACCENT_PURPLE);
            }
        }
        setBlockVal(identityBlock, identityText);
    }
    
    // 更新学习页面的状态和关系
    public void updateStudyPageAndRelations(Student player) {
        if (fatigueBlock != null) {
            Label fl = (Label) fatigueBlock.getChildren().get(1);
            double fv = player.getFatigue();
            fl.setText(String.format("%.0f", fv));
            boolean fh = fv >= 70;
            fatigueWarn.setVisible(fh);
            fatigueWarn.setManaged(fh);
            fl.setTextFill(fh ? Style.ACCENT_RED : (fv > 50 ? Style.ACCENT_ORANGE : Style.TEXT_PRIMARY));
            fatigueBlock.setStyle(fh ? STYLE_STAT_BLOCK_WARN : STYLE_STAT_BLOCK);
        }
        
        if (emotionBlock != null) {
            Label el = (Label) emotionBlock.getChildren().get(1);
            double ev = player.getEmotion();
            el.setText(String.format("%.0f", ev));
            boolean elow = ev <= 35;
            emotionWarn.setVisible(elow);
            emotionWarn.setManaged(elow);
            el.setTextFill(elow ? Style.ACCENT_RED : (ev < 50 ? Style.ACCENT_YELLOW : Style.TEXT_PRIMARY));
            emotionBlock.setStyle(elow ? STYLE_STAT_BLOCK_WARN : STYLE_STAT_BLOCK);
        }
        
        if (confidenceBlock != null) {
            setBlockVal(confidenceBlock, String.format("%.0f", player.getConfidence()));
        }
        
        if (consistencyBlock != null) {
            Label cl = (Label) consistencyBlock.getChildren().get(1);
            double cv = player.getSelfConsistency();
            cl.setText(String.format("%.0f", cv));
            boolean clow = cv <= 35;
            consistencyWarn.setVisible(clow);
            consistencyWarn.setManaged(clow);
            cl.setTextFill(clow ? Color.rgb(200, 130, 220) : Style.TEXT_PRIMARY);
            consistencyBlock.setStyle(clow ? "-fx-background-color: #26202C; -fx-border-color: #5A3C68; -fx-border-width: 1;" : STYLE_STAT_BLOCK);
        }
        
        // 世界响应层展示
        if (classroomBlock != null) setBlockVal(classroomBlock, WorldResponseEngine.getClassroomAttitudeText(player));
        if (teacherBlock != null) setBlockVal(teacherBlock, WorldResponseEngine.getTeacherAttitudeText(player));
        if (familyBlock != null) setBlockVal(familyBlock, WorldResponseEngine.getFamilyAttitudeText(player));
        
        // 关系线展示
        if (teacherRelationshipBlock != null) setBlockVal(teacherRelationshipBlock, RelationshipEngine.getTeacherRelationshipText(player));
        if (rivalRelationshipBlock != null) setBlockVal(rivalRelationshipBlock, RelationshipEngine.getRivalRelationshipText(player));
        if (familyRelationshipBlock != null) setBlockVal(familyRelationshipBlock, RelationshipEngine.getFamilyRelationshipText(player));
        
        // 上色
        if (classroomBlock != null) {
            Label classVal = (Label) classroomBlock.getChildren().get(1);
            double reputation = player.getClassroomReputation();
            if (reputation > 30) classVal.setTextFill(Style.ACCENT_GREEN);
            else if (reputation < -30) classVal.setTextFill(Style.ACCENT_RED);
            else classVal.setTextFill(Style.TEXT_PRIMARY);
        }
        
        if (teacherBlock != null) {
            Label teacherVal = (Label) teacherBlock.getChildren().get(1);
            double attention = player.getTeacherAttention();
            if (attention > 60) teacherVal.setTextFill(Style.ACCENT_PURPLE);
            else if (attention < 30) teacherVal.setTextFill(Style.TEXT_MUTED);
            else teacherVal.setTextFill(Style.TEXT_PRIMARY);
        }
        
        if (familyBlock != null) {
            Label familyVal = (Label) familyBlock.getChildren().get(1);
            double pressure = player.getFamilyPressure();
            if (pressure > 60) familyVal.setTextFill(Style.ACCENT_RED);
            else if (pressure < 30) familyVal.setTextFill(Style.ACCENT_BLUE);
            else familyVal.setTextFill(Style.TEXT_PRIMARY);
        }
        
        if (teacherRelationshipBlock != null) {
            Label teacherRelVal = (Label) teacherRelationshipBlock.getChildren().get(1);
            double teacherRel = player.getRelationshipTeacher();
            if (teacherRel > 40) teacherRelVal.setTextFill(Style.ACCENT_GREEN);
            else if (teacherRel < -40) teacherRelVal.setTextFill(Style.ACCENT_RED);
            else teacherRelVal.setTextFill(Style.TEXT_PRIMARY);
        }
        
        if (rivalRelationshipBlock != null) {
            Label rivalRelVal = (Label) rivalRelationshipBlock.getChildren().get(1);
            double rivalRel = player.getRelationshipRival();
            if (rivalRel > 40) rivalRelVal.setTextFill(Style.ACCENT_GREEN);
            else if (rivalRel < -40) rivalRelVal.setTextFill(Style.ACCENT_RED);
            else rivalRelVal.setTextFill(Style.TEXT_PRIMARY);
        }
        
        if (familyRelationshipBlock != null) {
            Label familyRelVal = (Label) familyRelationshipBlock.getChildren().get(1);
            double familyRel = player.getRelationshipFamily();
            if (familyRel > 40) familyRelVal.setTextFill(Style.ACCENT_GREEN);
            else if (familyRel < -40) familyRelVal.setTextFill(Style.ACCENT_RED);
            else familyRelVal.setTextFill(Style.TEXT_PRIMARY);
        }
    }

    private void setBlockVal(VBox block, String text) {
        ((Label) block.getChildren().get(1)).setText(text);
    }

    public void updateExamIndicator(boolean hasExam) {
        examBlock.setVisible(hasExam);
        examBlock.setManaged(hasExam);
    }

    public void updateJudgmentHint(String text) {
        judgmentHintLabel.setText(text);
    }

    private int updateStatusBarCallCount = 0;

    public void updateSubjectTable(Student player, int week) {
        ObservableList<SubjectRow> rows = FXCollections.observableArrayList();
        for (Subject s : Subject.values()) {
            String scoreDisplay = presentationEngine != null
                ? presentationEngine.getSubjectScoreDisplay(player, s)
                : "—";
            rows.add(new SubjectRow(s, player.getSubjectState(s), week, scoreDisplay));
        }
        subjectTable.setItems(rows);
    }

    /** 根据 RankRow 数据创建一行 HBox（替代 TableView cellFactory） */
    private HBox createRowHBox(RankRow row, int index) {
        HBox hbox = new HBox(0);
        hbox.setAlignment(Pos.CENTER);
        hbox.setPrefHeight(38);
        hbox.setMinHeight(38);
        hbox.setMaxHeight(38);

        // 排名（45px，居中）
        Label rankLabel = new Label(row.getClassRankStr());
        rankLabel.setAlignment(Pos.CENTER);
        rankLabel.setPrefWidth(45);
        rankLabel.setMinWidth(45);
        rankLabel.setMaxWidth(45);
        rankLabel.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 12));
        // 排名颜色逻辑：
        if (row.getPhase() == 0) {
            rankLabel.setTextFill(Color.web("#666666"));
        } else if (row.isPlayer()) {
            rankLabel.setTextFill(Style.ACCENT_BLUE);
        } else if (row.getRankNum() == 1) {
            rankLabel.setTextFill(Style.ACCENT_GOLD);
        } else if (row.getRankNum() <= 3) {
            rankLabel.setTextFill(Color.web("#F0D080"));
        } else if (row.getRankNum() <= 10) {
            rankLabel.setTextFill(Color.web("#B0B8D0"));
        } else {
            rankLabel.setTextFill(Color.web("#6A7080"));
        }

        // 姓名（70px，左对齐）
        Label nameLabel = new Label(row.getName());
        nameLabel.setAlignment(Pos.CENTER_LEFT);
        nameLabel.setPrefWidth(70);
        nameLabel.setMinWidth(70);
        nameLabel.setMaxWidth(70);
        nameLabel.setPadding(new Insets(0, 0, 0, 4));
        if (row.isPlayer()) {
            nameLabel.setTextFill(Style.ACCENT_PURPLE);
            nameLabel.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 13));
        } else if (row.getPhase() == 0) {
            nameLabel.setTextFill(Color.web("#555555"));
            nameLabel.setFont(Font.font(Style.FONT_FAMILY, 13));
        } else {
            nameLabel.setTextFill(Style.TEXT_PRIMARY);
            nameLabel.setFont(Font.font(Style.FONT_FAMILY, 13));
        }

        // 总分（120px，居中，等宽字体）
        Label scoreLabel = new Label(row.getTotalScoreStr());
        scoreLabel.setAlignment(Pos.CENTER);
        scoreLabel.setPrefWidth(120);
        scoreLabel.setMinWidth(120);
        scoreLabel.setMaxWidth(120);
        boolean isPlayer = row.isPlayer();
        scoreLabel.setFont(Font.font("Consolas", isPlayer ? FontWeight.BOLD : FontWeight.NORMAL, 13));
        if (row.getPhase() == 0) {
            scoreLabel.setTextFill(Color.web("#555555"));
        } else if (isPlayer) {
            scoreLabel.setTextFill(Style.ACCENT_BLUE);
        } else if (row.getTotalScoreStr().contains("~")) {
            scoreLabel.setTextFill(Color.web("#C0C8E0"));
        } else {
            scoreLabel.setTextFill(Style.TEXT_PRIMARY);
        }

        // 趋势（50px，居中）
        Label changeLabel = new Label(row.getRankChangeStr());
        changeLabel.setAlignment(Pos.CENTER);
        changeLabel.setPrefWidth(50);
        changeLabel.setMinWidth(50);
        changeLabel.setMaxWidth(50);
        changeLabel.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 12));
        String changeText = row.getRankChangeStr();
        changeLabel.setTextFill(changeText.startsWith("↑") ? Style.ACCENT_GREEN :
                changeText.startsWith("↓") ? Style.ACCENT_RED : Color.web("#5A6070"));

        // 类型（100px，居中）
        String typeDisplay = row.getTypeStr().length() > 5 ? row.getTypeStr().substring(0, 5) + "…" : row.getTypeStr();
        Label typeLabel = new Label(typeDisplay);
        typeLabel.setAlignment(Pos.CENTER);
        typeLabel.setPrefWidth(100);
        typeLabel.setMinWidth(100);
        typeLabel.setMaxWidth(100);
        typeLabel.setFont(Font.font(Style.FONT_FAMILY, 11));
        typeLabel.setTextFill(row.getPhase() == 0 ? Color.web("#444444") : Color.web("#7A8090"));

        hbox.getChildren().addAll(rankLabel, nameLabel, scoreLabel, changeLabel, typeLabel);

        // 行样式
        if (row.getPhase() == 0) {
            hbox.setOpacity(0.45);
            hbox.setStyle("-fx-background-color: #0D0F15; -fx-border-color: transparent; -fx-border-width: 0 0 1 0;");
        } else if (row.isPlayer()) {
            hbox.setOpacity(1.0);
            hbox.setStyle("-fx-background-color: #0D1A2A; -fx-border-color: #2060C0; -fx-border-width: 0 0 1 2;");
        } else if (row.getRankNum() == 1) {
            hbox.setOpacity(1.0);
            hbox.setStyle("-fx-background-color: #1A1808; -fx-border-color: #3A3010; -fx-border-width: 0 0 1 0;");
        } else {
            hbox.setOpacity(1.0);
            String bg = index % 2 == 0 ? "#0F1218" : "#141720";
            hbox.setStyle("-fx-background-color: " + bg + "; -fx-border-color: #1A1E28; -fx-border-width: 0 0 1 0;");
        }

        // hover
        if (row.getPhase() >= 1) {
            hbox.setOnMouseEntered(e -> hbox.setStyle(hbox.getStyle() + " -fx-background-color: #1A2030;"));
            hbox.setOnMouseExited(e -> {
                if (row.getPhase() == 0) return;
                if (row.isPlayer()) {
                    hbox.setStyle("-fx-background-color: #0D1A2A; -fx-border-color: #2060C0; -fx-border-width: 0 0 1 2;");
                } else if (row.getRankNum() == 1) {
                    hbox.setStyle("-fx-background-color: #1A1808; -fx-border-color: #3A3010; -fx-border-width: 0 0 1 0;");
                } else {
                    String bg = index % 2 == 0 ? "#0F1218" : "#141720";
                    hbox.setStyle("-fx-background-color: " + bg + "; -fx-border-color: #1A1E28; -fx-border-width: 0 0 1 0;");
                }
            });
        }

        System.out.println("[ROW-CREATE] childCount=" + hbox.getChildren().size());
        return hbox;
    }

    /**
     * 排行榜数据更新。
     * 所有调用必须通过 UIRefreshScheduler 统一入口。
     */
    public void updateRankTable(List<Student> students) {
        // UI 事务锁
        if (uiTransactionActive && bootstrapReleased) {
            return;
        }
        uiTransactionActive = true;
        try {
            doUpdateRankTable(students);
        } finally {
            uiTransactionActive = false;
        }
    }

    private void doUpdateRankTable(List<Student> students) {
        // 空列表 guard
        if (students == null || students.isEmpty()) return;

        Student viewer = player != null ? player : students.get(0);

        // 分离排名列表
        List<RankEntry> rankingList = new ArrayList<>();
        List<RankEntry> lockedList = new ArrayList<>();
        for (Student s : students) {
            if (s.isPlayer() || InformationAccessController.canParticipateRanking(s)) {
                rankingList.add(new RankEntry(s, DataSourceRouter.getRankingScore(s)));
            } else {
                lockedList.add(new RankEntry(s, 0));
            }
        }

        // 排序
        rankingList.sort((a, b) -> Double.compare(b.latentScore, a.latentScore));

        // 构建行数据
        List<RankRow> rows = new ArrayList<>();
        int rank = 1;
        for (RankEntry entry : rankingList) {
            StudentPerceptionView pv = new StudentPerceptionView(viewer, entry.student, currentWeek, 0, ViewMode.NORMAL);
            rows.add(new RankRow(pv, rank++));
        }
        for (RankEntry entry : lockedList) {
            StudentPerceptionView pv = new StudentPerceptionView(viewer, entry.student, currentWeek, 0, ViewMode.NORMAL);
            rows.add(new RankRow(pv));
        }

        // 更新 VBox：清空并重建
        rowsContainer.getChildren().clear();
        for (int i = 0; i < rows.size(); i++) {
            RankRow row = rows.get(i);
            System.out.println("[DEBUG-ADD] rank=" + row.getRankNum() + " name=" + row.getName());
            rowsContainer.getChildren().add(createRowHBox(row, i));
        }

        System.out.println("children=" + rowsContainer.getChildren().size());
        System.out.println("height=" + rowsContainer.getHeight());
        System.out.println("bounds=" + rowsContainer.getBoundsInParent());

        // 强制 JavaFX layout pass，恢复 ScrollPane 内容渲染
        Platform.runLater(() -> {
            if (rowsContainer != null) {
                rowsContainer.applyCss();
                rowsContainer.layout();
            }
            if (rankScrollPane != null) {
                rankScrollPane.applyCss();
                rankScrollPane.layout();
                System.out.println("[AFTER-LAYOUT] viewport=" + rankScrollPane.getViewportBounds()
                    + " | contentH=" + (rowsContainer != null ? rowsContainer.getHeight() : "null")
                    + " | visible=" + rankScrollPane.isVisible());
            }
        });
    }

    public void setNpcPanelBlank() {
        npcChangeArea.setText("暂无有效对手情报。\n\n完成基础测评或进行观察类行动后，系统将记录可确认的排名变化。");
    }

    public void updateNpcChangeText(String text) {
        npcChangeArea.setText(text);
    }

    public void appendLog(String text) {
        // Feature Gate: 环境变化记录未解锁时，不记录日志
        if (gameEngine != null && gameEngine.getFeatureGate() != null 
                && !gameEngine.getFeatureGate().isEnvChangeRecordEnabled()) {
            return;
        }
        fullLogText.append(text).append("\n");
        if (latestFeedbackText.isEmpty()) {
            latestFeedbackText = text;
        } else {
            latestFeedbackText = latestFeedbackText + "\n" + text;
        }
        logArea.setText(latestFeedbackText);
        logArea.setScrollTop(Double.MAX_VALUE);
    }

    public void clearLog() {
        latestFeedbackText = "";
        logArea.clear();
    }

    public Button getAdvanceButton() { return advanceButton; }

    public void setAdvanceDisabled(boolean disabled) {
        advanceButton.setDisable(disabled);
        if (disabled) {
            advanceButton.setText("阶段已结算");
            advanceButton.setStyle(Style.CSS_BUTTON_DISABLED);
            advanceButton.setOnMouseEntered(null);
            advanceButton.setOnMouseExited(null);
        } else {
            advanceButton.setText("执行本周计划");
            advanceButton.setStyle(Style.CSS_BUTTON);
            advanceButton.setOnMouseEntered(e -> advanceButton.setStyle(Style.CSS_BUTTON_HOVER));
            advanceButton.setOnMouseExited(e -> advanceButton.setStyle(Style.CSS_BUTTON));
        }
    }

    public void disableAllCombos(boolean disabled) {
        ComboBox<String>[] combos = new ComboBox[]{mainSubjectCombo, keepSubjectCombo, weakSubjectCombo,
                lifeModeCombo};
        for (ComboBox<String> combo : combos) {
            combo.setDisable(disabled);
            if (disabled) {
                combo.setStyle("-fx-background-color: #16171F; -fx-border-color: #2A2D3A; -fx-border-width: 1; -fx-opacity: 1;");
                setComboCells(combo, true);
            } else {
                combo.setStyle("-fx-background-color: #1E202A; -fx-border-color: #3A3D52; -fx-border-width: 1;");
                setComboCells(combo, false);
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void setComboCells(ComboBox<String> combo, boolean disabled) {
        if (disabled) {
            combo.setButtonCell(disabledCell());
            combo.setCellFactory(lv -> disabledCell());
        } else {
            combo.setButtonCell(makeButtonCell());
            combo.setCellFactory(lv -> makePopupCell());
        }
    }

    private ListCell<String> disabledCell() {
        return new ListCell<String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTextFill(Color.rgb(155, 160, 181));
                setStyle("-fx-background-color: #16171F;");
            }
        };
    }

    private ListCell<String> makeButtonCell() {
        return new ListCell<String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTextFill(Color.rgb(240, 242, 248));
                setStyle("-fx-background-color: #1E202A;");
            }
        };
    }

    private ListCell<String> makePopupCell() {
        ListCell<String> cell = new ListCell<String>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                setTextFill(Color.rgb(232, 234, 242));
                setStyle("-fx-background-color: #1C1E28;");
            }
        };
        cell.setOnMouseEntered(e -> cell.setStyle("-fx-background-color: #2C2E3E;"));
        cell.setOnMouseExited(e -> cell.setStyle("-fx-background-color: #1C1E28;"));
        return cell;
    }

    // ======================== SubjectRow ========================
    public static class SubjectRow {
        private final String subjectName;
        private final String currentScoreStr;
        private final String changeStr;
        private final String masteryStr;
        private final String proficiencyStr;
        private final String forgettingStr;
        private final String riskTag;

        public SubjectRow(Subject s, SubjectState st, int week, String scoreDisplay) {
            boolean isBaseline = (week == 1);
            subjectName = s.getName();
            currentScoreStr = scoreDisplay;
            if (isBaseline) {
                changeStr = "基线";
            } else {
                double c = st.getCurrentScore() - st.getLastScore();
                changeStr = "—";
            }
            masteryStr = ScoreFormatter.format(st.getMastery());
            proficiencyStr = ScoreFormatter.format(st.getProficiency());
            forgettingStr = ScoreFormatter.format(st.getForgetting());
            riskTag = computeRiskTag(st, isBaseline);
        }

        private static String computeRiskTag(SubjectState st, boolean isBaseline) {
            double f = st.getForgetting();
            double p = st.getProficiency();
            double t = st.getTrend();

            if (isBaseline) {
                if (p <= 35) return "基线偏弱";
                if (f >= 25) return "存在隐患";
                if (st.getMastery() >= 45 && p >= 40) return "结构稳定";
                return "手感不足";
            }

            if (t <= -3) return "下滑";
            if (f >= 30) return "遗忘风险";
            if (p <= 40) return "手感不足";
            if (t >= 5) return "上升";
            return "稳定";
        }

        public String getSubjectName() { return subjectName; }
        public String getCurrentScoreStr() { return currentScoreStr; }
        public String getChangeStr() { return changeStr; }
        public String getMasteryStr() { return masteryStr; }
        public String getProficiencyStr() { return proficiencyStr; }
        public String getForgettingStr() { return forgettingStr; }
        public String getRiskTag() { return riskTag; }
    }

    // ======================== RankRow ========================
    public static class RankRow {
        private final String stableId;
        private final String classRankStr;
        private final String name;
        private final String totalScoreStr;
        private final String rankChangeStr;
        private final String typeStr;
        private final String biasNote;
        private final boolean isPlayer;
        private final int rankNum;
        private final int phase;

        public RankRow(StudentPerceptionView pv) {
            this(pv, pv.getDisplayRank());
        }

        public RankRow(StudentPerceptionView pv, int rank) {
            this.stableId = pv.getStudentId();
            this.classRankStr = ScoreFormatter.formatRank(rank);
            this.name = pv.getName();
            this.totalScoreStr = pv.getDisplayScoreStr();
            this.rankChangeStr = pv.getRankChangeStr();
            this.typeStr = pv.getTypeStr();
            this.biasNote = "";
            this.isPlayer = pv.isPlayer();
            this.rankNum = rank;
            this.phase = pv.getPhase();
        }

        public String getStableId() { return stableId; }
        public String getClassRankStr() { return classRankStr; }
        public String getName() { return name; }
        public String getTotalScoreStr() { return totalScoreStr; }
        public String getRankChangeStr() { return rankChangeStr; }
        public String getTypeStr() { return typeStr; }
        public String getBiasNote() { return biasNote; }
        public boolean isPlayer() { return isPlayer; }
        public int getRankNum() { return rankNum; }
        public int getPhase() { return phase; }
    }

    // ======================== EXAM SCORE SHEET ========================
    public void showExamScoreSheet(List<Student> allStudents, int week, String examName) {
        lastExamWeek = week;
        lastExamName = examName;
        lastExamStudents = new ArrayList<>(allStudents);
        if (viewLastScoreBtn != null) {
            viewLastScoreBtn.setVisible(true);
            viewLastScoreBtn.setManaged(true);
        }

        Stage scoreStage = new Stage();
        scoreStage.setTitle("第 " + week + " 周 " + examName + "成绩单");
        scoreStage.setMinWidth(1100);
        scoreStage.setMinHeight(600);

        VBox page = new VBox(10);
        page.setStyle("-fx-background-color: #1E202A;");
        page.setPadding(new Insets(12, 16, 12, 16));

        HBox topBar = new HBox(14);
        topBar.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("第 " + week + " 周 " + examName + "成绩单");
        title.setFont(Style.titleFont());
        title.setTextFill(Style.ACCENT_BLUE);
        Button closeBtn = new Button("关闭");
        closeBtn.setStyle(TOGGLE_BTN);
        closeBtn.setOnMouseEntered(e -> closeBtn.setStyle(TOGGLE_BTN_HOVER));
        closeBtn.setOnMouseExited(e -> closeBtn.setStyle(TOGGLE_BTN));
        closeBtn.setOnAction(e -> scoreStage.close());
        Button viewFbBtn = new Button("查看阶段反馈");
        viewFbBtn.setStyle(TOGGLE_BTN);
        viewFbBtn.setOnMouseEntered(e -> viewFbBtn.setStyle(TOGGLE_BTN_HOVER));
        viewFbBtn.setOnMouseExited(e -> viewFbBtn.setStyle(TOGGLE_BTN));
        viewFbBtn.setOnAction(e -> {
            scoreStage.close();
            toggleLogExpanded();
        });
        topBar.getChildren().addAll(title, closeBtn, viewFbBtn);

        // 难度等级显示（从 ExamResult DTO 读取，不计算）
        String diffLabel = "—";
        if (player != null && player.getLatestExamResult() != null) {
            diffLabel = player.getLatestExamResult().getDifficultyLabel();
        }
        Label diffL = new Label("难度 " + diffLabel);
        diffL.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 12));
        diffL.setTextFill(diffLabel.equals("A") ? Style.ACCENT_GREEN : (diffLabel.equals("B") ? Style.ACCENT_RED : Style.TEXT_SECONDARY));

        Label hint = new Label("总分包含综合能力（含副科），当前表格仅展示核心考试科目");
        hint.setFont(Font.font(Style.FONT_FAMILY, 12));
        hint.setTextFill(Style.TEXT_SECONDARY);

        List<Student> sorted = new ArrayList<>(allStudents);
        sorted.sort(Comparator.comparingInt(Student::getClassRank));

        Student viewer = player != null ? player : allStudents.get(0);

        VBox tableBox = new VBox(0);
        tableBox.getChildren().add(buildScoreHeaderRow());

        int count = 0;
        for (Student s : sorted) {
            tableBox.getChildren().add(buildScoreStudentRow(viewer, s, allStudents, count, week, ViewMode.EXAM));
            count++;
        }

        ScrollPane sp = new ScrollPane(tableBox);
        sp.setPannable(false);
        sp.setFitToWidth(true);
        sp.setFitToHeight(false);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        sp.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
        sp.setStyle("-fx-background-color: #1E202A; -fx-background: #1E202A;");
        UnifiedScrollController.install(sp);

        page.getChildren().addAll(topBar, diffL, hint, sp);
        VBox.setVgrow(sp, Priority.ALWAYS);

        Scene scoreScene = new Scene(page);
        scoreStage.setScene(scoreScene);
        scoreStage.show();
    }

    private HBox buildScoreHeaderRow() {
        HBox row = new HBox(0);
        row.setPadding(new Insets(4, 6, 4, 6));
        row.setStyle("-fx-background-color: #222435;");

        Label lName = new Label("姓名");
        lName.setPrefWidth(70);
        lName.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 13));
        lName.setTextFill(Style.TEXT_SECONDARY);
        lName.setAlignment(Pos.CENTER);
        row.getChildren().add(lName);

        for (Subject sb : Subject.coreSubjects()) {
            Label l = new Label(sb.getName());
            l.setPrefWidth(55);
            l.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 12));
            l.setTextFill(Style.TEXT_SECONDARY);
            l.setAlignment(Pos.CENTER);
            row.getChildren().add(l);
        }

        String[] extras = {"总分", "波动", "班排", "校排"};
        for (String ex : extras) {
            Label l = new Label(ex);
            l.setPrefWidth("波动".equals(ex) ? 45 : 70);
            l.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 12));
            l.setTextFill(Style.TEXT_SECONDARY);
            l.setAlignment(Pos.CENTER);
            row.getChildren().add(l);
        }

        return row;
    }

    private HBox buildScoreStudentRow(Student viewer, Student s, List<Student> allStudents, int rowIdx, int currentWeek, ViewMode mode) {
        HBox row = new HBox(0);
        row.setPadding(new Insets(3, 6, 3, 6));
        boolean isPlayer = s.isPlayer();

        StudentPerceptionView pv = new StudentPerceptionView(viewer, s, currentWeek, s.getClassRank(), mode);

        if (isPlayer) {
            row.setStyle("-fx-background-color: #1E1C2C;");
        } else if (pv.getDisplayRank() == 1) {
            row.setStyle("-fx-background-color: #1A1F18;");
        } else if (rowIdx % 2 == 0) {
            row.setStyle("-fx-background-color: #181A22;");
        } else {
            row.setStyle("-fx-background-color: #1C1E28;");
        }

        Label lName = new Label(pv.getName());
        lName.setPrefWidth(70);
        lName.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 13));
        lName.setTextFill(isPlayer ? Style.ACCENT_PURPLE : Style.TEXT_PRIMARY);
        lName.setAlignment(Pos.CENTER);
        row.getChildren().add(lName);

        // EXAM mode：只能通过 DataSourceRouter 读取 ExamResult（禁止直接访问 latent state）
        deviation.model.ExamResult examResult = s.getLatestExamResult();
        double examTotal = examResult != null ? examResult.getTotalScore() : 0;

        for (Subject sb : Subject.coreSubjects()) {
            double subjectScore = DataSourceRouter.getExamScore(s, sb);
            int subjRank = calculateSubjectRank(s, sb, allStudents);
            VBox cell = new VBox(1);
            cell.setPrefWidth(55);
            cell.setAlignment(Pos.CENTER);

            Label scoreL = new Label(ScoreFormatter.format(subjectScore));
            scoreL.setFont(Font.font(Style.FONT_FAMILY, 12));
            scoreL.setTextFill(isPlayer ? Style.TEXT_PRIMARY : Style.TEXT_TABLE);
            scoreL.setAlignment(Pos.CENTER);

            Color rankColor = scoreRankColor(subjRank);
            Label rankL = new Label(ScoreFormatter.formatRank(subjRank));
            rankL.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 11));
            rankL.setTextFill(rankColor);
            rankL.setAlignment(Pos.CENTER);

            cell.getChildren().addAll(scoreL, rankL);
            row.getChildren().add(cell);
        }

        Label totalL = new Label(ScoreFormatter.format(examTotal));
        totalL.setPrefWidth(65);
        totalL.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 13));
        totalL.setTextFill(isPlayer ? Style.ACCENT_BLUE : (pv.getDisplayRank() == 1 ? Style.ACCENT_GOLD : Style.TEXT_TABLE));
        totalL.setAlignment(Pos.CENTER);
        row.getChildren().add(totalL);

        // 波动标识：只读 DTO，不计算
        Label varianceL = new Label();
        varianceL.setPrefWidth(45);
        varianceL.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 12));
        varianceL.setAlignment(Pos.CENTER);
        if (examResult != null) {
            switch (examResult.getVariance()) {
                case UP:
                    varianceL.setText("↑");
                    varianceL.setTextFill(Style.ACCENT_GREEN);
                    break;
                case DOWN:
                    varianceL.setText("↓");
                    varianceL.setTextFill(Style.ACCENT_RED);
                    break;
                default:
                    varianceL.setText("→");
                    varianceL.setTextFill(Style.TEXT_SECONDARY);
            }
        } else {
            varianceL.setText("—");
            varianceL.setTextFill(Style.TEXT_SECONDARY);
        }
        row.getChildren().add(varianceL);

        Label crL = new Label(pv.getRankDisplayStr());
        crL.setPrefWidth(65);
        crL.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 13));
        crL.setTextFill(pv.getDisplayRank() == 1 ? Style.ACCENT_GREEN : Style.TEXT_PRIMARY);
        crL.setAlignment(Pos.CENTER);
        row.getChildren().add(crL);

        Label srL = new Label("第" + s.getSchoolRank());
        srL.setPrefWidth(65);
        srL.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 12));
        srL.setTextFill(Style.TEXT_SECONDARY);
        srL.setAlignment(Pos.CENTER);
        row.getChildren().add(srL);

        return row;
    }

    private Color scoreRankColor(int rank) {
        double pct = rank / 11.0;
        if (pct <= 0.10) return Style.ACCENT_GREEN;
        if (pct <= 0.35) return Style.ACCENT_BLUE;
        if (pct <= 0.70) return Style.ACCENT_YELLOW;
        return Style.ACCENT_RED;
    }

    private int calculateSubjectRank(Student target, Subject subject, List<Student> allStudents) {
        // 科目排名：基于 ExamResult（考试事实），而非 latent state
        deviation.model.ExamResult targetExam = target.getLatestExamResult();
        double score = targetExam != null ? targetExam.getSubjectScore(subject) : target.getSubjectState(subject).getCurrentScore();
        int higher = 0;
        for (Student s : allStudents) {
            deviation.model.ExamResult sExam = s.getLatestExamResult();
            double sScore = sExam != null ? sExam.getSubjectScore(subject) : s.getSubjectState(subject).getCurrentScore();
            if (sScore > score) higher++;
        }
        return higher + 1;
    }

    // ======================== EVENT DIALOG ========================
    public void showEventDialog(Event event, Student player, java.util.function.Consumer<Event.EventOption> onOptionChosen) {
        Stage dialogStage = new Stage();
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setTitle("事件发生");

        VBox root = new VBox(16);
        root.setStyle("-fx-background-color: #1E202A;");
        root.setPadding(new Insets(20, 24, 20, 24));

        // 事件类型标签
        Label typeLabel = new Label(event.getType().getName());
        typeLabel.setFont(Style.titleFont());
        if (event.getType() == Event.EventType.STRUCTURAL) {
            typeLabel.setTextFill(Style.ACCENT_GOLD);
        } else if (event.getType() == Event.EventType.IMPORTANT) {
            typeLabel.setTextFill(Style.ACCENT_PURPLE);
        } else {
            typeLabel.setTextFill(Style.ACCENT_BLUE);
        }

        // 事件标题
        Label titleLabel = new Label(event.getTitle());
        titleLabel.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 20));
        titleLabel.setTextFill(Style.TEXT_PRIMARY);

        // 分隔线
        Line separator = new Line(0, 0, 500, 0);
        separator.setStroke(Color.rgb(45, 48, 66));
        separator.setStrokeWidth(1.5);

        // 事件描述（根据人格显示）
        TextArea descriptionArea = new TextArea(event.getDescriptionForIdentity(player.getIdentity()));
        descriptionArea.setStyle("-fx-control-inner-background: #1A1C26; -fx-background-color: #1A1C26; -fx-text-fill: #E8EAF2; -fx-border-color: #2A2D3A; -fx-border-width: 1;");
        descriptionArea.setEditable(false);
        descriptionArea.setWrapText(true);
        descriptionArea.setPrefRowCount(6);
        descriptionArea.setFont(Font.font(Style.FONT_FAMILY, 14));

        // 选项区域
        VBox optionsBox = new VBox(12);
        optionsBox.setPadding(new Insets(8, 0, 0, 0));

        Label chooseLabel = new Label("选择你的应对方式：");
        chooseLabel.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 14));
        chooseLabel.setTextFill(Style.TEXT_SECONDARY);

        optionsBox.getChildren().add(chooseLabel);

        for (Event.EventOption option : event.getOptionsForIdentity(player.getIdentity())) {
            Button optionBtn = createOptionButton(option, player);
            optionBtn.setOnAction(e -> {
                dialogStage.close();
                onOptionChosen.accept(option);
            });
            optionsBox.getChildren().add(optionBtn);
        }

        root.getChildren().addAll(typeLabel, titleLabel, separator, descriptionArea, optionsBox);
        VBox.setVgrow(descriptionArea, Priority.SOMETIMES);

        Scene dialogScene = new Scene(root, 600, 550);
        dialogStage.setScene(dialogScene);
        dialogStage.showAndWait();
    }

    private Button createOptionButton(Event.EventOption option, Student player) {
        VBox content = new VBox(4);
        content.setPadding(new Insets(10, 14, 10, 14));

        Label textLabel = new Label(option.getText());
        textLabel.setFont(Font.font(Style.FONT_FAMILY, FontWeight.BOLD, 13));
        textLabel.setTextFill(Style.TEXT_PRIMARY);
        textLabel.setWrapText(true);

        String effectsText = option.getEffectsDescription(player.getIdentity());
        if (!effectsText.isEmpty()) {
            Label effectsLabel = new Label(effectsText);
            effectsLabel.setFont(Font.font(Style.FONT_FAMILY, 11));
            effectsLabel.setTextFill(Style.TEXT_SECONDARY);
            content.getChildren().addAll(textLabel, effectsLabel);
        } else {
            content.getChildren().add(textLabel);
        }

        Button btn = new Button();
        btn.setGraphic(content);
        btn.setStyle("-fx-background-color: #242632; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-cursor: hand;");
        btn.setMaxWidth(Double.MAX_VALUE);

        btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #2C2E3E; -fx-border-color: #4A4D62; -fx-border-width: 1; -fx-cursor: hand;"));
        btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: #242632; -fx-border-color: #3A3D52; -fx-border-width: 1; -fx-cursor: hand;"));

        return btn;
    }

    /**
     * RankEntry：排名表内部辅助类（仅用于排序，不暴露给 UI）
     */
    private static final class RankEntry {
        final Student student;
        final double latentScore;
        RankEntry(Student student, double latentScore) {
            this.student = student;
            this.latentScore = latentScore;
        }
    }
}
