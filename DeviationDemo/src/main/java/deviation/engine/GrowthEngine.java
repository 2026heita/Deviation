package deviation.engine;

import deviation.config.AcademicProgressConfig;
import deviation.model.*;

public class GrowthEngine {

    public static double calculateEfficiency(Student student, double growthNodeModifier) {
        double base = 1.0;
        double fatigue = student.getFatigue();
        double emotion = student.getEmotion();
        double confidence = student.getConfidence();
        
        // 连续疲劳影响（sigmoid函数，无硬阈值）
        double fatiguePenalty = 1.0 / (1.0 + Math.exp(-(fatigue - 50.0) / 10.0));
        
        // 情绪影响（平滑曲线）
        double emotionBonus = (emotion - 50.0) / 100.0;
        
        // 自信影响（tanh平滑）
        double confidenceBonus = Math.tanh((confidence - 50.0) / 25.0) * 0.15;
        
        double lifeModeModifier = 0.0;
        if (student.getCurrentPlan() != null) {
            LifeMode lifeMode = student.getCurrentPlan().getLifeMode();
            lifeModeModifier = calculateStateDependentModifier(lifeMode, student);
        }

        // 战略层效率修正
        double strategyModifier = 0.0;
        if (student.getCurrentPlan() != null && student.getCurrentPlan().getStrategy() != null) {
            strategyModifier = student.getCurrentPlan().getStrategy().getEfficiencyModifier() - 1.0;
        }
        
        // 人格层效率修正
        double identityModifier = 0.0;
        if (student.getIdentity() != null && student.getIdentity() != Identity.NONE) {
            identityModifier = student.getIdentity().getEfficiencyBonus(
                student.getIdentityStrength(), 
                student.isIdentityCrisis()
            );
        }

        double efficiency = base - fatiguePenalty * 0.4 + emotionBonus + confidenceBonus + lifeModeModifier + growthNodeModifier + strategyModifier + identityModifier;

        return clamp(efficiency, 0.3, 1.4);
    }

    private static double calculateStateDependentModifier(LifeMode lifeMode, Student student) {
        double fatigue = student.getFatigue();
        double strategyInertia = student.getStrategyInertia();
        double sprintWeight = student.getSprintHistoryWeight();
        double stableWeight = student.getStableHistoryWeight();
        double mixedWeight = student.getMixedHistoryWeight();
        
        double modifier = 0.0;
        
        // 连续函数映射，无分区阈值
        switch (lifeMode) {
            case SPRINT:
                // 冲刺策略：低疲劳时优势（高斯衰减曲线）
                // sprintAdvantage = exp(-(fatigue - 25)^2 / 400)
                double sprintAdvantage = Math.exp(-Math.pow(fatigue - 25.0, 2.0) / 400.0) * 0.6;
                modifier = sprintAdvantage + sprintWeight * 0.15;
                break;

            case STABLE_ROUTINE:
                // 稳定策略：中等疲劳时优势（钟形曲线）
                // stableAdvantage = exp(-(fatigue - 55)^2 / 500)
                double stableAdvantage = Math.exp(-Math.pow(fatigue - 55.0, 2.0) / 500.0) * 0.5;
                modifier = stableAdvantage + stableWeight * 0.15;
                break;

            case LOW_POWER:
            case SOCIAL:
                // 混合策略：高疲劳时优势（反向高斯）
                double mixedAdvantage = Math.exp(-Math.pow(fatigue - 75.0, 2.0) / 350.0) * 0.55;
                modifier = mixedAdvantage + mixedWeight * 0.15;
                break;

            case OBSERVATION:
            default:
                return 0.0;
        }
        
        // 策略惯性平滑加成
        modifier += strategyInertia * 0.08;
        
        return modifier;
    }

    public static void applyWeeklyGrowth(Student student, double efficiency, double growthNodeModifier) {
        // 委托到新的 overload，传入空的 StudyAllocation
        applyWeeklyGrowth(student, efficiency, growthNodeModifier, StudyAllocation.empty());
    }

