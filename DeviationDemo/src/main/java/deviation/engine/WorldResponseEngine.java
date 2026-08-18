package deviation.engine;

import deviation.model.*;

public class WorldResponseEngine {
    
    /**
     * 更新世界响应（班级印象、教师关注、家庭压力）
     */
    public static void updateWorldResponse(Student player, int week) {
        updateWorldResponse(player, week, new java.util.Random());
    }

    /** 注入 Random 版（WORLD_RESPONSE 通道）。 */
    public static void updateWorldResponse(Student player, int week, java.util.Random random) {
        if (player == null) return;
        
        // 1. 更新班级印象
        updateClassroomReputation(player, random);
        
        // 2. 更新教师关注
        updateTeacherAttention(player);
        
        // 3. 更新家庭压力
        updateFamilyPressure(player);
    }
    
    /**
     * 更新班级印象值
     */
    private static void updateClassroomReputation(Student student, java.util.Random random) {
        Identity identity = student.getIdentity();
        double reputation = student.getClassroomReputation();
        
        // 根据人格调整班级印象
        if (identity == Identity.EXTREME_EXECUTOR) {
            // 极限执行者：容易被视为竞争者，压迫感强
            reputation -= 0.8;
            if (student.getFatigue() > 70) reputation -= 0.3;
        } else if (identity == Identity.STEADY_MANAGER) {
            // 稳态管理者：容易被视为可靠、稳定
            reputation += 0.6;
            if (student.getConfidence() > 60) reputation += 0.3;
        } else if (identity == Identity.RECOVERY_PLANNER) {
            // 恢复规划者：被认为状态管理强
            reputation += 0.4;
            if (student.getFatigue() < 40) reputation += 0.3;
        } else if (identity == Identity.INFO_HUNTER) {
            // 信息猎手：消息灵通，但可能被提防
            if (random.nextDouble() > 0.5) {
                reputation += 0.5;
            } else {
                reputation -= 0.3;
            }
        }
        
        // 排名影响班级印象
        if (student.getClassRank() <= 3) {
            reputation += 0.5;
        } else if (student.getClassRank() >= 8) {
            reputation -= 0.3;
        }
        
        student.setClassroomReputation(reputation);
    }
    
    /**
     * 更新教师关注度
     */
    private static void updateTeacherAttention(Student student) {
        Identity identity = student.getIdentity();
        double attention = student.getTeacherAttention();
        
        // 根据人格和成绩调整教师关注
        if (identity == Identity.EXTREME_EXECUTOR) {
            if (student.getTotalScore() > 80) {
                // 高压型且持续高分，老师重点培养
                attention += 1.0;
            }
            if (student.isIdentityCrisis()) {
                attention -= 0.5;
            }
        } else if (identity == Identity.STEADY_MANAGER) {
            // 稳态管理者：长期稳定，老师给予信任
            attention += 0.6;
            if (student.getTotalScore() > 70) {
                attention += 0.4;
            }
        } else if (identity == Identity.RECOVERY_PLANNER) {
            // 恢复规划者：状态管理良好
            attention += 0.3;
        } else if (identity == Identity.INFO_HUNTER) {
            attention += 0.4;
        }
        
        // 成绩波动影响
        double scoreChange = student.getTotalScore() - student.getLastTotalScore();
        if (Math.abs(scoreChange) > 15) {
            attention += 0.5;
        }
        
        student.setTeacherAttention(attention);
    }
    
    /**
     * 更新家庭压力
     */
    private static void updateFamilyPressure(Student student) {
        double pressure = student.getFamilyPressure();
        
        // 排名下滑增加家庭压力
        int rankChange = student.getLastSchoolRank() - student.getSchoolRank();
        if (rankChange < -10) {
            pressure += 1.5;
        } else if (rankChange < -5) {
            pressure += 0.8;
        } else if (rankChange > 5) {
            pressure -= 0.5;
        }
        
        // 人格危机增加家庭压力
        if (student.isIdentityCrisis()) {
            pressure += 1.0;
        }
        
        // 疲劳过高增加家庭担心
        if (student.getFatigue() > 75) {
            pressure += 0.5;
        }
        
        // 情绪过低增加家庭担心
        if (student.getEmotion() < 30) {
            pressure += 0.5;
        }
        
        student.setFamilyPressure(pressure);
    }
    
    /**
     * 获取班级态度描述
     */
    public static String getClassroomAttitudeText(Student student) {
        double reputation = student.getClassroomReputation();
        if (reputation > 60) return "同学很认可你";
        if (reputation > 30) return "同学对你印象不错";
        if (reputation > 0) return "同学对你一般";
        if (reputation > -30) return "有些同学提防你";
        return "被大多数同学排斥";
    }
    
    /**
     * 获取教师态度描述
     */
    public static String getTeacherAttitudeText(Student student) {
        double attention = student.getTeacherAttention();
        if (attention > 80) return "老师重点培养你";
        if (attention > 60) return "老师很关注你";
        if (attention > 40) return "老师正常关注";
        if (attention > 20) return "老师偶尔注意你";
        return "老师很少关注你";
    }
    
    /**
     * 获取家庭态度描述
     */
    public static String getFamilyAttitudeText(Student student) {
        double pressure = student.getFamilyPressure();
        if (pressure > 80) return "家庭压力巨大";
        if (pressure > 60) return "家庭压力较大";
        if (pressure > 40) return "家庭压力适中";
        if (pressure > 20) return "家庭支持为主";
        return "家庭全力支持";
    }
}
