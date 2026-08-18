package deviation.core;

import deviation.engine.GameEngine;
import deviation.model.Student;
import deviation.model.NpcProfile;

import java.util.List;
import java.util.ArrayList;

public class GameContext {

    private final GameEngine gameEngine;

    public GameContext(GameEngine gameEngine) {
        this.gameEngine = gameEngine;
    }

    public GameEngine getGameEngine() {
        return gameEngine;
    }

    public Student getPlayer() {
        return gameEngine.getGameState().getPlayer();
    }

    public List<Student> getNpcList() {
        List<Student> npcList = new ArrayList<>();
        for (Student s : gameEngine.getAllStudents()) {
            if (!s.isPlayer()) {
                npcList.add(s);
            }
        }
        return npcList;
    }

    public int getCurrentWeek() {
        return gameEngine.getGameState().getCurrentWeek();
    }

    public void addLog(String msg) {
        gameEngine.getGameState().addGameLog(msg);
    }
    
    public String snapshot() {
        return "[Snapshot] week=" + getCurrentWeek() 
            + ", npc=" + getNpcList().size() 
            + ", player=" + (getPlayer() != null ? getPlayer().getConfidence() : 0);
    }

    public deviation.engine.NodeRuntimePipeline getRuntimePipeline() {
        return gameEngine.getRuntimePipeline();
    }
}
