package deviation.engine;

/**
 * BonusRegistry Delta Subscriber
 * 消费 Pipeline 发出的 Delta，同步 BonusRegistry 状态。
 */
public class BonusRegistryDeltaSubscriber implements NodeRuntimePipeline.DeltaSubscriber {

    private final ObservationBonusRegistry bonusRegistry;

    public BonusRegistryDeltaSubscriber(ObservationBonusRegistry bonusRegistry) {
        this.bonusRegistry = bonusRegistry;
    }

    @Override
    public void onDelta(NodeRuntimeDelta delta) {
        switch (delta.getType()) {
            case NODE_UNLOCKED:
                bonusRegistry.unlockNode(delta.getNodeId());
                break;

            case NODE_COMPLETED:
                bonusRegistry.recalculateBonusesInternal();
                break;

            case NODE_ROLLBACK:
                bonusRegistry.recalculateBonusesInternal();
                break;

            case FULL_REBUILD:
                bonusRegistry.clearAll();
                break;

            default:
                break;
        }
    }
}
