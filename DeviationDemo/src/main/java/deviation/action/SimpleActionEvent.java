package deviation.action;

public class SimpleActionEvent extends ActionEvent {

    public SimpleActionEvent(String eventType) {
        super(eventType);
    }

    public SimpleActionEvent(String eventType, String message) {
        super(eventType);
        this.put("message", message);
    }
}
