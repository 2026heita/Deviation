package deviation.ui;

import deviation.engine.GameEngine;
import deviation.gameplay.effect.EffectContainer;
import deviation.gameplay.effect.EffectType;
import deviation.gameplay.weekend.WeekendActionDefinition;
import deviation.gameplay.weekend.WeekendActionResolver;
import deviation.gameplay.weekend.WeekendActionType;
import deviation.gameplay.weekend.WeekendActionResult;
import deviation.model.GameState;
import deviation.model.Student;
import deviation.school.timetable.WeekendDay;
import deviation.school.timetable.WeekendTimeSlot;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.BoxBlur;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.Glow;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.util.*;

/**
 * 周末决策浮层：工业风 + 神秘主义的 WeekendAction 交互入口。
 *
 * 体验目标：
 * - 不是"安排课程"，而是"本周结构正在被系统重写"
 * - 玩家"正在为自己定义一个周末人格路径"
 *
 * 触发时机：WEEK_ADVANCED 事件后
 * 提交方式：一次性提交整周结构
 */
public class WeekendDecisionOverlay extends StackPane {

    private final GameState gameState;
    private final GameEngine engine;

    private final Map<WeekendDay, Map<WeekendTimeSlot, WeekendActionType>> selections = new EnumMap<>(WeekendDay.class);

    private VBox root;
    private Button commitBtn;
    private Label tracePanel;
    private Timeline traceAnimation;
    private final Random rng = new Random();

    // Slot → Label 映射
    private final Map<String, Label> slotStatusLabels = new HashMap<>();

    public WeekendDecisionOverlay(GameState state, GameEngine eng) {
        this.gameState = state;
        this.engine = eng;

        initSelections();
        buildUI();
        startTraceAnimation();
    }

    // ==================== 初始化 ====================

    private void initSelections() {
        int week = gameState.getCurrentWeek() - 1; // 刚结束的周
        for (WeekendDay day : WeekendDay.values()) {
            Map<WeekendTimeSlot, WeekendActionType> dayMap = new EnumMap<>(WeekendTimeSlot.class);
            var existing = gameState.getWeekendActions(week);
            if (existing != null && existing.containsKey(day)) {
                dayMap.putAll(existing.get(day));
            }
            for (WeekendTimeSlot slot : WeekendTimeSlot.values()) {
                dayMap.putIfAbsent(slot, WeekendActionType.FREE_RELAX); // 默认休息
            }
            selections.put(day, dayMap);
        }
    }

    // ==================== UI 构建 ====================

