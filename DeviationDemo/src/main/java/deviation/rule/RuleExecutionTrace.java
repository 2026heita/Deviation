package deviation.rule;

import java.util.Map;

public class RuleExecutionTrace {

    private String ruleName;
    private RuleContext inputContextSnapshot;
    private RuleInfluence influence;
    private Map<String, Object> contextDiff;
    private long timestamp;
    private boolean stoppedExecution;

    public RuleExecutionTrace() {
        this.timestamp = System.currentTimeMillis();
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public RuleContext getInputContextSnapshot() {
        return inputContextSnapshot;
    }

    public void setInputContextSnapshot(RuleContext inputContextSnapshot) {
        this.inputContextSnapshot = inputContextSnapshot;
    }

    public RuleInfluence getInfluence() {
        return influence;
    }

    public void setInfluence(RuleInfluence influence) {
        this.influence = influence;
    }

    public Map<String, Object> getContextDiff() {
        return contextDiff;
    }

    public void setContextDiff(Map<String, Object> contextDiff) {
        this.contextDiff = contextDiff;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isStoppedExecution() {
        return stoppedExecution;
    }

    public void setStoppedExecution(boolean stoppedExecution) {
        this.stoppedExecution = stoppedExecution;
    }
}
