package deviation.engine;

import deviation.model.Student;
import java.util.Random;

public class PerturbationEngine {



    public static class WeeklyPerturbationResult {
        public double efficiencyMultiplier = 1.0;
        public boolean hasRareEvent = false;
        public String rareEventDescription = "";
    }

    /**
     * 执行周级扰动层（独立步骤，必须在流程中显式调用）
     *
     * 执行顺序：必须在基础成长之前执行，以便 efficiencyMultiplier 进入本周学习效率链
     */
    public static WeeklyPerturbationResult applyWeeklyPerturbations(Student student) {
        return applyWeeklyPerturbations(student, new Random());
    }

    /**
     * 执行周级扰动层（注入 Random，供确定性测试 / 未来 seeded replay 复用）。
     *
     * 注意：一次调用同时完成三件事，结果一次性返回，不得重复调用：
     *   1. 计算 efficiencyMultiplier（返回）
     *   2. 施加状态扰动（fatigue/emotion，仅执行一次）
     *   3. 低概率稀有事件（5%）
     */
    public static WeeklyPerturbationResult applyWeeklyPerturbations(Student student, Random random) {
        WeeklyPerturbationResult result = new WeeklyPerturbationResult();
        
        // 1. 学习效率扰动（轻量）- 先计算
        result.efficiencyMultiplier = 0.85 + random.nextDouble() * 0.30; // 0.85~1.15
        
        // 2. 状态扰动（极轻量）
        applyStatePerturbations(student, random);
        
        // 3. 低概率事件扰动（5%概率）
        if (random.nextDouble() < 0.05) {
            applyRareEvent(student, result, random);
        }
        
        return result;
    }

    /**
     * 极轻量状态微扰
     * fatigue: -3~+3
     * emotion: -5~+5
     * 不允许出现大幅跳变
     */
    private static void applyStatePerturbations(Student student, Random random) {
        double fatiguePerturb = (random.nextDouble() * 6.0) - 3.0; // -3.0~+3.0
        double emotionPerturb = (random.nextDouble() * 10.0) - 5.0; // -5.0~+5.0
        
        // 安全：不允许单次超过±2的剧烈变化
        if (Math.abs(fatiguePerturb) > 2.0) {
            fatiguePerturb = (fatiguePerturb > 0) ? 2.0 : -2.0;
        }
        
        // 应用微扰并clamp
        double newFatigue = Math.max(0.0, Math.min(100.0, student.getFatigue() + fatiguePerturb));
        double newEmotion = Math.max(0.0, Math.min(100.0, student.getEmotion() + emotionPerturb));
        
        student.setFatigue(newFatigue);
        student.setEmotion(newEmotion);
        
        // 记录日志（现象描述，不暴露数值）
        if (Math.abs(fatiguePerturb) + Math.abs(emotionPerturb) > 3) {
            if (random.nextBoolean()) {
                student.addLog("本周学习节奏出现波动");
            } else {
                student.addLog("学习效率略有不稳定");
            }
        }
    }

    /**
     * 低概率稀有事件（5%概率）
     * 效率±10%，状态变化，现象层日志
     */
    private static void applyRareEvent(Student student, WeeklyPerturbationResult result, Random random) {
        int eventType = random.nextInt(4);
        result.hasRareEvent = true;
        
        switch (eventType) {
            case 0: // 状态低谷周
                result.efficiencyMultiplier *= 0.90; // 效率-10%
                student.addFatigue(5);
                student.addEmotion(-8);
                result.rareEventDescription = "外部因素影响学习状态";
                break;
                
            case 1: // 高效周
                result.efficiencyMultiplier *= 1.10; // 效率+10%
                student.addEmotion(10);
                student.setFatigue(Math.max(0, student.getFatigue() - 5));
                result.rareEventDescription = "本周学习状态异常出色";
                break;
                
            case 2: // 心态波动
                int emotionShift = random.nextBoolean() ? 10 : -10;
                student.addEmotion(emotionShift);
                if (emotionShift > 0) {
                    result.rareEventDescription = "学习心态出现积极变化";
                } else {
                    result.rareEventDescription = "学习心态出现短暂波动";
                }
                break;
                
            case 3: // 临时加试氛围
                result.efficiencyMultiplier *= 0.95; // 轻微影响
                student.addEmotion(-5);
                student.addFatigue(3);
                result.rareEventDescription = "考试表现受到环境影响";
                break;
        }
        
        // 记录稀有事件日志
        if (!result.rareEventDescription.isEmpty()) {
            student.addLog(result.rareEventDescription);
        }
    }
}
