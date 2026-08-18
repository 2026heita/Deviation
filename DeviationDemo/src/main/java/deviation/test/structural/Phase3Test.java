package deviation.test.structural;

import deviation.engine.CognitiveFocusManager;
import deviation.engine.GameEngine;
import deviation.model.UnifiedNode;
import deviation.ui.InteractionRouter;

import java.util.List;

public class Phase3Test {

    public static void main(String[] args) {
        GameEngine engine = new GameEngine();
        run(engine);
    }

    public static void run(GameEngine engine) {

        System.out.println("\n========== PHASE 3 TEST START ==========\n");

        testInteractionRouter(engine);
        testCognitiveFocus();

        System.out.println("\n========== PHASE 3 TEST END ==========\n");
    }

    private static void testInteractionRouter(GameEngine engine) {

        System.out.println("[TEST] Interaction Router");

        InteractionRouter router = InteractionRouter.getInstance();
        router.setGameEngine(engine);
        
        // 注册所有观察树节点到 Router
        List<UnifiedNode> obsNodes = engine.getObservationTreeEngine().getAllUnifiedNodes();
        for (UnifiedNode node : obsNodes) {
            router.registerNode(node);
        }
        System.out.println("[TEST] Registered " + obsNodes.size() + " nodes to router");

        // 测试左键点击
        System.out.println("\n[TEST] Testing left click on OBS_RAINY_BLANK...");
        router.onLeftClick("OBS_RAINY_BLANK");

        // 测试右键点击
        System.out.println("\n[TEST] Testing right click on OBS_CROWD_GAP_LIGHT...");
        router.onRightClick("OBS_CROWD_GAP_LIGHT");

        System.out.println("\n[RESULT] Interaction router test done\n");
    }

    private static void testCognitiveFocus() {

        System.out.println("[TEST] Cognitive Focus Manager");

        CognitiveFocusManager.setFocus("OBS_RAINY_BLANK");
        String focus = CognitiveFocusManager.getCurrentFocus();
        System.out.println("[Focus] current focus = " + focus);

        CognitiveFocusManager.setFocus("OBS_EYE_CONTACT");
        System.out.println("[Focus] focus changed = " + CognitiveFocusManager.getCurrentFocus());

        System.out.println("[RESULT] Cognitive focus test done\n");
    }
}
