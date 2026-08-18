package deviation.model;

import deviation.core.GameContext;

public interface NodeAction {

    // 进入节点时触发（点击/打开）
    void onEnter(UnifiedNode node, GameContext context);

    // 节点进度完成时触发
    void onComplete(UnifiedNode node, GameContext context);

    // 节点解锁时触发
    void onUnlock(UnifiedNode node, GameContext context);
}
