package deviation.ui;

import deviation.action.ActionEvent;
import deviation.ui.state.UIStateStore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UIEventDispatcher {

    private final List<UIEventListener> listeners = new ArrayList<>();
    private final Map<String, UIEventHandler> handlerMap = new HashMap<>();
    private UIStateStore uiStateStore;

    public void registerListener(UIEventListener listener) {
        listeners.add(listener);
    }

    public void unregisterListener(UIEventListener listener) {
        listeners.remove(listener);
    }

    public void registerHandler(String eventType, UIEventHandler handler) {
        handlerMap.put(eventType, handler);
    }

    public void unregisterHandler(String eventType) {
        handlerMap.remove(eventType);
    }

    public void dispatch(ActionEvent event) {
        // 1. 直接 handler 处理（推荐路径）
        UIEventHandler handler = handlerMap.get(event.getEventType());
        if (handler != null) {
            handler.handle(event);
        }

        // 2. 广播监听器（扩展路径）
        for (UIEventListener listener : listeners) {
            listener.onEvent(event);
        }
    }

    public void dispatchAll(List<ActionEvent> events) {
        for (ActionEvent event : events) {
            dispatch(event);
        }
    }

    public void bindStateStore(UIStateStore store) {
        this.uiStateStore = store;
    }

    public UIStateStore getStateStore() {
        return uiStateStore;
    }
}
