package deviation.engine;

import deviation.model.*;

import java.util.Random;

public class IdentityEngine {
    // 人格倾向阈值
    private static final double THRESHOLD = 0.6; // 60%
    private static final int DURATION_THRESHOLD = 10; // 10周
    
    // 人格生命周期参数
    private static final double INITIAL_STRENGTH_MIN = 30.0; // 新人格初始强度最小值
    private static final double INITIAL_STRENGTH_MAX = 40.0; // 新人格初始强度最大值
    private static final int CRISIS_TRIGGER_WEEKS = 5; // 危机触发周数
    private static final int TRANSITION_WEEKS = 8; // 人格转变过渡周数

    public static void updateIdentityWeights(Student student) {
        updateIdentityWeights(student, new Random());
    }

    // 更新人格权重和生命周期
    public static void updateIdentityWeights(Student student, Random random) {
        if (student == null) return;
        student.setNpcReactionLog(""); // 清空上周的NPC反应
        
        WeeklyPlan plan = student.getCurrentPlan();
        if (plan == null) return;

        Strategy currentStrategy = plan.getStrategy();
        WeekendAction weekendAction = plan.getWeekendAction();

        // 1. 更新各人格倾向
        updateAggressiveTendency(student, currentStrategy, weekendAction);
        updateStableTendency(student, currentStrategy, weekendAction);
        updateRecoveryTendency(student, currentStrategy, weekendAction);
        updateExplorationTendency(student, currentStrategy, weekendAction);

        // 2. 处理人格生命周期
        Identity currentIdentity = student.getIdentity();
        
        if (currentIdentity == Identity.NONE) {
            // 情况1：尚未有人格，检查是否激活
            checkAndActivateIdentity(student, random);
        } else {
            // 情况2：已有人格，进行人格演化
            evolveIdentity(student, currentStrategy, weekendAction, random);
        }
    }

    // 检查并激活新人格
    private static void checkAndActivateIdentity(Student student, Random random) {
        double aggressive = student.getAggressiveTendency();
        double stable = student.getStableTendency();
        double recovery = student.getRecoveryTendency();
        double exploration = student.getExplorationTendency();
        
        int consecutiveWeeks = student.getConsecutiveIdentityWeeks();
        
        // 检查哪个人格满足条件
        Identity dominantIdentity = null;
        if (aggressive > THRESHOLD) dominantIdentity = Identity.EXTREME_EXECUTOR;
        else if (stable > THRESHOLD) dominantIdentity = Identity.STEADY_MANAGER;
        else if (recovery > THRESHOLD) dominantIdentity = Identity.RECOVERY_PLANNER;
        else if (exploration > THRESHOLD) dominantIdentity = Identity.INFO_HUNTER;
        
        if (dominantIdentity != null) {
            consecutiveWeeks++;
            if (consecutiveWeeks >= DURATION_THRESHOLD) {
                // 激活人格！
                student.setIdentity(dominantIdentity);
                student.setConsecutiveIdentityWeeks(DURATION_THRESHOLD);
                // 初始人格强度 30~40
                double initialStrength = INITIAL_STRENGTH_MIN 
                    + (INITIAL_STRENGTH_MAX - INITIAL_STRENGTH_MIN) * random.nextDouble();
                student.setIdentityStrength(initialStrength);
            }
        } else {
            consecutiveWeeks = 0;
        }
        
        student.setConsecutiveIdentityWeeks(consecutiveWeeks);
    }

    // 人格演化逻辑
    private static void evolveIdentity(Student student, Strategy strategy, WeekendAction action, Random random) {
        Identity currentIdentity = student.getIdentity();
        
        // 1. 计算行为与当前人格的一致性
        boolean isConsistent = checkBehaviorConsistent(currentIdentity, strategy, action);
        
        // 2. 更新人格强度
        updateStrength(student, isConsistent, random);
        
        // 3. 检查是否触发人格危机
        checkAndUpdateCrisis(student);
        
        // 4. 检查是否可以人格重塑
        checkAndTryIdentityRemodel(student, strategy, action, random);
    }
    
    // 检查行为与当前人格是否一致
    private static boolean checkBehaviorConsistent(Identity identity, Strategy strategy, WeekendAction action) {
        boolean consistent = false;
        
        switch (identity) {
            case EXTREME_EXECUTOR:
                consistent = (strategy == Strategy.AGGRESSIVE) || 
                           (action == WeekendAction.DEEP_PRACTICE);
                break;
            case STEADY_MANAGER:
                consistent = (strategy == Strategy.STABLE) || 
                           (action == WeekendAction.ERROR_REVIEW);
                break;
            case RECOVERY_PLANNER:
                consistent = (strategy == Strategy.RECOVERY) || 
                           (action == WeekendAction.FULL_REST || action == WeekendAction.FREE_ENTERTAINMENT);
                break;
            case INFO_HUNTER:
                consistent = (strategy == Strategy.EXPLORATORY) || 
                           (action == WeekendAction.INFO_SEARCH || action == WeekendAction.OBSERVE_CLASSMATE);
                break;
            case NONE:
                consistent = false;
                break;
        }
        
        return consistent;
    }
    
    // 更新人格强度
    private static void updateStrength(Student student, boolean isConsistent, Random random) {
        double currentStrength = student.getIdentityStrength();
        
        if (student.isIdentityCrisis()) {
            // 危机期，强度变化更敏感
            if (isConsistent) {
                currentStrength += 1.0 + random.nextDouble() * 2.0; // +1~+3
            } else {
                currentStrength -= 3.0 + random.nextDouble() * 3.0; // -3~-6
            }
        } else {
            // 正常期
            if (isConsistent) {
                currentStrength += 2.0 + random.nextDouble() * 2.0; // +2~+4
            } else {
                currentStrength -= 3.0 + random.nextDouble() * 3.0; // -3~-6
            }
        }
        
        student.setIdentityStrength(currentStrength);
    }
    
