package deviation.personality;

public class SystemPersonality {

    // 行为倾向参数（核心人格向量）
    private double stabilityBias;     // 稳定倾向
    private double riskAversion;      // 风险厌恶
    private double rewardSensitivity; // 奖励敏感
    private double emotionalVolatility; // 情绪波动性

    // 人格标签（用于 UI / 调试）
    private String personalityTag;

    public SystemPersonality() {
        // 默认人格设置
        this.stabilityBias = 0.0;
        this.riskAversion = 0.0;
        this.rewardSensitivity = 1.0;
        this.emotionalVolatility = 0.1;
        this.personalityTag = "default";
    }

    public void applyInfluence(double confidenceDelta, double riskDelta) {
        // 人格对系统行为的长期修正
        this.stabilityBias += confidenceDelta * 0.01;
        this.riskAversion += riskDelta * 0.01;
        
        // 确保参数在合理范围内
        this.stabilityBias = Math.max(-0.5, Math.min(0.5, this.stabilityBias));
        this.riskAversion = Math.max(-0.5, Math.min(0.5, this.riskAversion));
    }

    public double getStabilityBias() {
        return stabilityBias;
    }

    public void setStabilityBias(double stabilityBias) {
        this.stabilityBias = stabilityBias;
    }

    public double getRiskAversion() {
        return riskAversion;
    }

    public void setRiskAversion(double riskAversion) {
        this.riskAversion = riskAversion;
    }

    public double getRewardSensitivity() {
        return rewardSensitivity;
    }

    public void setRewardSensitivity(double rewardSensitivity) {
        this.rewardSensitivity = rewardSensitivity;
    }

    public double getEmotionalVolatility() {
        return emotionalVolatility;
    }

    public void setEmotionalVolatility(double emotionalVolatility) {
        this.emotionalVolatility = emotionalVolatility;
    }

    public String getPersonalityTag() {
        return personalityTag;
    }

    public void setPersonalityTag(String personalityTag) {
        this.personalityTag = personalityTag;
    }
}
