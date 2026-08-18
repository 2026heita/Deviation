package deviation.ui.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UIStateStore {

    private final Map<String, Object> state = new HashMap<>();
    private final List<UIStateChangeListener> listeners = new ArrayList<>();

    public void setState(String key, Object value) {
        Object oldValue = state.get(key);
        state.put(key, value);
        notifyListeners(key, oldValue, value);
    }

    public Object getState(String key) {
        return state.get(key);
    }

    public Map<String, Object> getAllState() {
        return new HashMap<>(state);
    }

    private void notifyListeners(String key, Object oldValue, Object newValue) {
        for (UIStateChangeListener listener : listeners) {
            listener.onStateChange(key, oldValue, newValue);
        }
    }

    public void registerListener(UIStateChangeListener listener) {
        listeners.add(listener);
    }

    public void unregisterListener(UIStateChangeListener listener) {
        listeners.remove(listener);
    }
}
