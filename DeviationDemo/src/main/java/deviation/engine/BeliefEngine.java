
package deviation.engine;

import deviation.model.Student;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class BeliefEngine {
    
    private final Random random;
    
    public static class BeliefState {
        public double estimatedMean;
        public double estimatedVariance;
        public int observationCount;
        public double beliefConfidence;
        
        public double overconfidenceBias;
        public double underreactionBias;
        public double volatilityBias;
        public double inertiaStrength;
        
        public String biasDescription;
        
        public BeliefState(double initMean, double initVariance) {
            this(initMean, initVariance, new Random());
        }

        /** 注入 Random 版（由 BeliefEngine 传导 BELIEF 通道）。 */
        public BeliefState(double initMean, double initVariance, Random rng) {
            this.estimatedMean = initMean;
            this.estimatedVariance = initVariance;
            this.observationCount = 0;
            this.beliefConfidence = 0.2;

            this.overconfidenceBias = -20 + rng.nextDouble() * 40;
            this.underreactionBias = 0.3 + rng.nextDouble() * 0.4;
            this.volatilityBias = 0.5 + rng.nextDouble() * 1.0;
            this.inertiaStrength = 0.1 + rng.nextDouble() * 0.3;
            this.biasDescription = "";
        }
    }
    
    public static enum ObservationType {
        STRONG(0.8),
        MEDIUM(0.4),
        WEAK(0.1);
        
        public final double weight;
        ObservationType(double w) { this.weight = w; }
    }
    
    private Map beliefStates;
    
    public BeliefEngine() {
        this(new Random());
    }

    /** 注入 Random 版（BELIEF 通道）。 */
    public BeliefEngine(Random random) {
        this.beliefStates = new HashMap();
        this.random = random != null ? random : new Random();
    }
    
    public void initializeAllStudents(List allStudents) {
        for (Object obj : allStudents) {
            Student student = (Student) obj;
            BeliefState belief;
            if (student.isPlayer()) {
                belief = new BeliefState(500, 80, random);
                belief.overconfidenceBias = 0;
                belief.underreactionBias = 0.5;
                belief.volatilityBias = 1.0;
                belief.inertiaStrength = 0.2;
            } else {
                belief = new BeliefState(480, 120, random);
                applyBiasFromProfile(belief, student.getNpcProfile());
            }
            student.setBeliefState(belief);
            beliefStates.put(student, belief);
        }
    }

    private void applyBiasFromProfile(BeliefState belief, Object profile) {
        if (profile == null) return;
        String profileName = profile.toString();
        
        if (profileName.contains("EXTREME_PERFORMER")) {
            belief.overconfidenceBias = 30;
            belief.underreactionBias = 0.2;
            belief.volatilityBias = 0.4;
            belief.inertiaStrength = 0.3;
            belief.biasDescription = "最近似乎一直把你视作主要竞争者";
        } else if (profileName.contains("STEADY_MANAGER")) {
            belief.overconfidenceBias = -25;
            belief.underreactionBias = 0.7;
            belief.volatilityBias = 0.2;
            belief.inertiaStrength = 0.6;
            belief.biasDescription = "对你的判断似乎总是偏保守";
        } else if (profileName.contains("INFO_HUNTER")) {
            belief.overconfidenceBias = 5;
            belief.underreactionBias = 0.2;
            belief.volatilityBias = 2.0;
            belief.inertiaStrength = 0.1;
            belief.biasDescription = "最近对你的评价变化很大";
        } else if (profileName.contains("STABLE_TOP")) {
            belief.overconfidenceBias = 10;
            belief.underreactionBias = 0.3;
            belief.volatilityBias = 0.5;
            belief.inertiaStrength = 0.4;
            belief.biasDescription = "";
        } else if (profileName.contains("MATH_MONSTER")) {
            belief.overconfidenceBias = 15;
            belief.underreactionBias = 0.4;
            belief.volatilityBias = 0.6;
            belief.inertiaStrength = 0.35;
            belief.biasDescription = "";
        } else {
            belief.overconfidenceBias = 0;
            belief.underreactionBias = 0.4;
            belief.volatilityBias = 1.0;
            belief.inertiaStrength = 0.3;
            belief.biasDescription = "";
        }
    }
    
    public void updateBelief(BeliefState belief, double trueValue, ObservationType obsType) {
        updateBelief(belief, null, trueValue, obsType);
    }
    
    public void updateBelief(BeliefState belief, Student sourceNpc, double trueValue, ObservationType obsType) {
        double weight = obsType.weight;
        double oldMean = belief.estimatedMean;
        double oldVariance = belief.estimatedVariance;
        
        // Apply relationship error modifier if we have a source NPC
        double errorModifier = 1.0;
        if (sourceNpc != null) {
            errorModifier = RelationshipEngine.getObservationErrorModifier(sourceNpc);
        }
        
        double rawUpdate = (1 - weight) * oldMean + weight * trueValue;
        double rawVariance = Math.max(15, oldVariance * (1 - weight * 0.3));
        
        double sourceBias = 0;
        double varianceBiasFactor = 1.0;
        
        if (obsType == ObservationType.STRONG) {
            sourceBias = 5;
            varianceBiasFactor = 0.8 * errorModifier;
        } else if (obsType == ObservationType.MEDIUM) {
            sourceBias = (random.nextBoolean() ? 1 : -1) * 15 * errorModifier;
            varianceBiasFactor = 1.3 * belief.volatilityBias * errorModifier;
        } else {
            sourceBias = -3 * errorModifier;
            varianceBiasFactor = 0.95 * errorModifier;
        }
        
        double alpha = 1.0 - belief.underreactionBias;
        double biasCorrectedMean = oldMean + alpha * (rawUpdate - oldMean) + belief.overconfidenceBias * 0.1 + sourceBias * 0.1;
        double biasCorrectedVariance = rawVariance * varianceBiasFactor;
        
        double gamma = belief.inertiaStrength;
        double finalMean = oldMean + (1 - gamma) * (biasCorrectedMean - oldMean);
        double finalVariance = oldVariance + (1 - gamma) * (biasCorrectedVariance - oldVariance);
        
        double confidenceChange = weight * 0.08 * (1 - belief.beliefConfidence);
        double newConfidence = Math.max(0.1, Math.min(0.95, belief.beliefConfidence + confidenceChange));
        
        belief.estimatedMean = finalMean;
        belief.estimatedVariance = Math.max(15, Math.min(150, finalVariance));
        belief.observationCount++;
        belief.beliefConfidence = newConfidence;
    }
    
    public void updateStudentBelief(Student student, ObservationType obsType) {
        BeliefState belief = student.getBeliefState();
        if (belief != null) {
            updateBelief(belief, student.getTotalScore(), obsType);
        }
    }
    
    public void updatePlayerBelief(Student player, ObservationType obsType) {
        updateStudentBelief(player, obsType);
    }
    
    public String getStudentScoreDisplay(Student student) {
        BeliefState belief = student.getBeliefState();
        if (belief == null) {
            return "[unknown]";
        }
        double low = Math.max(0, belief.estimatedMean - belief.estimatedVariance);
        double high = Math.min(600, belief.estimatedMean + belief.estimatedVariance);
        return String.format("[%.0f~%.0f]", low, high);
    }
    
    public String getPlayerScoreDisplay() {
        return getStudentScoreDisplay(null);
    }
    
    public double getStudentConfidence(Student student) {
        BeliefState belief = student.getBeliefState();
        if (belief == null) {
            return 0.2;
        }
        return belief.beliefConfidence;
    }
    
    public double getPlayerConfidence() {
        return getStudentConfidence(null);
    }
    
    public String getStudentUncertaintyLevel(Student student) {
        return "high";
    }
    
    public String getUncertaintyLevel() {
        return "high";
    }
    
    public BeliefState getBeliefState(Student student) {
        return student.getBeliefState();
    }
    
    public String getBiasAnalysis(Student student) {
        return "";
    }
    
    public String getBiasDescription(Student student) {
        BeliefState bs = student.getBeliefState();
        if (bs == null) return "";
        return bs.biasDescription;
    }
}
