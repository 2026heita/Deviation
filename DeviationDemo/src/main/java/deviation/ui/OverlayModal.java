package deviation.ui;

import deviation.ui.UnifiedScrollController;
import deviation.model.PlayerWeekPlanState;
import deviation.school.timetable.BlockType;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * 通用 OverlayModal — 课表自习选择 / 周末行为选择共用。
 *
 * 模式：
 *   STUDY   — 自习课选择（11 项：9 学科 + 休息 + 观察）
 *   WEEKEND — 周末大模块选择（18 项：9 学科 + 9 自由行为）
 *
 * 规则：
 * - 无 JavaFX 默认滚动条
 * - 无惯性滑动（即时响应）
 * - 选择后自动关闭 + 动画
 * - 工业风 + 神秘主义视觉
 * - 仅中间 scrollArea 滚动
 */
public class OverlayModal {

    /** 自习课选项 */
    private static final String[][] STUDY_OPTIONS = {
        {"语文", "arts"}, {"数学", "science"}, {"英语", "arts"},
        {"物理", "science"}, {"化学", "science"}, {"地理", "arts"},
        {"历史", "arts"}, {"政治", "arts"}, {"生物", "science"},
        {"娱乐/休息", "rest"}, {"观察", "observe"}
    };

    /** 周末选项：9 学习 + 9 自由行为 */
    private static final String[][] WEEKEND_OPTIONS = {
        // 学习类
        {"语文", "arts"}, {"数学", "science"}, {"英语", "arts"},
        {"物理", "science"}, {"化学", "science"}, {"地理", "arts"},
        {"历史", "arts"}, {"政治", "arts"}, {"生物", "science"},
        // 自由行为类
        {"深度刷题", "deep_practice"},
        {"错题回顾", "error_review"},
        {"自由放松", "free_relax"},
        {"补觉", "sleep"},
        {"社交", "social"},
        {"观察", "observe"},
        {"信息收集", "info_collect"},
        {"独自思考", "solo_think"},
        {"随意走走", "wander"}
    };

    public enum Mode { STUDY, WEEKEND }

    private final int dayIdx;
    private final int blockIdx;
    private final String dayName;
    private final String timeLabel;
    private final BlockType blockType;
    private final StackPane cell;
    private final GameEngineProvider engineProvider;
    private final GridRebuildCallback rebuildCallback;
    private final StackPane rootStackPane;
    private final Mode mode;
    private final String weekendPeriod;
    private final int targetWeek;  // 明确绑定的目标周

    public interface GameEngineProvider {
        PlayerWeekPlanState getWeekPlan(int week);  // 获取指定周的计划
        PlayerWeekPlanState getCurrentWeekPlan();   // 保留旧方法（其他地方可能使用）
        deviation.engine.GameEngine getEngine();
    }

    public interface GridRebuildCallback {
        void refreshCell(StackPane cell, BlockType type, int week, int dayIdx, int blockIdx);
    }

    /** 自习课构造 */
    public OverlayModal(int targetWeek, int dayIdx, int blockIdx, String dayName, String timeLabel,
                        BlockType blockType, StackPane cell,
                        GameEngineProvider engineProvider,
                        GridRebuildCallback rebuildCallback,
                        StackPane rootStackPane) {
        this(Mode.STUDY, targetWeek, dayIdx, blockIdx, dayName, timeLabel, blockType, cell,
             engineProvider, rebuildCallback, rootStackPane, null);
    }

    /** 周末构造 */
    public OverlayModal(Mode mode, int targetWeek, int dayIdx, String dayName, String weekendPeriod,
                        StackPane cell,
                        GameEngineProvider engineProvider,
                        GridRebuildCallback rebuildCallback,
                        StackPane rootStackPane) {
        this(mode, targetWeek, dayIdx, 0, dayName, weekendPeriod, BlockType.FREE_TIME, cell,
             engineProvider, rebuildCallback, rootStackPane, weekendPeriod);
    }

    private OverlayModal(Mode mode, int targetWeek, int dayIdx, int blockIdx, String dayName, String timeLabel,
                         BlockType blockType, StackPane cell,
                         GameEngineProvider engineProvider,
                         GridRebuildCallback rebuildCallback,
                         StackPane rootStackPane, String weekendPeriod) {
        this.mode = mode;
        this.targetWeek = targetWeek;
        this.dayIdx = dayIdx;
        this.blockIdx = blockIdx;
        this.dayName = dayName;
        this.timeLabel = timeLabel;
        this.blockType = blockType;
        this.cell = cell;
        this.engineProvider = engineProvider;
        this.rebuildCallback = rebuildCallback;
        this.rootStackPane = rootStackPane;
        this.weekendPeriod = weekendPeriod;
    }

