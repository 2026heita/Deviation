package deviation.model;

public class SubjectState {
    private double mastery;
    private double proficiency;
    private double forgetting;
    private double confidence;
    private double trend;
    private double lastScore;
    private double currentScore;

    public SubjectState() {
        this.mastery = 40;
        this.proficiency = 35;
        this.forgetting = 20;
        this.confidence = 50;
        this.trend = 0;
        this.lastScore = 0;
        this.currentScore = 0;
    }

    public SubjectState clone() {
        SubjectState clone = new SubjectState();
        clone.mastery = this.mastery;
        clone.proficiency = this.proficiency;
        clone.forgetting = this.forgetting;
        clone.confidence = this.confidence;
        clone.trend = this.trend;
        clone.lastScore = this.lastScore;
        clone.currentScore = this.currentScore;
        return clone;
    }

    public double getMastery() { return mastery; }
    public void setMastery(double mastery) { this.mastery = clamp(mastery, 0, 100); }
    public void addMastery(double v) { setMastery(mastery + v); }

    public double getProficiency() { return proficiency; }
    public void setProficiency(double proficiency) { this.proficiency = clamp(proficiency, 0, 100); }
    public void addProficiency(double v) { setProficiency(proficiency + v); }

    public double getForgetting() { return forgetting; }
    public void setForgetting(double forgetting) { this.forgetting = clamp(forgetting, 0, 100); }
    public void addForgetting(double v) { setForgetting(forgetting + v); }

    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = clamp(confidence, 0, 100); }
    public void addConfidence(double v) { setConfidence(confidence + v); }

    public double getTrend() { return trend; }
    public void setTrend(double trend) { this.trend = clamp(trend, -50, 50); }
    public void addTrend(double v) { setTrend(trend + v); }

    public double getLastScore() { return lastScore; }
    public void setLastScore(double lastScore) { this.lastScore = lastScore; }

    public double getCurrentScore() { return currentScore; }
    public void setCurrentScore(double currentScore) { this.currentScore = clamp(currentScore, 0, 100); }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
