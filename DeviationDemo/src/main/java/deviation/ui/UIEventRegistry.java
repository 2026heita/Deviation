package deviation.ui;

import deviation.action.ActionEvent;
import deviation.action.ActionEventTypes;
import deviation.ui.state.UIStateStore;
import java.util.Map;

public class UIEventRegistry {

    private final UIEventDispatcher dispatcher;
    private UIStateStore stateStore;

    public UIEventRegistry(UIEventDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    public UIEventRegistry(UIEventDispatcher dispatcher, UIStateStore stateStore) {
        this.dispatcher = dispatcher;
        this.stateStore = stateStore;
        dispatcher.bindStateStore(stateStore);
    }

    public void init() {
        // 注册 UI_TOAST 处理器
        dispatcher.registerHandler(ActionEventTypes.UI_TOAST, event -> {
            Object messageObj = event.get("message");
            String message = messageObj != null ? messageObj.toString() : "消息";
            System.out.println("[UI_TOAST] 显示提示: " + message);
        });

        // 注册 STATE_CHANGE 处理器 - 与 State Store 集成
        dispatcher.registerHandler(ActionEventTypes.STATE_CHANGE, event -> {
            Map<String, Object> payload = event.getPayload();
            System.out.println("[STATE_CHANGE] 更新UI状态: " + payload);

            // 如果 State Store 已绑定，同时更新状态
            if (stateStore != null) {
                Object keyObj = payload.get("key");
                Object valueObj = payload.get("value");
                if (keyObj != null && valueObj != null) {
                    stateStore.setState(keyObj.toString(), valueObj);
                }
            }
        });

        // 注册 ANIMATION_TRIGGER 处理器
        dispatcher.registerHandler(ActionEventTypes.ANIMATION_TRIGGER, event -> {
            Object animNameObj = event.get("animationName");
            String animName = animNameObj != null ? animNameObj.toString() : "default";
            System.out.println("[ANIMATION] 播放动画: " + animName);
        });

        // 注册 GAME_EVENT 处理器
        dispatcher.registerHandler(ActionEventTypes.GAME_EVENT, event -> {
            Object eventNameObj = event.get("eventName");
            String eventName = eventNameObj != null ? eventNameObj.toString() : "unknown";
            System.out.println("[GAME_EVENT] 游戏事件: " + eventName);
        });

        // 注册 CONFIDENCE_CHANGE 处理器 - 与 State Store 集成
        dispatcher.registerHandler(ActionEventTypes.CONFIDENCE_CHANGE, event -> {
            Object deltaObj = event.get("delta");
            Object newValueObj = event.get("newValue");
            Object reasonObj = event.get("reason");
            String delta = deltaObj != null ? deltaObj.toString() : "0";
            String newValue = newValueObj != null ? newValueObj.toString() : "0";
            String reason = reasonObj != null ? reasonObj.toString() : "unknown";
            System.out.println("[CONFIDENCE_CHANGE] 信心值变化: +" + delta + " → " + newValue + " (" + reason + ")");

            // 如果 State Store 已绑定，更新信心值状态
            if (stateStore != null && newValueObj != null) {
                stateStore.setState("confidence", newValueObj);
            }
        });

        System.out.println("[UIEventRegistry] 事件处理器初始化完成");
    }
}