    public static void applyWeeklyGrowth(Student student, double efficiency, double growthNodeModifier, StudyAllocation allocation) {
        // null 安全检查
        if (allocation == null) {
            allocation = StudyAllocation.empty();
        }

        WeeklyPlan plan = student.getCurrentPlan();
        if (plan == null) return;

        Subject main = plan.getMainSubject();
        Subject keep = plan.getKeepSubject();
        Subject weak = plan.getWeakSubject();
        Strategy strategy = plan.getStrategy();

        // 战略层权重
        double mainWeight = strategy != null ? strategy.getMainWeight() : 0.4;
        double keepWeight = strategy != null ? strategy.getKeepWeight() : 0.4;
        double weakWeight = strategy != null ? strategy.getWeakWeight() : 0.2;

        double weekendBonus = (plan.getWeekendAction() != null) ? plan.getWeekendAction().getEfficiencyBonus() : 0.0;
        double actualEfficiency = efficiency + growthNodeModifier + weekendBonus;

        // 策略切换成本（平滑衰减）
        boolean isStrategySwitch = !plan.isSimilarTo(student.getLastWeekPlan());
        if (isStrategySwitch) {
            double switchCost = student.getStrategyInertia() * 0.12;
            actualEfficiency *= (1.0 - switchCost);
        }

        for (Subject s : Subject.values()) {
            SubjectState state = student.getSubjectState(s);

            // 计算该科目的自习分配加成
            double allocationFactor = 0.0;
            if (allocation.getEligibleBlocks() > 0) {
                double coverage = allocation.getCoverage();
                double subjectShare = allocation.getSubjectShare(s);
                allocationFactor = coverage * subjectShare * AcademicProgressConfig.STUDY_MAX_BONUS;
            }

            if (s == main) {
                double masteryGain = 4.0 * actualEfficiency * mainWeight * 2.0;
                double proficiencyGain = 5.0 * actualEfficiency * mainWeight * 2.0;
                
                masteryGain = applyStudyAllocationBonus(masteryGain, allocationFactor, 
                    AcademicProgressConfig.MASTERY_STUDY_WEIGHT, AcademicProgressConfig.MASTERY_MICRO_GAIN_SCALE);
                proficiencyGain = applyStudyAllocationBonus(proficiencyGain, allocationFactor, 
                    AcademicProgressConfig.PROFICIENCY_STUDY_WEIGHT, AcademicProgressConfig.PROFICIENCY_MICRO_GAIN_SCALE);
                
                state.addMastery(masteryGain);
                state.addProficiency(proficiencyGain);
                state.addForgetting(-4.0);
                state.addConfidence(2.0);
                state.addTrend(2.0);
            } else if (s == keep) {
                double masteryGain = 1.5 * actualEfficiency * keepWeight * 2.0;
                double proficiencyGain = 2.5 * actualEfficiency * keepWeight * 2.0;
                
                masteryGain = applyStudyAllocationBonus(masteryGain, allocationFactor, 
                    AcademicProgressConfig.MASTERY_STUDY_WEIGHT, AcademicProgressConfig.MASTERY_MICRO_GAIN_SCALE);
                proficiencyGain = applyStudyAllocationBonus(proficiencyGain, allocationFactor, 
                    AcademicProgressConfig.PROFICIENCY_STUDY_WEIGHT, AcademicProgressConfig.PROFICIENCY_MICRO_GAIN_SCALE);
                
                state.addMastery(masteryGain);
                state.addProficiency(proficiencyGain);
                state.addForgetting(-5.0);
                state.addConfidence(1.0);
                state.addTrend(0.5);
            } else if (s == weak) {
                double masteryGain = 3.0 * actualEfficiency * weakWeight * 2.0;
                double proficiencyGain = 2.0 * actualEfficiency * weakWeight * 2.0;
                
                masteryGain = applyStudyAllocationBonus(masteryGain, allocationFactor, 
                    AcademicProgressConfig.MASTERY_STUDY_WEIGHT, AcademicProgressConfig.MASTERY_MICRO_GAIN_SCALE);
                proficiencyGain = applyStudyAllocationBonus(proficiencyGain, allocationFactor, 
                    AcademicProgressConfig.PROFICIENCY_STUDY_WEIGHT, AcademicProgressConfig.PROFICIENCY_MICRO_GAIN_SCALE);
                
                state.addMastery(masteryGain);
                state.addProficiency(proficiencyGain);
                state.addForgetting(-3.0);
                state.addConfidence(0.5);
                state.addTrend(1.0);
            } else if (s.isCore()) {
                // 未被选中的核心科目：基础负增长
                double proficiencyGain = -0.8;
                
                // 自习分配可以提供有限的正向 microGain
                if (allocationFactor > 0) {
                    proficiencyGain += allocationFactor * AcademicProgressConfig.PROFICIENCY_STUDY_WEIGHT 
                        * AcademicProgressConfig.PROFICIENCY_MICRO_GAIN_SCALE;
                }
                
                state.addForgetting(2.0);
                state.addProficiency(proficiencyGain);
                state.addTrend(-0.5);
            } else {
                double masteryGain = 0.8 * actualEfficiency;
                double proficiencyGain = 0.6 * actualEfficiency;
                
                masteryGain = applyStudyAllocationBonus(masteryGain, allocationFactor, 
                    AcademicProgressConfig.MASTERY_STUDY_WEIGHT, AcademicProgressConfig.MASTERY_MICRO_GAIN_SCALE);
                proficiencyGain = applyStudyAllocationBonus(proficiencyGain, allocationFactor, 
                    AcademicProgressConfig.PROFICIENCY_STUDY_WEIGHT, AcademicProgressConfig.PROFICIENCY_MICRO_GAIN_SCALE);
                
                state.addMastery(masteryGain);
                state.addProficiency(proficiencyGain);
                state.addForgetting(0.5);
            }
        }

        // 更新历史策略记忆
        updateStrategyHistoryWeights(student, plan.getLifeMode());
        
        // 更新时间连续权重
        double currentStrategyValue = getStrategyValue(plan.getLifeMode());
        student.shiftRecentWeights(currentStrategyValue);

        // 计算状态变化（连续流模型）
        applyContinuousStateFlow(student, plan.getLifeMode());

        // 策略惯性更新
        if (plan.isSimilarTo(student.getLastWeekPlan())) {
            student.addStrategyInertia(0.08);
        } else {
            student.addStrategyInertia(-0.12);
        }

        // 长期轨迹变量更新
        double newFatigueMemory = student.getFatigueMemory() * 0.88 + student.getFatigue() * 0.12;
        student.setFatigueMemory(newFatigueMemory);

        double stabilityDelta = 1.0 - Math.abs(student.getFatigue() - student.getFatigueMemory()) / 100.0;
        double newStability = student.getStabilityMemory() * 0.85 + stabilityDelta * 0.15;
        student.setStabilityMemory(newStability);
    }
    
