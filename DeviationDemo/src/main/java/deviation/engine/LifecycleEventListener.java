package deviation.engine;

/**
 * 生命周期事件监听器
 * 
 * 职责：接收系统生命周期事件（非节点 Delta）。
 * Subscriber 可以同时实现 DeltaSubscriber 和 LifecycleEventListener，
 * 也可以只实现其中一个。
 */
public interface LifecycleEventListener {
    void onLifecycleEvent(LifecycleEvent event);
}
