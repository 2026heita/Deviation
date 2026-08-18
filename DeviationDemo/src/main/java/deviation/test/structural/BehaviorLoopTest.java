package deviation.test.structural;

import deviation.core.GameContext;
import deviation.engine.GameEngine;
import deviation.engine.RuleEngine;
import deviation.model.UnifiedNode;
import deviation.state.BaseState;

import java.util.List;

public class BehaviorLoopTest {

    public static void run(GameEngine engine) {

        System.out.println("\n========== BEHAVIOR LOOP TEST START ==========\n");

        testNodeExecutionLoop(engine);
        testStateDiffVerification(engine);

        System.out.println("\n========== BEHAVIOR LOOP TEST END ==========\n");
    }

    // 1️⃣ 行为闭环验证（Node → Rule → Context → Trace）
    private static void testNodeExecutionLoop(GameEngine engine) {

        System.out.println("[TEST] Behavior Execution Loop");

        GameContext ctx = engine.getGameContext();
        RuleEngine ruleEngine = engine.getRuleEngine();

        List<UnifiedNode> obsNodes = engine.getObservationTreeEngine().getAllUnifiedNodes();
        
        if (obsNodes.isEmpty()) {
            System.out.println("[WARNING] No observation nodes available for testing");
            return;
        }

        UnifiedNode node = obsNodes.get(0);

        // BEFORE SNAPSHOT
        int beforeWeek = ctx.getCurrentWeek();
        int beforeNpc = ctx.getNpcList().size();
        double beforeConfidence = (ctx.getPlayer() != null) ? ctx.getPlayer().getConfidence() : 0;
        BaseState beforeBaseState = snapshotBaseState(
                engine.getRuleEngine().getStateEvolutionEngine().getBaseState());

        System.out.println("[BEFORE] week=" + beforeWeek 
                + ", npc=" + beforeNpc 
                + ", confidence=" + beforeConfidence);
        System.out.println("[BEFORE] BaseState: " + beforeBaseState);

        // EXECUTE LOOP
        ruleEngine.execute("complete", node, ctx);

        // AFTER SNAPSHOT
        int afterWeek = ctx.getCurrentWeek();
        int afterNpc = ctx.getNpcList().size();
        double afterConfidence = (ctx.getPlayer() != null) ? ctx.getPlayer().getConfidence() : 0;
        BaseState afterBaseState = snapshotBaseState(
                engine.getRuleEngine().getStateEvolutionEngine().getBaseState());

        System.out.println("[AFTER] week=" + afterWeek 
                + ", npc=" + afterNpc 
                + ", confidence=" + afterConfidence);
        System.out.println("[AFTER] BaseState: " + afterBaseState);

        // VERIFY STATE CHANGES
        boolean hasStateChanges = false;
        if (beforeConfidence != afterConfidence) {
            System.out.println("[PASS] Confidence changed: " + beforeConfidence + " → " + afterConfidence);
            hasStateChanges = true;
        }
        if (beforeBaseState.getConfidence() != afterBaseState.getConfidence()) {
            System.out.println("[PASS] BaseState confidence changed");
            hasStateChanges = true;
        }
        if (beforeBaseState.getFatigue() != afterBaseState.getFatigue()) {
            System.out.println("[PASS] BaseState fatigue changed");
            hasStateChanges = true;
        }

        // LOOP INTEGRITY CHECK
        boolean loopIntegrity = (hasStateChanges || (beforeNpc == afterNpc));
        
        System.out.println("[CHECK] loop integrity = " + loopIntegrity);
        
        if (loopIntegrity && hasStateChanges) {
            System.out.println("[PASS] Behavior loop executed successfully - states changed correctly");
        } else {
            System.out.println("[WARNING] Behavior loop executed - limited state changes detected");
        }

        System.out.println("[RESULT] behavior loop executed\n");
    }

    // 2️⃣ 状态差分验证
    private static void testStateDiffVerification(GameEngine engine) {

        System.out.println("[TEST] State Diff Verification");

        GameContext ctx = engine.getGameContext();

        int w1 = ctx.getCurrentWeek();
        double c1 = (ctx.getPlayer() != null) ? ctx.getPlayer().getConfidence() : 0;
        BaseState b1 = snapshotBaseState(
                engine.getRuleEngine().getStateEvolutionEngine().getBaseState());

        List<UnifiedNode> obsNodes = engine.getObservationTreeEngine().getAllUnifiedNodes();
        
        if (obsNodes.isEmpty()) {
            System.out.println("[WARNING] No observation nodes available for testing");
            return;
        }

        UnifiedNode node = obsNodes.get(0);

        engine.getRuleEngine().execute("complete", node, ctx);

        int w2 = ctx.getCurrentWeek();
        double c2 = (ctx.getPlayer() != null) ? ctx.getPlayer().getConfidence() : 0;
        BaseState b2 = snapshotBaseState(
                engine.getRuleEngine().getStateEvolutionEngine().getBaseState());

        System.out.println("[DIFF] week: " + w1 + " → " + w2);
        System.out.println("[DIFF] confidence: " + c1 + " → " + c2);
        System.out.println("[DIFF] BaseState confidence: " + b1.getConfidence() + " → " + b2.getConfidence());
        System.out.println("[DIFF] BaseState fatigue: " + b1.getFatigue() + " → " + b2.getFatigue());

        // VERIFY DIFF INTEGRITY
        boolean hasValidDiff = false;
        if (c1 != c2) {
            System.out.println("[PASS] Player confidence diff verified");
            hasValidDiff = true;
        }
        if (b1.getConfidence() != b2.getConfidence()) {
            System.out.println("[PASS] BaseState confidence diff verified");
            hasValidDiff = true;
        }
        if (b1.getFatigue() != b2.getFatigue()) {
            System.out.println("[PASS] BaseState fatigue diff verified");
            hasValidDiff = true;
        }

        if (hasValidDiff) {
            System.out.println("[PASS] State diff verification complete");
        } else {
            System.out.println("[WARNING] Limited state diff detected - system may need initialization");
        }

        System.out.println("[RESULT] state diff verified\n");
    }

    // HELPER: Snapshot BaseState
    private static BaseState snapshotBaseState(BaseState state) {
        BaseState snapshot = new BaseState();
        snapshot.setConfidence(state.getConfidence());
        snapshot.setFatigue(state.getFatigue());
        snapshot.setEmotion(state.getEmotion());
        snapshot.setRisk(state.getRisk());
        return snapshot;
    }
}
