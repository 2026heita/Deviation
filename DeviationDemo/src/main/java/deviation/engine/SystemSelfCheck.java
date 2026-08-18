package deviation.engine;

import deviation.model.GameState;
import deviation.model.Student;
import java.util.List;

/**
 * 统一启动自检系统
 * 在游戏启动时执行一次，检查所有核心系统的完整性
 */
public class SystemSelfCheck {

    private final GameState gameState;
    private final MethodTreeEngine methodTreeEngine;
    private final ObservationTreeEngine observationTreeEngine;

    public SystemSelfCheck(GameState gameState, MethodTreeEngine methodTreeEngine, ObservationTreeEngine observationTreeEngine) {
        this.gameState = gameState;
        this.methodTreeEngine = methodTreeEngine;
        this.observationTreeEngine = observationTreeEngine;
    }

    /**
     * 执行完整的系统自检
     */
    public void runSelfCheck() {
        System.out.println("========================================");
        System.out.println("   系统自检 (System Self-Check)");
        System.out.println("========================================");

        // 1. NPC系统检查
        checkNpcSystem();

        // 2. 观察树检查
        checkObservationTree();

        // 3. 方法树检查
        checkMethodTree();

        // 4. 事件系统检查
        checkEventSystem();

        // 5. 关系系统检查
        checkRelationshipSystem();

        // 6. 周循环系统检查
        checkWeekSystem();

        // 7. 注入状态检查
        checkInjectionState();

        System.out.println("========================================");
        System.out.println("   自检完成");
        System.out.println("========================================\n");
    }

    /**
     * 1. NPC系统检查
     */
    private void checkNpcSystem() {
        int npcCount = 0;
        if (gameState != null && gameState.getAllStudents() != null) {
            List<Student> allStudents = gameState.getAllStudents();
            for (Student student : allStudents) {
                if (!student.isPlayer()) {
                    npcCount++;
                }
            }
        }
        System.out.println("[SelfCheck] NPC数量 = " + npcCount);
    }

    /**
     * 2. 观察树检查
     */
    private void checkObservationTree() {
        int nodeCount = 0;
        if (observationTreeEngine != null && observationTreeEngine.getAllNodes() != null) {
            nodeCount = observationTreeEngine.getAllNodes().size();
        }
        System.out.println("[SelfCheck] ObservationTree节点数 = " + nodeCount);
    }

    /**
     * 3. 方法树检查
     */
    private void checkMethodTree() {
        int nodeCount = 0;
        if (methodTreeEngine != null && methodTreeEngine.getAllNodes() != null) {
            nodeCount = methodTreeEngine.getAllNodes().size();
        }
        System.out.println("[SelfCheck] MethodTree节点数 = " + nodeCount);
    }

    /**
     * 4. 事件系统检查
     */
    private void checkEventSystem() {
        int eventCount = 0;
        if (EventPool.getAllEvents() != null) {
            eventCount = EventPool.getAllEvents().size();
        }
        System.out.println("[SelfCheck] EventPool数量 = " + eventCount);
    }

    /**
     * 5. 关系系统检查
     */
    private void checkRelationshipSystem() {
        String status = "OK";
        // 简单检查关系引擎是否可用
        try {
            // 尝试调用关系引擎的静态方法，确认没有抛出异常
            Class.forName("deviation.engine.RelationshipEngine");
        } catch (Exception e) {
            status = "NULL";
        }
        System.out.println("[SelfCheck] RelationshipEngine状态 = " + status);
    }

    /**
     * 6. 周循环系统检查
     */
    private void checkWeekSystem() {
        int currentWeek = 1;
        if (gameState != null) {
            currentWeek = gameState.getCurrentWeek();
        }
        System.out.println("[SelfCheck] 当前周数 = " + currentWeek + " / 20");
    }

    /**
     * 7. 注入状态检查
     */
    private void checkInjectionState() {
        String obsStatus = (observationTreeEngine != null) ? "OK" : "WARN";
        String methodStatus = (methodTreeEngine != null) ? "OK" : "WARN";
        // EventEngine通常由GameController管理，这里简化为检查EventPool
        String eventStatus = (EventPool.getAllEvents() != null && !EventPool.getAllEvents().isEmpty()) ? "OK" : "WARN";

        System.out.println("[SelfCheck] ObservationTreeEngine != null → " + obsStatus);
        System.out.println("[SelfCheck] MethodTreeEngine != null → " + methodStatus);
        System.out.println("[SelfCheck] EventEngine (EventPool) != null → " + eventStatus);
    }
}
