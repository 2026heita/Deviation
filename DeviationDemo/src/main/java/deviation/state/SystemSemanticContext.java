package deviation.state;

import java.util.HashMap;
import java.util.Map;

public class SystemSemanticContext {

    private SystemState currentState;
    private double confidenceLevel;
    private double riskLevel;
    private boolean blocked;
    private Map<String, Object> derivedTags = new HashMap<>();

    public SystemSemanticContext() {}

    public SystemState getCurrentState() {
        return currentState;
    }

    public void setCurrentState(SystemState currentState) {
        this.currentState = currentState;
    }

    public double getConfidenceLevel() {
        return confidenceLevel;
    }

    public void setConfidenceLevel(double confidenceLevel) {
        this.confidenceLevel = confidenceLevel;
    }

    public double getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(double riskLevel) {
        this.riskLevel = riskLevel;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public void setBlocked(boolean blocked) {
        this.blocked = blocked;
    }

    public Map<String, Object> getDerivedTags() {
        return new HashMap<>(derivedTags);
    }

    public void addTag(String key, Object value) {
        derivedTags.put(key, value);
    }

    public Object getTag(String key) {
        return derivedTags.get(key);
    }
}
