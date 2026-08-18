package deviation.ui;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/**
 * 全局异常处理：捕获未处理异常并显示错误覆盖层，替代白屏。
 */
public class GlobalExceptionHandler {

    /** 调试阶段关闭 overlay（让 IDE 直接显示 stacktrace） */
    public static boolean ENABLED = false;

    private static Scene mainScene;

    /** 设置主场景（用于显示错误覆盖层） */
    public static void setMainScene(Scene scene) {
        mainScene = scene;
    }

    /** 安装全局异常处理器 */
    public static void install() {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            System.err.println("[CRASH] Uncaught exception on thread: " + thread.getName());
            throwable.printStackTrace();
            if (ENABLED && mainScene != null) {
                Platform.runLater(() -> showCrashOverlay(thread, throwable));
            }
        });
    }

    /** 在 UI 层显示崩溃信息（居中 modal 对话框） */
    private static void showCrashOverlay(Thread thread, Throwable t) {
        Stage dialog = new Stage();
        dialog.initModality(Modality.APPLICATION_MODAL);
        dialog.initStyle(StageStyle.UTILITY);
        dialog.setTitle("程序异常");

        VBox root = new VBox(12);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #1a1a2e;");

        javafx.scene.control.Label title = new javafx.scene.control.Label("⚠ 程序异常");
        title.setStyle("-fx-text-fill: #ff6b6b; -fx-font-size: 22px; -fx-font-weight: bold;");

        javafx.scene.control.Label message = new javafx.scene.control.Label(t.getMessage() != null ? t.getMessage() : "(无消息)");
        message.setWrapText(true);
        message.setStyle("-fx-text-fill: #ff4444; -fx-font-size: 14px; -fx-font-family: monospace; -fx-font-weight: bold;");

        javafx.scene.control.Label info = new javafx.scene.control.Label(
            "线程: " + thread.getName() + "\n异常: " + t.getClass().getName());
        info.setStyle("-fx-text-fill: #aaa; -fx-font-size: 12px; -fx-font-family: monospace;");

        TextArea stackArea = new TextArea();
        stackArea.setEditable(false);
        java.io.StringWriter sw = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(sw));
        stackArea.setText(sw.toString());
        stackArea.setStyle("-fx-background-color: #111; -fx-text-fill: #ff9999; -fx-font-family: monospace; -fx-font-size: 11px;");
        stackArea.setPrefHeight(350);
        stackArea.setPrefWidth(700);

        ScrollPane scroll = new ScrollPane(stackArea);
        scroll.setPannable(false);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefHeight(350);
        UnifiedScrollController.install(scroll);

        javafx.scene.control.Button closeBtn = new javafx.scene.control.Button("关闭");
        closeBtn.setStyle("-fx-background-color: #ff6b6b; -fx-text-fill: white; -fx-font-size: 14px; -fx-padding: 8 20;");
        closeBtn.setOnAction(e -> dialog.close());

        root.getChildren().addAll(title, message, info, scroll, closeBtn);

        javafx.scene.Scene scene = new javafx.scene.Scene(root);
        dialog.setScene(scene);
        dialog.showAndWait();
    }
}