    private void buildUI() {
        setStyle("-fx-background-color: rgba(0,0,0,0.65);");
        setMouseTransparent(false);

        // 背景模糊效果
        setEffect(new BoxBlur(4, 4, 2));

        root = new VBox(16);
        root.setPadding(new Insets(30, 40, 20, 40));
        root.setAlignment(Pos.TOP_CENTER);
        root.setStyle(
            "-fx-background-color: linear-gradient(from 0% 0% to 100% 100%, #0B0F14, #101418, #0B0F14);"
            + "-fx-border-color: #1E2430; -fx-border-width: 1.5;"
            + "-fx-border-radius: 8; -fx-background-radius: 8;"
            + "-fx-effect: dropshadow(gaussian, rgba(100,140,200,0.15), 20, 0, 0, 4);"
        );
        root.setMaxWidth(850);
        root.setMaxHeight(620);
        root.setPrefWidth(850);
        root.setPrefHeight(620);

        // 1. 标题区
        root.getChildren().add(buildHeader());

        // 2. 主体：左侧结构树 + 右侧系统追踪
        HBox body = new HBox(20);
        body.setAlignment(Pos.TOP_CENTER);

        VBox structure = buildStructureTree();
        structure.setPrefWidth(500);

        tracePanel = new Label();
        tracePanel.setPrefWidth(260);
        tracePanel.setAlignment(Pos.TOP_LEFT);
        tracePanel.setPadding(new Insets(10));
        tracePanel.setStyle(
            "-fx-background-color: rgba(12,16,22,0.9);"
            + "-fx-border-color: #1A2233; -fx-border-width: 1;"
            + "-fx-border-radius: 4; -fx-background-radius: 4;"
        );
        updateTracePanel();

        body.getChildren().addAll(structure, tracePanel);
        root.getChildren().add(body);

        // 3. 确认按钮
        commitBtn = new Button("COMMIT WEEK STRUCTURE");
        commitBtn.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        commitBtn.setTextFill(Color.rgb(220, 200, 140));
        commitBtn.setPrefWidth(300);
        commitBtn.setPrefHeight(42);
        commitBtn.setStyle(
            "-fx-background-color: rgba(30,40,60,0.8);"
            + "-fx-border-color: #3A4A6A; -fx-border-width: 1.5;"
            + "-fx-border-radius: 4; -fx-background-radius: 4;"
            + "-fx-cursor: hand;"
        );
        commitBtn.setOnMouseEntered(e ->
            commitBtn.setStyle(commitBtn.getStyle() + "-fx-effect: dropshadow(gaussian, rgba(100,160,220,0.3), 8, 0, 0, 0);")
        );
        commitBtn.setOnMouseExited(e ->
            commitBtn.setStyle(
                "-fx-background-color: rgba(30,40,60,0.8);"
                + "-fx-border-color: #3A4A6A; -fx-border-width: 1.5;"
                + "-fx-border-radius: 4; -fx-background-radius: 4;"
                + "-fx-cursor: hand;"
            )
        );
        commitBtn.setOnAction(e -> commit());
        root.getChildren().add(commitBtn);

        // 入场动画
        root.setScaleX(0.9);
        root.setScaleY(0.9);
        root.setOpacity(0);

        root.setOnMouseClicked(e -> e.consume()); // 阻止点击穿透到背景

        getChildren().add(root);

        // fade-in
        FadeTransition ft = new FadeTransition(Duration.millis(300), root);
        ft.setFromValue(0);
        ft.setToValue(1);

        ScaleTransition st = new ScaleTransition(Duration.millis(300), root);
        st.setFromX(0.9); st.setFromY(0.9);
        st.setToX(1); st.setToY(1);

        ParallelTransition pt = new ParallelTransition(st, ft);
        pt.play();
    }

    // ==================== 标题 ====================

