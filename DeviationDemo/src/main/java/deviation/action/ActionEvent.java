package deviation.action;

import java.util.HashMap;
import java.util.Map;

public abstract class ActionEvent {

    private String eventType;
    private long timestamp;
    private Map<String, Object> payload = new HashMap<>();

    public ActionEvent(String eventType) {
        this.eventType = eventType;
        this.timestamp = System.currentTimeMillis();
    }

    public String getEventType() {
        return eventType;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    public void put(String key, Object value) {
        payload.put(key, value);
    }

    public Object get(String key) {
        return payload.get(key);
    }
}
