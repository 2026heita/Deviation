package deviation.engine;

import deviation.ui.UIEventDispatcher;
import deviation.ui.UIEventRegistry;
import deviation.ui.state.UIStateStore;

/**
 * Pipeline Bootstrap（唯一初始化入口）
 * 
 * 职责：将分散的初始化逻辑收敛为单一确定性入口，消除多入口 bootstrap 风险。
 * 
 * 初始化顺序（严格）：
 * 1. ObservationTreeEngine.registerDefinitions()     — 节点定义（纯数据）
 * 2. Pipeline.registerRuntimeState()                 — RuntimeState（唯一状态源）
 * 3. Pipeline.registerDefaultSubscribers()           — Delta Subscriber（副作用层）
 * 4. ResearchManager.setRuntimePipeline()            — 调度层接入
 * 5. UI 初始化                                        — 表现层
 * 
 * 约束：
 * - GameEngine 是唯一调用方
 * - ObservationTreeEngine 不再参与执行链
 * - Pipeline 是唯一 RuntimeState 写入入口
 */
public final class PipelineBootstrap {

    private PipelineBootstrap() {}

    /**
     * 统一初始化入口。
     * 调用后：Pipeline runtimeState / Subscribers / ResearchManager / UI 全部就绪。
     */
    public static void init(
            GameEngine engine,
            NodeRuntimePipeline pipeline,
            ObservationBonusRegistry bonusRegistry
    ) {
        // 1. 节点定义注册（纯数据层，不持有 pipeline 引用）
        engine.getObservationTreeEngine().registerDefinitions(engine.getResearchManager());

        // 2. RuntimeState 注册（唯一状态源，必须在任何 Research 判断前完成）
        engine.getObservationTreeEngine().registerRuntimeStates(pipeline);

        // 3. Delta Subscriber 注册（副作用层，顺序固定）
        pipeline.registerDeltaSubscriber(
                new FeatureRuntimeDeltaSubscriber(engine.getResearchManager().getFeatureRuntime()));
        pipeline.registerDeltaSubscriber(
                new EffectRuntimeDeltaSubscriber(engine.getResearchManager().getEffectRuntime()));
        pipeline.registerDeltaSubscriber(
                new BonusRegistryDeltaSubscriber(bonusRegistry));

        // 4. ResearchManager 接入 Pipeline（调度层 → 唯一写入口）
        engine.getResearchManager().setRuntimePipeline(pipeline);

        // 5. UI 初始化（表现层）
        initUI(engine);

        System.out.println("[PipelineBootstrap] init complete — pipeline is the single mutation authority");
    }

    /** UI 初始化（从 GameEngine 抽离） */
    private static void initUI(GameEngine engine) {
        UIStateStore stateStore = new UIStateStore();
        UIEventDispatcher dispatcher = new UIEventDispatcher();
        UIEventRegistry registry = new UIEventRegistry(dispatcher, stateStore);
        registry.init();
        engine.getRuleEngine().setUIEventDispatcher(dispatcher);

        if (engine.getPlayer() != null) {
            stateStore.setState("confidence", engine.getPlayer().getConfidence());
        }

        System.out.println("[PipelineBootstrap] UI initialized");
    }
}
