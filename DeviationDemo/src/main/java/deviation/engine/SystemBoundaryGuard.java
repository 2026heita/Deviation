package deviation.engine;

import java.util.HashMap;
import java.util.Map;

public class SystemBoundaryGuard {

    // 系统常量定义
    public static final String SYSTEM_SHADOW = "shadow";
    public static final String SYSTEM_METHOD = "method";
    public static final String SYSTEM_OBSERVATION = "observation";
    public static final String SYSTEM_UI = "ui";
    public static final String SYSTEM_RULE = "rule";
    public static final String SYSTEM_STATE = "state";
    public static final String SYSTEM_PERSONALITY = "personality";

    // 允许的系统交互矩阵
    private static final Map<String, String[]> ALLOWED_TARGETS = new HashMap<>();
    static {
        // 阴影系只能影响自己和状态
        ALLOWED_TARGETS.put(SYSTEM_SHADOW, new String[]{SYSTEM_SHADOW, SYSTEM_STATE});
        
        // 方法系只能影响自己和状态
        ALLOWED_TARGETS.put(SYSTEM_METHOD, new String[]{SYSTEM_METHOD, SYSTEM_STATE});
        
        // 观察系只能影响自己和状态
        ALLOWED_TARGETS.put(SYSTEM_OBSERVATION, new String[]{SYSTEM_OBSERVATION, SYSTEM_STATE});
        
        // 规则系统可以影响状态和人格
        ALLOWED_TARGETS.put(SYSTEM_RULE, new String[]{SYSTEM_STATE, SYSTEM_PERSONALITY});
        
        // 状态演化引擎是唯一写入口
        ALLOWED_TARGETS.put(SYSTEM_STATE, new String[]{SYSTEM_STATE});
        
        // UI 只能读，不能写任何系统
        ALLOWED_TARGETS.put(SYSTEM_UI, new String[]{});
    }

    // 日志记录
    private static final Map<String, Integer> passCount = new HashMap<>();
    private static final Map<String, Integer> blockedCount = new HashMap<>();

    /**
     * 验证写入是否允许
     * @param sourceSystem 来源系统
     * @param targetSystem 目标系统
     * @return 是否允许写入
     */
    public static boolean validateWrite(String sourceSystem, String targetSystem) {
        // 检查是否有允许的目标
        String[] allowedTargets = ALLOWED_TARGETS.get(sourceSystem);
        
        if (allowedTargets == null) {
            logBlocked(sourceSystem, targetSystem, "Unknown source system");
            return false;
        }

        // 检查目标是否在允许列表中
        boolean allowed = false;
        for (String allowedTarget : allowedTargets) {
            if (allowedTarget.equals(targetSystem)) {
                allowed = true;
                break;
            }
        }

        if (allowed) {
            logPassed(sourceSystem, targetSystem);
        } else {
            logBlocked(sourceSystem, targetSystem, "Not in allowed targets");
        }

        return allowed;
    }

    /**
     * 记录通过的日志
     */
    private static void logPassed(String sourceSystem, String targetSystem) {
        String key = sourceSystem + " -> " + targetSystem;
        passCount.put(key, passCount.getOrDefault(key, 0) + 1);
        System.out.println("[BoundaryGuard] PASS: " + sourceSystem + " -> " + targetSystem);
    }

    /**
     * 记录被阻断的日志
     */
    private static void logBlocked(String sourceSystem, String targetSystem, String reason) {
        String key = sourceSystem + " -> " + targetSystem;
        blockedCount.put(key, blockedCount.getOrDefault(key, 0) + 1);
        System.out.println("[BoundaryGuard] BLOCKED: " + sourceSystem + " -> " + targetSystem + " (" + reason + ")");
    }

    /**
     * 获取统计信息
     */
    public static Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("passCount", new HashMap<>(passCount));
        stats.put("blockedCount", new HashMap<>(blockedCount));
        return stats;
    }

    /**
     * 重置统计信息
     */
    public static void resetStatistics() {
        passCount.clear();
        blockedCount.clear();
    }

    /**
     * 打印边界验证摘要
     */
    public static void printSummary() {
        System.out.println("\n========== System Boundary Guard Summary ==========");
        
        int totalPass = passCount.values().stream().mapToInt(Integer::intValue).sum();
        int totalBlocked = blockedCount.values().stream().mapToInt(Integer::intValue).sum();
        
        System.out.println("Total PASS: " + totalPass);
        System.out.println("Total BLOCKED: " + totalBlocked);
        
        if (!blockedCount.isEmpty()) {
            System.out.println("\nBlocked Operations:");
            for (Map.Entry<String, Integer> entry : blockedCount.entrySet()) {
                System.out.println("  - " + entry.getKey() + ": " + entry.getValue() + " times");
            }
        }
        
        System.out.println("====================================================\n");
    }
}
