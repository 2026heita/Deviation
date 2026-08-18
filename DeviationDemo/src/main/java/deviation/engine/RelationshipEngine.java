
package deviation.engine;

import deviation.model.*;
import java.util.Random;

public class RelationshipEngine {
    private static final Random RANDOM = new Random();
    
    public static String getTeacherRelationshipText(Student player) {
        double rel = player.getRelationshipTeacher();
        if (rel > 60) return "老师欣赏";
        if (rel > 30) return "老师认可";
        if (rel > 0) return "师生融洽";
        if (rel > -30) return "略有摩擦";
        return "师生紧张";
    }
    
    public static String getRivalRelationshipText(Student player) {
        double rel = player.getRelationshipRival();
        if (rel > 60) return "对手尊敬";
        if (rel > 30) return "对手认可";
        if (rel > 0) return "竞争但友好";
        if (rel > -30) return "竞争激烈";
        return "视为敌人";
    }
    
    public static String getFamilyRelationshipText(Student player) {
        double rel = player.getRelationshipFamily();
        if (rel > 60) return "家庭和睦";
        if (rel > 30) return "家庭和谐";
        if (rel > 0) return "家庭尚可";
        if (rel > -30) return "家庭摩擦";
        return "家庭紧张";
    }

    public static void updateRelationships(GameState gameState, int week) {
        updateRelationships(gameState, week, new Random());
    }

    /** 注入 Random 版（RELATIONSHIP 通道）。 */
    public static void updateRelationships(GameState gameState, int week, Random random) {
        if (gameState == null) return;
        
        Student player = gameState.getPlayer();
        if (player == null || !player.isPlayer()) return;

        updateTeacherRelationship(player);
        updateRivalRelationship(player);
        updateFamilyRelationship(player);
        
        java.util.List allStudents = gameState.getAllStudents();
        for (Object obj : allStudents) {
            Student npc = (Student) obj;
            if (!npc.isPlayer()) {
                updateNpcRelationship(npc, player, week, random);
            }
        }
    }

    public static void updateRelationships(Student player, int week) {
        updateTeacherRelationship(player);
        updateRivalRelationship(player);
        updateFamilyRelationship(player);
    }

    public static boolean isFriendly(Student npc) {
        double rel = npc.getRelationshipWithPlayer();
        return rel > 50.0;
    }
    
    public static boolean isApproving(Student npc) {
        double rel = npc.getRelationshipWithPlayer();
        return rel > 20.0 && rel <= 50.0;
    }
    
    public static boolean isUnknown(Student npc) {
        double rel = npc.getRelationshipWithPlayer();
        return rel > -20.0 && rel <= 20.0;
    }
    
    public static boolean isWatching(Student npc) {
        double rel = npc.getRelationshipWithPlayer();
        return rel > -50.0 && rel <= -20.0;
    }
    
    public static boolean isCompetitive(Student npc) {
        double rel = npc.getRelationshipWithPlayer();
        return rel <= -50.0;
    }
    
    public static double getEventWeightModifier(Student npc) {
        double rel = npc.getRelationshipWithPlayer();
        if (rel > 50.0) return 1.8;
        if (rel > 20.0) return 1.3;
        if (rel > -20.0) return 1.0;
        if (rel > -50.0) return 0.7;
        return 0.4;
    }
    
    public static double getObservationErrorModifier(Student npc) {
        double rel = npc.getRelationshipWithPlayer();
        if (rel > 50.0) return 0.7;
        if (rel > 20.0) return 0.9;
        if (rel > -20.0) return 1.0;
        if (rel > -50.0) return 1.2;
        return 1.5;
    }
    
    private static void updateNpcRelationship(Student npc, Student player, int week, Random random) {
        BeliefEngine.BeliefState belief = npc.getBeliefState();
        if (belief == null) {
            return;
        }
        
        double currentRel = npc.getRelationshipWithPlayer();
        double change = 0.0;
        String logMessage = null;
        
        double oc = belief.overconfidenceBias;
        double vb = belief.volatilityBias;
        
        double scoreChange = player.getTotalScore() - player.getLastTotalScore();
        boolean playerImproved = scoreChange > 5.0;
        boolean playerDropped = scoreChange < -5.0;
        
        ExamType examType = deviation.data.WeekCalendar.getExamType(week);
        boolean isKeyNode = (examType == ExamType.MIDTERM || examType == ExamType.MONTHLY || player.isIdentityCrisis());
        
        if (oc > 20.0) {
            if (playerImproved) {
                if (isKeyNode) {
                    change = -10.0 - oc * 0.15;
                } else {
                    change = -5.0 - oc * 0.1;
                }
            } else if (playerDropped) {
                change = 5.0 + oc * 0.1;
            }
        }
        
        if (oc < -20.0) {
            if (playerImproved) {
                change = 5.0 - oc * 0.1;
            } else if (playerDropped) {
                if (isKeyNode) {
                    change = -5.0 + oc * 0.15;
                }
            }
        }
        
        if (vb > 30.0) {
            change += random.nextGaussian() * vb * 0.1;
        }
        
        if (change != 0.0) {
            double clampedChange = Math.max(-10.0, Math.min(10.0, change));
            double newRel = currentRel + clampedChange;
            npc.setRelationshipWithPlayer(newRel);
        }
    }
    
    private static void updateTeacherRelationship(Student player) {
        double current = player.getRelationshipTeacher();
        double change = 0.0;
        
        if (player.getTotalScore() > player.getLastTotalScore()) {
            change += 1.0;
        }
        
        player.setRelationshipTeacher(Math.max(-100.0, Math.min(100.0, current + change)));
    }
    
    private static void updateRivalRelationship(Student player) {
        double current = player.getRelationshipRival();
        double change = 0.0;
        
        if (player.getTotalScore() > player.getLastTotalScore()) {
            change -= 0.5;
        }
        
        player.setRelationshipRival(Math.max(-100.0, Math.min(100.0, current + change)));
    }
    
    private static void updateFamilyRelationship(Student player) {
        double current = player.getRelationshipFamily();
        double change = 0.0;
        
        if (player.getTotalScore() > player.getLastTotalScore()) {
            change += 0.5;
        }
        
        player.setRelationshipFamily(Math.max(-100.0, Math.min(100.0, current + change)));
    }
}