    // ==================== 构建 ====================

    private Node cardRef;
    private Node dimmerRef;

    /** 构建遮罩 + 卡片，直接 add 到 rootStackPane */
    public void show() {
        ScrollContextManager.openModal();

        Pane dimmer = buildDimmer();
        dimmerRef = dimmer;
        VBox card = buildCard();
        cardRef = card;

        // 初始状态（动画用）
        card.setOpacity(0);
        card.setScaleX(0.92);
        card.setScaleY(0.92);

        rootStackPane.getChildren().add(dimmer);
        rootStackPane.getChildren().add(card);

        // dimmer: 填满 StackPane
        dimmer.setMinWidth(0);
        dimmer.setMinHeight(0);
        dimmer.prefWidthProperty().bind(rootStackPane.widthProperty());
        dimmer.prefHeightProperty().bind(rootStackPane.heightProperty());
        // card: 居中
        StackPane.setAlignment(card, Pos.CENTER);

        Timeline show = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(card.opacityProperty(), 0),
                new KeyValue(card.scaleXProperty(), 0.92, Interpolator.EASE_OUT),
                new KeyValue(card.scaleYProperty(), 0.92, Interpolator.EASE_OUT)),
            new KeyFrame(Duration.millis(160),
                new KeyValue(card.opacityProperty(), 1),
                new KeyValue(card.scaleXProperty(), 1.0, Interpolator.EASE_OUT),
                new KeyValue(card.scaleYProperty(), 1.0, Interpolator.EASE_OUT))
        );
        show.play();
    }

    private Pane buildDimmer() {
        Pane dimmer = new Pane();
        dimmer.setMinSize(0, 0);
        dimmer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        dimmer.prefWidthProperty().bind(rootStackPane.widthProperty());
        dimmer.prefHeightProperty().bind(rootStackPane.heightProperty());

        dimmer.setStyle(
            "-fx-background-color: linear-gradient(from 0% 0% to 100% 100%, "
            + "rgba(5,8,14,0.85), rgba(10,14,22,0.75));"
        );
        dimmer.setMouseTransparent(false);

        dimmer.setOnMouseClicked(e -> {
            hide();
            e.consume();
        });

        dimmer.addEventFilter(ScrollEvent.SCROLL, e -> {
            // modal 打开时，阻止所有滚动事件传播到父级
            e.consume();
        });

        return dimmer;
    }

    private VBox buildCard() {
        double cardW = mode == Mode.WEEKEND ? 500 : 480;
        double cardH = 720; // 自习和周末统一高度，一次容纳 8 个选项

        VBox contentBox = buildCardContent((int) cardW);
        StackPane corners = buildCornerAccents(cardW, cardH);

        // 固定尺寸 → StackPane 才能正确居中
        VBox cardWrapper = new VBox();
        cardWrapper.setPrefWidth(cardW);
        cardWrapper.setPrefHeight(cardH);
        cardWrapper.setMinWidth(cardW);
        cardWrapper.setMinHeight(cardH);
        cardWrapper.setMaxWidth(cardW);
        cardWrapper.setMaxHeight(cardH);
        cardWrapper.setStyle(
            "-fx-background-color: linear-gradient(to bottom, #15191F, #111217);"
            + "-fx-background-radius: 0;"
            + "-fx-border-color: #2A2E38;"
            + "-fx-border-width: 1;"
            + "-fx-border-radius: 0;"
            + "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.7), 20, 0, 0, 0);"
        );
        cardWrapper.getChildren().addAll(contentBox, corners);
        cardRef = cardWrapper;

        return cardWrapper;
    }

    private VBox buildCardContent(int cardWidth) {
        VBox contentBox = new VBox(0);
        int innerW = cardWidth - 56;
        contentBox.setPadding(new Insets(24, 28, 20, 28));
        contentBox.setSpacing(0);
        contentBox.setFillWidth(true);
        contentBox.setMaxWidth(innerW);
        contentBox.setPrefWidth(innerW);

        Line sep1 = buildSepLine(innerW - 16);
        contentBox.getChildren().add(buildHeader());
        contentBox.getChildren().add(sep1);

        ScrollPane scrollPane = buildScrollArea(innerW - 16);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        contentBox.getChildren().add(scrollPane);

        contentBox.getChildren().add(buildFooter(innerW - 16));

        return contentBox;
    }

    private StackPane buildCornerAccents(double w, double h) {
        StackPane corners = new StackPane();
        corners.setPrefWidth(w);
        corners.setPrefHeight(h);
        corners.setMouseTransparent(true);

        double s = 12;
        double o = 2;

        Polygon tl = new Polygon(o, o + s, o + s, o, o + s * 2, o, o + s * 2, o + 1, o + s, o + 1, o, o + s * 2);
        tl.setFill(Color.web("#2A2E38"));

        Polygon tr = new Polygon(w - o, o + s, w - o - s, o, w - o - s * 2, o, w - o - s * 2, o + 1, w - o - s, o + 1, w - o, o + s * 2);
        tr.setFill(Color.web("#2A2E38"));

        Polygon bl = new Polygon(o, h - o - s, o + s, h - o, o + s * 2, h - o, o + s * 2, h - o - 1, o + s, h - o - 1, o, h - o - s * 2);
        bl.setFill(Color.web("#2A2E38"));

        Polygon br = new Polygon(w - o, h - o - s, w - o - s, h - o, w - o - s * 2, h - o, w - o - s * 2, h - o - 1, w - o - s, h - o - 1, w - o, h - o - s * 2);
        br.setFill(Color.web("#2A2E38"));

        corners.getChildren().addAll(tl, tr, bl, br);
        return corners;
    }

    private VBox buildHeader() {
        VBox header = new VBox(6);
        header.setPadding(new Insets(0, 0, 16, 0));
        header.setFillWidth(true);

        String title = mode == Mode.WEEKEND
            ? "周末安排  " + dayName + "  ·  " + timeLabel
            : "安排  " + dayName + "  ·  " + timeLabel;

        javafx.scene.control.Label titleLbl = new javafx.scene.control.Label(title);
        titleLbl.setStyle(
            "-fx-text-fill: #C8D0E0;"
            + "-fx-font-family: 'Microsoft YaHei', Consolas;"
            + "-fx-font-size: 18px;"
            + "-fx-font-weight: bold;"
        );

        String sub = mode == Mode.WEEKEND
            ? "SYSTEM: WEEKEND INTERVENTION"
            : "SYSTEM: WEEK CYCLE INTERVENTION";
        javafx.scene.control.Label subLbl = new javafx.scene.control.Label(sub);
        subLbl.setStyle(
            "-fx-text-fill: #3A4252;"
            + "-fx-font-family: Consolas;"
            + "-fx-font-size: 9px;"
        );

        header.getChildren().addAll(titleLbl, subLbl);
        return header;
    }

    private ScrollPane buildScrollArea(int width) {
        VBox scrollContent = new VBox(0);
        // 自习选项少，间距拉大填充空间；周末选项多，紧凑排列
        scrollContent.setSpacing(mode == Mode.WEEKEND ? 8 : 10);
        scrollContent.setFillWidth(true);
        scrollContent.setPrefWidth(width);
        scrollContent.setMaxWidth(width);

        String[][] options = mode == Mode.WEEKEND ? WEEKEND_OPTIONS : STUDY_OPTIONS;
        for (String[] opt : options) {
            Node optionCard = buildOptionCard(opt[0], opt[1], width, mode);
            scrollContent.getChildren().add(optionCard);
        }

        ScrollPane scrollPane = new ScrollPane(scrollContent);
        scrollPane.setPrefWidth(width);
        scrollPane.setMaxWidth(width);
        scrollPane.setStyle(
            "-fx-background: transparent;"
            + "-fx-background-color: transparent;"
            + "-fx-border-color: transparent;"
            + "-fx-padding: 0;"
        );

        UnifiedScrollController.install(scrollPane);

        return scrollPane;
    }

    private VBox buildFooter(int width) {
        Line sep = buildSepLine(width);

        VBox footer = new VBox(6);
        footer.setPadding(new Insets(14, 0, 0, 0));
        footer.setFillWidth(true);

        PlayerWeekPlanState plan = engineProvider.getWeekPlan(targetWeek);
        String current = null;

        if (mode == Mode.WEEKEND && plan != null) {
            current = plan.getWeekendAction(dayIdx, weekendPeriod);
        } else if (plan != null) {
            current = plan.getStudyChoice(dayIdx, blockIdx);
        }

        javafx.scene.control.Label currentLbl = new javafx.scene.control.Label(
            "当前安排: " + (current != null ? current : "无"));
        currentLbl.setStyle(
            "-fx-text-fill: #4A5262;"
            + "-fx-font-family: Consolas;"
            + "-fx-font-size: 10px;"
        );

        footer.getChildren().addAll(sep, currentLbl);
        return footer;
    }

    private Line buildSepLine(double width) {
        Line sep = new Line(0, 0, width, 0);
        sep.setStroke(Color.web("#1E2230"));
        sep.setStrokeWidth(1);
        return sep;
    }

    // ==================== 选项卡片 ====================

    private Node buildOptionCard(String label, String type, int width, Mode m) {
        String bg, border, accent, desc;
        switch (type) {
            case "science":
                bg = "#141820"; border = "#4A6080"; accent = "#6AA0FF";
                desc = "提升逻辑与理科效率"; break;
            case "arts":
                bg = "#1A1420"; border = "#6A4060"; accent = "#D080C0";
                desc = "提升文科整理与记忆"; break;
            case "observe":
                bg = "#161220"; border = "#4A3060"; accent = "#A070E0";
                desc = "提升感知与事件敏锐度"; break;
            case "rest":
                bg = "#141A18"; border = "#305040"; accent = "#6FD08C";
                desc = "缓解压力，小幅恢复状态"; break;
            case "deep_practice":
                bg = "#1A1420"; border = "#6A4060"; accent = "#C080C0";
                desc = "深度刷题，巩固薄弱项"; break;
            case "error_review":
                bg = "#201A14"; border = "#6A5040"; accent = "#D0A060";
                desc = "回顾错题，查漏补缺"; break;
            case "free_relax":
                bg = "#141A18"; border = "#305040"; accent = "#6FD08C";
                desc = "自由放松，恢复精力"; break;
            case "sleep":
                bg = "#141820"; border = "#406080"; accent = "#80A0D0";
                desc = "补觉休息，降低疲劳"; break;
            case "social":
                bg = "#1A1820"; border = "#504060"; accent = "#B080D0";
                desc = "社交互动，恢复社交能量"; break;
            case "info_collect":
                bg = "#161820"; border = "#406040"; accent = "#80C0A0";
                desc = "收集信息，拓展视野"; break;
            case "solo_think":
                bg = "#181620"; border = "#4A3060"; accent = "#A080C0";
                desc = "独自思考，整理思绪"; break;
            case "wander":
                bg = "#161A18"; border = "#305040"; accent = "#70B090";
                desc = "随意走走，放空大脑"; break;
            default:
                bg = "#161620"; border = "#3A3A44"; accent = "#707080";
                desc = ""; break;
        }

        VBox card = new VBox(3);
        // 自习选项少，卡片加大内边距填充空间
        double cardPadding = m == Mode.WEEKEND ? 10 : 14;
        card.setPadding(new Insets(cardPadding, 16, cardPadding, 16));
        card.setSpacing(2);
        card.setPrefWidth(width);
        card.setMaxWidth(width);
        card.setCursor(javafx.scene.Cursor.HAND);

        String baseStyle =
            "-fx-background-color: " + bg + ";"
            + "-fx-border-color: " + border + ";"
            + "-fx-border-width: 1;"
            + "-fx-background-radius: 0;"
            + "-fx-border-radius: 0;";

        card.setStyle(baseStyle);

        StackPane wrapper = new StackPane();
        wrapper.setPrefWidth(width);
        wrapper.setMaxWidth(width);

        Rectangle accentBar = new Rectangle(0, 0, 3, 36);
        accentBar.setFill(Color.web(accent));
        accentBar.setOpacity(0.6);
        StackPane.setAlignment(accentBar, Pos.CENTER_LEFT);

        javafx.scene.control.Label mainLbl = new javafx.scene.control.Label(label);
        mainLbl.setStyle(
            "-fx-text-fill: " + accent + ";"
            + "-fx-font-family: 'Microsoft YaHei';"
            + "-fx-font-size: 14px;"
            + "-fx-font-weight: bold;"
        );

        javafx.scene.control.Label descLbl = new javafx.scene.control.Label(desc);
        descLbl.setStyle(
            "-fx-text-fill: #4A5262;"
            + "-fx-font-family: Consolas;"
            + "-fx-font-size: 10px;"
        );

        VBox inner = new VBox(2, mainLbl, descLbl);
        inner.setPadding(new Insets(0, 0, 0, 12));

        wrapper.getChildren().addAll(accentBar, inner);
        StackPane.setAlignment(inner, Pos.CENTER_LEFT);

        card.getChildren().add(wrapper);

        final String normalStyle = card.getStyle();
        final String hoverStyle =
            "-fx-background-color: " + bg + ";"
            + "-fx-border-color: " + accent + ";"
            + "-fx-border-width: 1.5;"
            + "-fx-background-radius: 0;"
            + "-fx-border-radius: 0;"
            + "-fx-effect: dropshadow(gaussian, " + accent + "20, 6, 0, 0, 0);";

        card.setOnMouseEntered(e -> {
            card.setStyle(hoverStyle);
            mainLbl.setStyle(
                "-fx-text-fill: " + accent + ";"
                + "-fx-font-family: 'Microsoft YaHei';"
                + "-fx-font-size: 14px;"
                + "-fx-font-weight: bold;"
                + "-fx-effect: dropshadow(gaussian, " + accent + "60, 4, 0, 0, 0);"
            );
            accentBar.setOpacity(1.0);
        });
        card.setOnMouseExited(e -> {
            card.setStyle(normalStyle);
            mainLbl.setStyle(
                "-fx-text-fill: " + accent + ";"
                + "-fx-font-family: 'Microsoft YaHei';"
                + "-fx-font-size: 14px;"
                + "-fx-font-weight: bold;"
            );
            accentBar.setOpacity(0.6);
        });

        card.setOnMouseClicked(e -> {
            e.consume();

            // B2: 防御检查 - 只允许编辑当前周且学期未完成
            deviation.model.GameState gameState = engineProvider.getEngine().getGameState();
            int currentWeek = gameState.getCurrentWeek();
            boolean isTermCompleted = gameState.isTermCompleted();

            if (targetWeek != currentWeek || isTermCompleted) {
                // 历史周或学期已完成，拒绝写入
                System.err.println("[OverlayModal] 拒绝写入: targetWeek=" + targetWeek
                    + ", currentWeek=" + currentWeek + ", termCompleted=" + isTermCompleted);
                hide();
                return;
            }

            // B3: 明确使用 targetWeek 获取计划
            PlayerWeekPlanState plan = engineProvider.getWeekPlan(targetWeek);
            if (plan != null) {
                if (mode == Mode.WEEKEND) {
                    // C: 只保存选择，不即时生效
                    plan.setWeekendAction(dayIdx, weekendPeriod, label);
                    // 删除 applyWeekendActionEffects(label);
                } else {
                    plan.setStudyChoice(dayIdx, blockIdx, label);
                }
            }
            if (rebuildCallback != null) {
                rebuildCallback.refreshCell(cell, blockType, targetWeek, dayIdx, blockIdx);
            }
            hide();
        });

        return card;
    }

    // ==================== 关闭 ====================

    private void hide() {
        ScrollContextManager.closeModal();

        final Node targetCard = cardRef;
        final Node targetDimmer = dimmerRef;

        if (targetCard == null) {
            rootStackPane.getChildren().removeIf(n -> {
                String s = n.getStyle();
                return s.contains("linear-gradient") || s.contains("rgba(5,8,14");
            });
            ScrollContextManager.closeModal();
            return;
        }

        Timeline hide = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(targetCard.opacityProperty(), 1),
                new KeyValue(targetCard.scaleXProperty(), 1.0),
                new KeyValue(targetCard.scaleYProperty(), 1.0)),
            new KeyFrame(Duration.millis(120),
                new KeyValue(targetCard.opacityProperty(), 0, Interpolator.EASE_IN),
                new KeyValue(targetCard.scaleXProperty(), 0.92, Interpolator.EASE_IN),
                new KeyValue(targetCard.scaleYProperty(), 0.92, Interpolator.EASE_IN))
        );
        hide.setOnFinished(e -> {
            rootStackPane.getChildren().remove(targetCard);
            if (targetDimmer != null && rootStackPane.getChildren().contains(targetDimmer)) {
                rootStackPane.getChildren().remove(targetDimmer);
            }
            ScrollContextManager.closeModal();
        });
        hide.play();
    }
}