    private VBox buildHeader() {
        VBox box = new VBox(4);
        box.setAlignment(Pos.CENTER);

        Label title = new Label("WEEK END INTERVENTION");
        title.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        title.setTextFill(Color.rgb(200, 210, 230));
        title.setEffect(new DropShadow(4, 0, 0, Color.rgb(80, 120, 180, 0.3)));

        // 轻微闪烁
        Timeline blink = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(title.opacityProperty(), 1)),
            new KeyFrame(Duration.millis(400), new KeyValue(title.opacityProperty(), 0.85)),
            new KeyFrame(Duration.millis(800), new KeyValue(title.opacityProperty(), 1))
        );
        blink.setCycleCount(Timeline.INDEFINITE);
        blink.play();

        Label sub = new Label("SYSTEM: WEEK CYCLE TERMINATION DETECTED");
        sub.setFont(Font.font("Consolas", 10));
        sub.setTextFill(Color.rgb(120, 130, 155));
        sub.setOpacity(0.7);

        int week = gameState.getCurrentWeek();
        Label weekInfo = new Label("CYCLE → " + week + "  |  STRUCTURE SLOTS: 6");
        weekInfo.setFont(Font.font("Consolas", 9));
        weekInfo.setTextFill(Color.rgb(90, 100, 130));

        box.getChildren().addAll(title, sub, weekInfo);
        return box;
    }

    // ==================== 结构树 ====================

    private VBox buildStructureTree() {
        VBox box = new VBox(12);
        box.setAlignment(Pos.TOP_CENTER);

        for (WeekendDay day : WeekendDay.values()) {
            VBox dayBlock = buildDayBlock(day);
            box.getChildren().add(dayBlock);
        }

        return box;
    }

    private VBox buildDayBlock(WeekendDay day) {
        VBox dayBlock = new VBox(6);
        dayBlock.setPadding(new Insets(6, 10, 6, 10));
        dayBlock.setStyle(
            "-fx-background-color: rgba(16,20,28,0.6);"
            + "-fx-border-color: #1E2430; -fx-border-width: 1;"
            + "-fx-border-radius: 4;"
        );

        // Day header
        Label dayLabel = new Label(day.getDisplayName());
        dayLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 12));
        dayLabel.setTextFill(Color.rgb(180, 190, 210));
        dayBlock.getChildren().add(dayLabel);

        // Slots
        for (WeekendTimeSlot slot : WeekendTimeSlot.values()) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);

            // Tree line
            Label line = new Label("  └──");
            line.setFont(Font.font("Consolas", 11));
            line.setTextFill(Color.rgb(70, 80, 100));

            Label slotLabel = new Label(slot.getDisplayName());
            slotLabel.setFont(Font.font("Consolas", 11));
            slotLabel.setTextFill(Color.rgb(140, 150, 175));
            slotLabel.setPrefWidth(65);

            // Status badge (clickable)
            Label status = buildSlotBadge(day, slot);
            String key = day + "_" + slot;
            slotStatusLabels.put(key, status);

            row.getChildren().addAll(line, slotLabel, status);
            dayBlock.getChildren().add(row);
        }

        return dayBlock;
    }

    private Label buildSlotBadge(WeekendDay day, WeekendTimeSlot slot) {
        WeekendActionType action = selections.get(day).get(slot);
        WeekendActionDefinition def = WeekendActionResolver.getDefinition(action);

        Label badge = new Label("[" + def.getDisplayName() + "]");
        badge.setFont(Font.font("Consolas", 10));
        badge.setTextFill(def.getActionType() == WeekendActionType.OBSERVATION
            ? Color.rgb(160, 120, 200) : Color.rgb(180, 200, 220));
        badge.setStyle(
            "-fx-background-color: rgba(24,30,44,0.8);"
            + "-fx-border-color: #2A3044; -fx-border-width: 1;"
            + "-fx-border-radius: 3; -fx-background-radius: 3;"
            + "-fx-padding: 3 8 3 8;"
            + "-fx-cursor: hand;"
        );
        badge.setOnMouseClicked(e -> openActionPicker(day, slot, badge));

        return badge;
    }

    // ==================== Action Picker ====================

    private void openActionPicker(WeekendDay day, WeekendTimeSlot slot, Label badge) {
        // 弹出小窗口
        Stage picker = new Stage();
        picker.initStyle(StageStyle.TRANSPARENT);
        picker.setAlwaysOnTop(true);

        VBox card = new VBox(6);
        card.setPadding(new Insets(12));
        card.setStyle(
            "-fx-background-color: #12161E;"
            + "-fx-border-color: #2A3050; -fx-border-width: 1.5;"
            + "-fx-border-radius: 6; -fx-background-radius: 6;"
            + "-fx-effect: dropshadow(gaussian, rgba(60,80,140,0.3), 16, 0, 0, 2);"
        );

        Label title = new Label(day.getDisplayName() + " / " + slot.getDisplayName());
        title.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        title.setTextFill(Color.rgb(180, 190, 210));
        card.getChildren().add(title);

        for (WeekendActionType type : WeekendActionType.values()) {
            WeekendActionDefinition def = WeekendActionResolver.getDefinition(type);
            VBox actionCard = buildActionCard(day, slot, type, def, picker, badge);
            card.getChildren().add(actionCard);
        }

        Scene scene = new Scene(card);
        scene.setFill(Color.TRANSPARENT);
        picker.setScene(scene);

        // 定位到 badge 附近（相对于当前窗口）
        picker.initOwner(getScene().getWindow());
        double badgeSceneX = badge.localToScene(badge.getBoundsInLocal()).getMinX();
        double badgeSceneY = badge.localToScene(badge.getBoundsInLocal()).getMinY();
        double windowX = getScene().getWindow().getX();
        double windowY = getScene().getWindow().getY();
        picker.setX(windowX + badgeSceneX + 30);
        picker.setY(windowY + badgeSceneY + 30);

        picker.show();
    }

    private VBox buildActionCard(WeekendDay day, WeekendTimeSlot slot,
                                 WeekendActionType type, WeekendActionDefinition def,
                                 Stage picker, Label badge) {
        VBox card = new VBox(2);
        card.setPadding(new Insets(6, 10, 6, 10));
        card.setMouseTransparent(false);
        card.setCursor(Cursor.HAND);

        boolean isSelected = selections.get(day).get(slot) == type;
        String baseBorder = isSelected ? "#4A6080" : "#1E2430";

        card.setStyle(
            "-fx-background-color: " + (isSelected ? "rgba(30,45,65,0.6)" : "rgba(18,22,32,0.4)") + ";"
            + "-fx-border-color: " + baseBorder + "; -fx-border-width: 1;"
            + "-fx-border-radius: 3; -fx-background-radius: 3;"
        );

        // 名称
        Label name = new Label(def.getDisplayName());
        name.setFont(Font.font("Consolas", FontWeight.BOLD, 11));
        name.setTextFill(isSelected ? Color.rgb(160, 200, 240) : Color.rgb(200, 210, 225));

        // 倾向描述（模糊，不显示数值）
        Label desc = new Label("→ " + def.getDescription());
        desc.setFont(Font.font("Consolas", 9));
        desc.setTextFill(Color.rgb(120, 130, 155));

        // 效果预览（微弱提示）
        StringBuilder preview = new StringBuilder("  ");
        boolean first = true;
        for (WeekendActionDefinition.EffectTemplate t : def.getEffectTemplates()) {
            if (!first) preview.append("  ");
            String sign = t.getValue() >= 0 ? "+" : "";
            preview.append(sign).append(String.format("%.2f", t.getValue())).append(" ");
            // 只显示类型前缀
            preview.append(t.getType().getDisplayName().substring(0, Math.min(2, t.getType().getDisplayName().length())));
            first = false;
        }
        Label previewLabel = new Label(preview.toString());
        previewLabel.setFont(Font.font("Consolas", 9));
        previewLabel.setTextFill(Color.rgb(90, 110, 140));

        card.getChildren().addAll(name, desc, previewLabel);

        card.setOnMouseClicked(e -> {
            selections.get(day).put(slot, type);
            picker.close();
            // 更新 badge
            WeekendActionDefinition newDef = WeekendActionResolver.getDefinition(type);
            badge.setText("[" + newDef.getDisplayName() + "]");
            badge.setTextFill(type == WeekendActionType.OBSERVATION
                ? Color.rgb(160, 120, 200) : Color.rgb(180, 200, 220));
        });

        card.setOnMouseEntered(e ->
            card.setStyle(
                "-fx-background-color: rgba(30,40,55,0.6);"
                + "-fx-border-color: #3A4A6A; -fx-border-width: 1;"
                + "-fx-border-radius: 3; -fx-background-radius: 3;"
            )
        );
        card.setOnMouseExited(e ->
            card.setStyle(
                "-fx-background-color: " + (isSelected ? "rgba(30,45,65,0.6)" : "rgba(18,22,32,0.4)") + ";"
                + "-fx-border-color: " + (isSelected ? "#4A6080" : "#1E2430") + "; -fx-border-width: 1;"
                + "-fx-border-radius: 3; -fx-background-radius: 3;"
            )
        );

        return card;
    }

    // ==================== SystemTrace 侧栏 ====================

    private void updateTracePanel() {
        Student player = gameState.getPlayer();
        if (player == null) return;

        EffectContainer c = player.getEffectContainer();
        StringBuilder sb = new StringBuilder();

        sb.append("[ SYSTEM TRACE ]\n");
        sb.append("────────────────────\n");

        // 真实效果值 + 随机噪声
        addTraceLine(sb, "cognitive drift", formatDrift(c.getModifierSum(EffectType.COGNITIVE_BIAS)), rng.nextBoolean());
        addTraceLine(sb, "hidden bias", rng.nextBoolean() ? "unstable" : "dormant", true);
        addTraceLine(sb, "memory coherence", String.format("%.2f", 0.7 + rng.nextDouble() * 0.3), false);
        addTraceLine(sb, "mental pressure", formatLevel(c.getModifierSum(EffectType.MENTAL_PRESSURE)), false);
        addTraceLine(sb, "observation depth", formatLevel(c.getModifierSum(EffectType.OBSERVATION_SENSITIVITY)), true);
        addTraceLine(sb, "social energy", formatLevel(c.getModifierSum(EffectType.SOCIAL_ENERGY)), false);

        // 偶尔出现不可识别字段
        if (rng.nextDouble() < 0.25) {
            String[] unknownFields = {
                "unknown pressure: detected",
                "signal anomaly: marginal",
                "pattern echo: faint",
                "recursive thought: active",
                "boundary stability: ???",
            };
            sb.append("\n").append(unknownFields[rng.nextInt(unknownFields.length)]).append("\n");
        }

        sb.append("────────────────────\n");
        sb.append(String.format("week: %d\n", gameState.getCurrentWeek()));
        sb.append(String.format("structure: %d/6 assigned\n", countAssigned()));

        tracePanel.setText(sb.toString());
        tracePanel.setFont(Font.font("Consolas", 9));
        tracePanel.setTextFill(Color.rgb(130, 145, 170));
    }

    private void addTraceLine(StringBuilder sb, String name, String value, boolean highlight) {
        Color c = highlight ? Color.rgb(180, 160, 120) : Color.rgb(130, 145, 170);
        String colorStr = String.format("rgb(%d,%d,%d)",
            (int)(c.getRed()*255), (int)(c.getGreen()*255), (int)(c.getBlue()*255));
        // Since Label uses unified text fill, we'll just append plain text
        sb.append(String.format("%-20s %s\n", name, value));
    }

    private String formatDrift(double v) {
        if (v > 0.1) return "elevated";
        if (v > 0.03) return "mild";
        return "baseline";
    }

    private String formatLevel(double v) {
        if (v > 0.4) return "HIGH";
        if (v > 0.15) return "moderate";
        if (v > 0) return "low";
        return "depleted";
    }

    private int countAssigned() {
        int count = 0;
        for (var dayMap : selections.values()) {
            for (var action : dayMap.values()) {
                if (action != WeekendActionType.FREE_RELAX) count++;
            }
        }
        return count;
    }

    private void startTraceAnimation() {
        traceAnimation = new Timeline(
            new KeyFrame(Duration.seconds(4), e -> updateTracePanel())
        );
        traceAnimation.setCycleCount(Timeline.INDEFINITE);
        traceAnimation.play();
    }

    // ==================== Commit ====================

    private void commit() {
        int week = gameState.getCurrentWeek() - 1;

        // 屏幕轻微抖动
        ShakeTransition shake = new ShakeTransition(root, 120);
        shake.setOnFinished(e -> {
            // 写入 GameState + 应用效果
            Student player = gameState.getPlayer();
            if (player == null) return;

            for (var dayEntry : selections.entrySet()) {
                WeekendDay day = dayEntry.getKey();
                for (var slotEntry : dayEntry.getValue().entrySet()) {
                    WeekendTimeSlot slot = slotEntry.getKey();
                    WeekendActionType action = slotEntry.getValue();

                    gameState.setWeekendAction(week, day, slot, action);

                    WeekendActionResult result = WeekendActionResolver.resolve(
                        player, week, day, slot, action);
                    WeekendActionResolver.apply(player, result);
                    gameState.addWeekendResult(result);
                }
            }

            // 关闭浮层
            closeOverlay();
        });
        shake.play();

        commitBtn.setDisable(true);
        commitBtn.setText("COMMITTING...");
    }

    private void closeOverlay() {
        FadeTransition ft = new FadeTransition(Duration.millis(250), root);
        ft.setFromValue(1);
        ft.setToValue(0);
        ft.setOnFinished(e -> {
            if (traceAnimation != null) traceAnimation.stop();
            javafx.scene.layout.Pane parent = (javafx.scene.layout.Pane) getParent();
            if (parent != null) parent.getChildren().remove(this);
        });
        ft.play();
    }

    // ==================== Shake ====================

    private static class ShakeTransition extends Transition {
        private final Node node;
        private final int durationMs;

        ShakeTransition(Node node, int durationMs) {
            this.node = node;
            this.durationMs = durationMs;
            setCycleDuration(Duration.millis(durationMs));
        }

        @Override
        protected void interpolate(double frac) {
            double amplitude = 3.0 * (1 - frac);
            node.setTranslateX(Math.sin(frac * Math.PI * 8) * amplitude);
        }
    }
}
