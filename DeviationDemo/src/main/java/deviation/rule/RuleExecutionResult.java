package deviation.rule;

import deviation.action.ActionEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RuleExecutionResult {

    private final RuleResult result;
    private final List<ActionEvent> events;

    public RuleExecutionResult(RuleResult result) {
        this.result = result;
        this.events = new ArrayList<>();
    }

    public RuleExecutionResult(RuleResult result, List<ActionEvent> events) {
        this.result = result;
        this.events = events != null ? events : new ArrayList<>();
    }

    public RuleExecutionResult(RuleResult result, ActionEvent event) {
        this.result = result;
        this.events = new ArrayList<>();
        if (event != null) {
            this.events.add(event);
        }
    }

    public RuleResult getResult() {
        return result;
    }

    public List<ActionEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }

    public void addEvent(ActionEvent event) {
        if (event != null) {
            this.events.add(event);
        }
    }
}
