package deviation.test.structural;

import deviation.core.GameContext;
import deviation.engine.GameEngine;
import deviation.engine.SystemBoundaryGuard;
import deviation.model.UnifiedNode;
import deviation.state.BaseState;

public class CrossSystemContainmentTest {

    public static void main(String[] args) {
        GameEngine engine = new GameEngine();
        run(engine);
    }

    public static void run(GameEngine engine) {
        System.out.println("\n========== CROSS-SYSTEM CONTAINMENT TEST START ==========\n");
        
        SystemBoundaryGuard.resetStatistics();
        
        boolean testAPass = testShadowToMethodContainment(engine);
        boolean testBPass = testMethodToStateContainment(engine);
        boolean testCPass = testUIToStateContainment();
        
        SystemBoundaryGuard.printSummary();
        
        System.out.println("\n========== CROSS-SYSTEM CONTAINMENT TEST END ==========");
        System.out.println("\nTest Results:");
        System.out.println("  TEST A (shadow -> method): " + (testAPass ? "✅ PASS (BLOCKED as expected)" : "❌ FAIL"));
        System.out.println("  TEST B (method -> state): " + (testBPass ? "✅ PASS (ALLOWED as expected)" : "❌ FAIL"));
        System.out.println("  TEST C (UI -> BaseState): " + (testCPass ? "✅ PASS (BLOCKED as expected)" : "❌ FAIL"));
    }

    /**
     * TEST A: shadow -> method 应当被 BLOCKED
     */
    private static boolean testShadowToMethodContainment(GameEngine engine) {
        System.out.println("\n--- TEST A: shadow -> method containment ---");
        
        // 测试 1: shadow 系统尝试写 method 系统
        System.out.println("[TEST] Testing shadow -> method write attempt...");
        boolean blocked1 = SystemBoundaryGuard.validateWrite(
            SystemBoundaryGuard.SYSTEM_SHADOW, 
            SystemBoundaryGuard.SYSTEM_METHOD
        );
        
        // 测试 2: shadow 系统尝试写 state 系统（应该允许）
        System.out.println("[TEST] Testing shadow -> state write attempt...");
        boolean allowed = SystemBoundaryGuard.validateWrite(
            SystemBoundaryGuard.SYSTEM_SHADOW, 
            SystemBoundaryGuard.SYSTEM_STATE
        );
        
        // 验证结果：shadow->method 被 BLOCKED，shadow->state 被 PASS
        System.out.println("[TEST] shadow -> method blocked: " + !blocked1);
        System.out.println("[TEST] shadow -> state allowed: " + allowed);
        
        // 只要 shadow->method 被正确 BLOCKED，就算通过
        return !blocked1 && allowed;
    }

    /**
     * TEST B: method -> state 应当被允许
     */
    private static boolean testMethodToStateContainment(GameEngine engine) {
        System.out.println("\n--- TEST B: method -> state containment ---");
        
        // 测试：method 系统写 state 系统（应该允许）
        System.out.println("[TEST] Testing method -> state write attempt...");
        boolean allowed = SystemBoundaryGuard.validateWrite(
            SystemBoundaryGuard.SYSTEM_METHOD, 
            SystemBoundaryGuard.SYSTEM_STATE
        );
        
        System.out.println("[TEST] method -> state allowed: " + allowed);
        
        return allowed;
    }

    /**
     * TEST C: UI -> BaseState 应当被 BLOCKED
     */
    private static boolean testUIToStateContainment() {
        System.out.println("\n--- TEST C: UI -> BaseState containment ---");
        
        // 测试 1: UI 系统尝试写任何系统（都应该被 BLOCKED）
        System.out.println("[TEST] Testing UI -> state write attempt...");
        boolean blocked1 = SystemBoundaryGuard.validateWrite(
            SystemBoundaryGuard.SYSTEM_UI, 
            SystemBoundaryGuard.SYSTEM_STATE
        );
        
        System.out.println("[TEST] Testing UI -> personality write attempt...");
        boolean blocked2 = SystemBoundaryGuard.validateWrite(
            SystemBoundaryGuard.SYSTEM_UI, 
            SystemBoundaryGuard.SYSTEM_PERSONALITY
        );
        
        System.out.println("[TEST] UI -> state blocked: " + !blocked1);
        System.out.println("[TEST] UI -> personality blocked: " + !blocked2);
        
        // UI 尝试写任何系统都应该被 BLOCKED
        return !blocked1 && !blocked2;
    }

    /**
     * 补充测试：验证观察系到状态的写入（应该允许）
     */
    public static boolean testObservationToState() {
        System.out.println("\n--- Supplementary Test: observation -> state ---");
        boolean allowed = SystemBoundaryGuard.validateWrite(
            SystemBoundaryGuard.SYSTEM_OBSERVATION, 
            SystemBoundaryGuard.SYSTEM_STATE
        );
        System.out.println("[TEST] observation -> state allowed: " + allowed);
        return allowed;
    }
}
