package deviation.state;

import deviation.rule.RuleInfluence;

public class BaseState {

    private double confidence;  // 自信
    private double fatigue;     // 疲劳
    private double emotion;     // 情绪（-1 ~ 1）
    private double risk;        // 风险感知

    public BaseState() {
        this.confidence = 50.0;   // 初始信心
        this.fatigue = 0.0;       // 初始无疲劳
        this.emotion = 0.0;       // 情绪中立
        this.risk = 0.0;          // 风险感知中性
    }

    public void decay() {
        // 状态自然衰减（时间演化核心）
        this.fatigue += 0.05;          // 时间增加 → 疲劳上升
        this.confidence *= 0.995;      // 信心缓慢衰减
        this.emotion *= 0.98;          // 情绪趋于稳定
        this.risk *= 0.99;             // 风险感知缓慢衰减
        
        // 确保数值在合理范围内
        this.confidence = Math.max(0.0, Math.min(100.0, this.confidence));
        this.fatigue = Math.max(0.0, Math.min(10.0, this.fatigue));
        this.emotion = Math.max(-1.0, Math.min(1.0, this.emotion));
        this.risk = Math.max(-5.0, Math.min(5.0, this.risk));
    }

    public void applyInfluence(RuleInfluence influence) {
        this.confidence += influence.getConfidenceDelta();
        this.risk += influence.getRiskDelta();

        // 疲劳被行为影响
        if (influence.isBlockAction()) {
            this.fatigue += 0.2;
        }
        
        // 情绪受影响
        if (influence.getConfidenceDelta() > 0) {
            this.emotion += 0.05 * influence.getPriorityWeight();
        } else if (influence.getConfidenceDelta() < 0) {
            this.emotion -= 0.05 * influence.getPriorityWeight();
        }
        
        // 确保数值在合理范围内
        this.confidence = Math.max(0.0, Math.min(100.0, this.confidence));
        this.fatigue = Math.max(0.0, Math.min(10.0, this.fatigue));
        this.emotion = Math.max(-1.0, Math.min(1.0, this.emotion));
        this.risk = Math.max(-5.0, Math.min(5.0, this.risk));
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        this.confidence = Math.max(0.0, Math.min(100.0, confidence));
    }

    public double getFatigue() {
        return fatigue;
    }

    public void setFatigue(double fatigue) {
        this.fatigue = Math.max(0.0, Math.min(10.0, fatigue));
    }

    public double getEmotion() {
        return emotion;
    }

    public void setEmotion(double emotion) {
        this.emotion = Math.max(-1.0, Math.min(1.0, emotion));
    }

    public double getRisk() {
        return risk;
    }

    public void setRisk(double risk) {
        this.risk = Math.max(-5.0, Math.min(5.0, risk));
    }

    @Override
    public String toString() {
        return String.format("BaseState{conf=%.2f, fatigue=%.2f, emotion=%.2f, risk=%.2f}",
            confidence, fatigue, emotion, risk);
    }
}