    private static double getStrategyValue(LifeMode mode) {
        switch (mode) {
            case SPRINT: return 1.0;
            case STABLE_ROUTINE: return 0.5;
            case LOW_POWER:
            case SOCIAL:
            case OBSERVATION:
            default: return 0.0;
        }
    }
    
    private static void applyContinuousStateFlow(Student student, LifeMode currentMode) {
        double fatigue = student.getFatigue();
        double emotion = student.getEmotion();
        double confidence = student.getConfidence();
        double fatigueMomentum = student.getFatigueMomentum();
        double emotionMomentum = student.getEmotionMomentum();
        double potentialEnergy = student.getPotentialEnergy();
        double fatigueMemory = student.getFatigueMemory();
        double sprintWeight = student.getSprintHistoryWeight();
        double stableWeight = student.getStableHistoryWeight();
        
        // 战略层影响
        Strategy strategy = Strategy.STABLE;
        if (student.getCurrentPlan() != null && student.getCurrentPlan().getStrategy() != null) {
            strategy = student.getCurrentPlan().getStrategy();
        }
        double fatigueModifier = strategy.getFatigueModifier(); // 1.0=normal, 1.2=more, 0.8=less
        double recoveryModifier = strategy.getRecoveryModifier();
        
        // 人格层影响
        double identityRecoveryModifier = 1.0;
        double identityEmotionStabilityModifier = 1.0;
        if (student.getIdentity() != null && student.getIdentity() != Identity.NONE) {
            identityRecoveryModifier += student.getIdentity().getFatigueRecoveryModifier(
                student.getIdentityStrength(), 
                student.isIdentityCrisis()
            );
            identityEmotionStabilityModifier += student.getIdentity().getEmotionStabilityModifier(
                student.getIdentityStrength(), 
                student.isIdentityCrisis()
            );
        }
        recoveryModifier *= identityRecoveryModifier;
        
        // 1. 计算状态势能场
        // 高疲劳 = 高势能（向恢复方向流动）
        double fatiguePotential = Math.pow(fatigue / 50.0 - 1.0, 2.0) * 10.0;
        // 情绪偏离中间 = 势能
        double emotionPotential = Math.pow(emotion / 50.0 - 1.0, 2.0) * 8.0;
        double totalPotential = fatiguePotential + emotionPotential;
        student.setPotentialEnergy(totalPotential);
        
        // 2. 计算策略力场扰动
        double strategyForceFatigue = 0.0;
        double strategyForceEmotion = 0.0;
        
        switch (currentMode) {
            case SPRINT:
                // 冲刺 → 推高疲劳增长速度
                strategyForceFatigue = 12.0 * fatigueModifier;
                strategyForceEmotion = -4.0;
                break;
            case STABLE_ROUTINE:
                // 稳定 → 提高恢复梯度
                strategyForceFatigue = -6.0 * recoveryModifier;
                strategyForceEmotion = 2.0;
                break;
            case LOW_POWER:
                // 低耗 → 快速恢复
                strategyForceFatigue = -15.0 * recoveryModifier;
                strategyForceEmotion = 6.0;
                break;
            case SOCIAL:
                // 社交 → 提升情绪
                strategyForceFatigue = -2.0 * recoveryModifier;
                strategyForceEmotion = 10.0;
                break;
            case OBSERVATION:
            default:
                break;
        }
        
        // 3. 状态耦合项（Cross-State Coupling）
        // fatigue ↑ → emotion ↓（非线性）
        double fatigueToEmotion = -Math.max(0, fatigue - 40.0) / 20.0;
        // emotion ↑ → confidence ↑（平滑）
        double emotionToConfidence = (emotion - 50.0) / 40.0;
        // confidence ↑ → fluctuation ↓
        double confidenceStabilization = confidence / 100.0;
        
        // 4. 计算自然衰减/恢复项（natural relaxation）
        double fatigueRelaxation = (30.0 - fatigue) * 0.08 * recoveryModifier;
        double emotionRelaxation = (55.0 - emotion) * 0.06;
        
        // 5. 时间连续权重影响
        double timeDecayedWeight = student.getTimeDecayedWeight();
        
        // 6. 更新状态惯性
        double newFatigueMomentum = fatigueMomentum * 0.75  // 惯性衰减
                                    + (strategyForceFatigue + fatigueRelaxation) * 0.25; // 新力
        double newEmotionMomentum = emotionMomentum * 0.75
                                    + (strategyForceEmotion + emotionRelaxation + fatigueToEmotion) * 0.25;
        
        // 7. 最终状态变化（连续流）
        // state(t+1) = state(t) + 惯性 + 策略力 + 恢复 + 耦合 + 历史策略影响
        double fatigueChange = newFatigueMomentum 
                                + stableWeight * 0.5  // 稳定策略加速恢复
                                - sprintWeight * 0.6; // 冲刺策略抑制恢复
                                
        double emotionChange = (newEmotionMomentum
                                + stableWeight * 0.4
                                - sprintWeight * 0.3) * identityEmotionStabilityModifier;
        
        double confidenceChange = emotionToConfidence * 0.5
                                    + confidenceStabilization * 0.3;
        
        // 应用变化（平滑）
        double newFatigue = clamp(fatigue + fatigueChange, 0.0, 100.0);
        double newEmotion = clamp(emotion + emotionChange, 0.0, 100.0);
        double newConfidence = clamp(confidence + confidenceChange, 0.0, 100.0);
        
        // 更新状态
        student.setFatigue(newFatigue);
        student.setEmotion(newEmotion);
        student.setConfidence(newConfidence);
        student.setFatigueMomentum(newFatigueMomentum);
        student.setEmotionMomentum(newEmotionMomentum);
    }

