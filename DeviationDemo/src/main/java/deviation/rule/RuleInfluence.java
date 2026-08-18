package deviation.rule;

import java.util.HashMap;
import java.util.Map;

public class RuleInfluence {

    private double confidenceDelta;
    private double riskDelta;
    private double priorityWeight;

    private boolean blockAction;
    private boolean modifyAction;

    private Map<String, Object> metadata = new HashMap<>();

    public RuleInfluence() {
        this.confidenceDelta = 0.0;
        this.riskDelta = 0.0;
        this.priorityWeight = 1.0;
        this.blockAction = false;
        this.modifyAction = false;
    }

    public double getConfidenceDelta() {
        return confidenceDelta;
    }

    public void setConfidenceDelta(double confidenceDelta) {
        this.confidenceDelta = confidenceDelta;
    }

    public double getRiskDelta() {
        return riskDelta;
    }

    public void setRiskDelta(double riskDelta) {
        this.riskDelta = riskDelta;
    }

    public double getPriorityWeight() {
        return priorityWeight;
    }

    public void setPriorityWeight(double priorityWeight) {
        this.priorityWeight = priorityWeight;
    }

    public boolean isBlockAction() {
        return blockAction;
    }

    public void setBlockAction(boolean blockAction) {
        this.blockAction = blockAction;
    }

    public boolean isModifyAction() {
        return modifyAction;
    }

    public void setModifyAction(boolean modifyAction) {
        this.modifyAction = modifyAction;
    }

    public Map<String, Object> getMetadata() {
        return new HashMap<>(metadata);
    }

    public void addMeta(String key, Object value) {
        metadata.put(key, value);
    }

    public Object getMeta(String key) {
        return metadata.get(key);
    }
}