    // 检查并更新人格危机
    private static void checkAndUpdateCrisis(Student student) {
        boolean hasCrisis = false;
        
        // 危机触发条件：
        // 1. 连续低分（情绪低）
        // 2. 连续高疲劳
        // 3. 自信下降
        // 4. 人格强度低
        int crisisSignals = 0;
        
        if (student.getEmotion() < 30) crisisSignals++;
        if (student.getFatigue() > 75) crisisSignals++;
        if (student.getConfidence() < 30) crisisSignals++;
        if (student.getIdentityStrength() < 25) crisisSignals++;
        
        if (crisisSignals >= 2) {
            student.addCrisisWeeks(1);
            if (student.getCrisisWeeks() >= CRISIS_TRIGGER_WEEKS) {
                student.setIdentityCrisis(true);
            }
        } else {
            if (student.getCrisisWeeks() > 0) {
                student.addCrisisWeeks(-1);
            }
            if (student.getCrisisWeeks() == 0 && student.isIdentityCrisis()) {
                student.setIdentityCrisis(false);
            }
        }
    }
    
    // 检查并尝试人格重塑
    private static void checkAndTryIdentityRemodel(Student student, Strategy strategy, WeekendAction action, Random random) {
        // 必须在危机状态且持续一定时间
        if (!student.isIdentityCrisis() || student.getCrisisWeeks() < CRISIS_TRIGGER_WEEKS + 3) {
            return;
        }
        
        // 检测是否有新的主导倾向超过阈值
        double aggressive = student.getAggressiveTendency();
        double stable = student.getStableTendency();
        double recovery = student.getRecoveryTendency();
        double exploration = student.getExplorationTendency();
        
        Identity currentIdentity = student.getIdentity();
        Identity newIdentity = null;
        
        if (aggressive > THRESHOLD && currentIdentity != Identity.EXTREME_EXECUTOR) {
            newIdentity = Identity.EXTREME_EXECUTOR;
        } else if (stable > THRESHOLD && currentIdentity != Identity.STEADY_MANAGER) {
            newIdentity = Identity.STEADY_MANAGER;
        } else if (recovery > THRESHOLD && currentIdentity != Identity.RECOVERY_PLANNER) {
            newIdentity = Identity.RECOVERY_PLANNER;
        } else if (exploration > THRESHOLD && currentIdentity != Identity.INFO_HUNTER) {
            newIdentity = Identity.INFO_HUNTER;
        }
        
        if (newIdentity != null) {
            student.addIdentityTransitionWeeks(1);
            
            if (student.getIdentityTransitionWeeks() >= TRANSITION_WEEKS) {
                // 人格重塑！
                student.setPreviousIdentity(currentIdentity);
                student.setIdentity(newIdentity);
                // 新人格重新开始，强度30~40
                double initialStrength = INITIAL_STRENGTH_MIN 
                    + (INITIAL_STRENGTH_MAX - INITIAL_STRENGTH_MIN) * random.nextDouble();
                student.setIdentityStrength(initialStrength);
                student.setIdentityCrisis(false);
                student.setCrisisWeeks(0);
                student.setIdentityTransitionWeeks(0);
            }
        } else {
            student.setIdentityTransitionWeeks(0);
        }
    }

    // 更新冲分倾向
    private static void updateAggressiveTendency(Student student, Strategy strategy, WeekendAction action) {
        double tendency = student.getAggressiveTendency();
        double delta = 0.0;

        if (strategy == Strategy.AGGRESSIVE) delta += 0.15;
        if (action == WeekendAction.DEEP_PRACTICE) delta += 0.08;
        if (student.getFatigue() > 70) delta += 0.05;
        
        tendency = tendency * 0.95 + delta;
        tendency = clamp(tendency, 0.0, 1.0);
        
        student.setAggressiveTendency(tendency);
    }

    // 更新稳定倾向
    private static void updateStableTendency(Student student, Strategy strategy, WeekendAction action) {
        double tendency = student.getStableTendency();
        double delta = 0.0;

        if (strategy == Strategy.STABLE) delta += 0.15;
        if (action == WeekendAction.ERROR_REVIEW) delta += 0.08;
        if (student.getFatigue() < 40) delta += 0.05;
        
        tendency = tendency * 0.95 + delta;
        tendency = clamp(tendency, 0.0, 1.0);
        
        student.setStableTendency(tendency);
    }

    // 更新恢复倾向
    private static void updateRecoveryTendency(Student student, Strategy strategy, WeekendAction action) {
        double tendency = student.getRecoveryTendency();
        double delta = 0.0;

        if (strategy == Strategy.RECOVERY) delta += 0.15;
        if (action == WeekendAction.FREE_ENTERTAINMENT || action == WeekendAction.FULL_REST) delta += 0.08;
        if (student.getFatigue() < 30) delta += 0.05;
        
        tendency = tendency * 0.95 + delta;
        tendency = clamp(tendency, 0.0, 1.0);
        
        student.setRecoveryTendency(tendency);
    }

    // 更新探索倾向
    private static void updateExplorationTendency(Student student, Strategy strategy, WeekendAction action) {
        double tendency = student.getExplorationTendency();
        double delta = 0.0;

        if (strategy == Strategy.EXPLORATORY) delta += 0.15;
        if (action == WeekendAction.INFO_SEARCH || action == WeekendAction.OBSERVE_CLASSMATE) delta += 0.08;
        
        tendency = tendency * 0.95 + delta;
        tendency = clamp(tendency, 0.0, 1.0);
        
        student.setExplorationTendency(tendency);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