    private static void updateStrategyHistoryWeights(Student student, LifeMode currentMode) {
        double decay = 0.92; // 稍快一点的衰减，增加响应性
        student.setSprintHistoryWeight(student.getSprintHistoryWeight() * decay);
        student.setStableHistoryWeight(student.getStableHistoryWeight() * decay);
        student.setMixedHistoryWeight(student.getMixedHistoryWeight() * decay);
        
        if (currentMode == LifeMode.SPRINT) {
            student.addSprintHistoryWeight(0.18);
        } else if (currentMode == LifeMode.STABLE_ROUTINE) {
            student.addStableHistoryWeight(0.18);
        } else {
            student.addMixedHistoryWeight(0.18);
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
    
    /**
     * 应用自习分配加成
     * 
     * @param baseGain 基础成长值
     * @param allocationFactor 自习分配因子（coverage * subjectShare * STUDY_MAX_BONUS）
     * @param studyWeight 科目权重（MASTERY_STUDY_WEIGHT 或 PROFICIENCY_STUDY_WEIGHT）
     * @param microGainScale 微成长缩放因子（MASTERY_MICRO_GAIN_SCALE 或 PROFICIENCY_MICRO_GAIN_SCALE）
     * @return 应用加成后的成长值
     */
    private static double applyStudyAllocationBonus(
            double baseGain, 
            double allocationFactor, 
            double studyWeight, 
            double microGainScale) {
        
        if (baseGain > 0) {
            // 正增长：乘以 (1 + allocationFactor * studyWeight)
            return baseGain * (1 + allocationFactor * studyWeight);
        } else {
            // 负增长或零：加上有限的正向 microGain
            return baseGain + allocationFactor * studyWeight * microGainScale;
        }
    }
}
