package deviation.ui.state;

public interface UIStateChangeListener {
    void onStateChange(String key, Object oldValue, Object newValue);
}
