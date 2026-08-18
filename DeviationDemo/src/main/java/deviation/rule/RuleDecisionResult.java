package deviation.rule;

import deviation.action.ActionEvent;
import java.util.ArrayList;
import java.util.List;

public class RuleDecisionResult {

    private boolean finalBlock;
    private double finalConfidence;
    private double finalRisk;
    private List<ActionEvent> events;
    private List<RuleInfluence> influences;

    public RuleDecisionResult() {
        this.finalBlock = false;
        this.finalConfidence = 0.0;
        this.finalRisk = 0.0;
        this.events = new ArrayList<>();
        this.influences = new ArrayList<>();
    }

    public boolean isFinalBlock() {
        return finalBlock;
    }

    public void setFinalBlock(boolean finalBlock) {
        this.finalBlock = finalBlock;
    }

    public double getFinalConfidence() {
        return finalConfidence;
    }

    public void setFinalConfidence(double finalConfidence) {
        this.finalConfidence = finalConfidence;
    }

    public double getFinalRisk() {
        return finalRisk;
    }

    public void setFinalRisk(double finalRisk) {
        this.finalRisk = finalRisk;
    }

    public List<ActionEvent> getEvents() {
        return new ArrayList<>(events);
    }

    public void setEvents(List<ActionEvent> events) {
        this.events = new ArrayList<>(events);
    }

    public void addEvent(ActionEvent event) {
        this.events.add(event);
    }

    public List<RuleInfluence> getInfluences() {
        return new ArrayList<>(influences);
    }

    public void setInfluences(List<RuleInfluence> influences) {
        this.influences = new ArrayList<>(influences);
    }

    public void addInfluence(RuleInfluence influence) {
        this.influences.add(influence);
    }
}
