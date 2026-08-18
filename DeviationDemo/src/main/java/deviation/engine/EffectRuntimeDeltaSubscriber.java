package deviation.engine;

import java.util.*;

/**
 * EffectRuntime Delta Subscriber
 * 消费 Pipeline 发出的 Delta，同步 EffectRuntime 状态。
 */
public class EffectRuntimeDeltaSubscriber implements NodeRuntimePipeline.DeltaSubscriber {

    private final ResearchEffectRuntime effectRuntime;

    public EffectRuntimeDeltaSubscriber(ResearchEffectRuntime effectRuntime) {
        this.effectRuntime = effectRuntime;
    }

    @Override
    public void onDelta(NodeRuntimeDelta delta) {
        switch (delta.getType()) {
            case NODE_COMPLETED:
                @SuppressWarnings("unchecked")
                List<Map.Entry<String, Double>> modifiers =
                        delta.getContext("modifiers", List.class);
                if (modifiers != null && !modifiers.isEmpty()) {
                    effectRuntime.activateNodeEffects(delta.getNodeId(), modifiers);
                }
                break;

            case FULL_REBUILD:
                effectRuntime.clearAll();
                break;

            default:
                break;
        }
    }
}
