package deviation.engine;

import java.util.*;

/**
 * FeatureRuntime Delta Subscriber
 * 消费 Pipeline 发出的 Delta，同步 FeatureRuntime 状态。
 */
public class FeatureRuntimeDeltaSubscriber implements NodeRuntimePipeline.DeltaSubscriber {

    private final FeatureRuntimeState featureRuntime;

    public FeatureRuntimeDeltaSubscriber(FeatureRuntimeState featureRuntime) {
        this.featureRuntime = featureRuntime;
    }

    @Override
    public void onDelta(NodeRuntimeDelta delta) {
        switch (delta.getType()) {
            case NODE_COMPLETED:
                @SuppressWarnings("unchecked")
                List<String> features = delta.getContext("features", List.class);
                if (features != null && !features.isEmpty()) {
                    featureRuntime.registerFeatures(features);
                }
                break;

            case FULL_REBUILD:
                featureRuntime.clearAll();
                break;

            default:
                break;
        }
    }
}
