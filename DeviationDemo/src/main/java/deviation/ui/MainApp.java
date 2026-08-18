package deviation.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        // Phase F: 全局异常处理
        GlobalExceptionHandler.install();

        GameController controller = new GameController();
        ViewFactory view = new ViewFactory();

        // 先设置 view 关系
        controller.setView(view);

        // 注入 EventBus 到 view
        view.setEventBus(controller.getEventBus());

        // 先构建UI，但不 refresh
        Scene scene = new Scene(view.buildRoot(), 1366, 768);
        view.setScene(scene);
        ViewFactory.applyStylesheet(scene);

        // Phase F: 注册场景用于 Crash Overlay
        GlobalExceptionHandler.setMainScene(scene);

        // 然后再注入 engine 和 初始化
        view.setEngine(controller.getEngine());
        controller.initialize();

        view.getAdvanceButton().setOnAction(e -> controller.advanceWeek());

        stage.setTitle("Deviation Demo - 中国高中成长策略模拟");
        stage.setScene(scene);
        stage.setMinWidth(1100);
        stage.setMinHeight(720);

        // 默认最大化
        stage.setMaximized(true);

        // F11 全屏切换
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.F11) {
                stage.setFullScreen(!stage.isFullScreen());
                event.consume();
            }
        });

        stage.show();
    }
}