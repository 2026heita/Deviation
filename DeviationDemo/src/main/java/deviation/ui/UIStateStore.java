package deviation.ui;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import deviation.model.Student;

/**
 * UI 唯一状态源（Single Source of Truth）。
 * 
 * 所有 UI 状态写入必须通过此 store，
 * merge 策略：last-write-wins（最新写入覆盖旧值）。
 * Scheduler 只从此 store 拉取状态，不接收外部 data。
 * 
 * BOOTSTRAP 阶段：只存 state，不触发任何 flush/render
 * READY 阶段：写入 state，由 UIFacade 负责触发 scheduler
 */
public class UIStateStore {

    private static final UIStateStore INSTANCE = new UIStateStore();
    public static UIStateStore getInstance() { return INSTANCE; }

    /** 当前 UI 状态（最新一次写入的学生数据） */
    private volatile List<Student> currentState = null;

    /** 版本号：每次写入递增，用于追踪状态更新 */
    private final AtomicLong version = new AtomicLong(0);

    /**
     * 写入 UI 状态（供 UIFacade 调用）。
     * merge 策略：last-write-wins
     * 此方法只写状态，不触发任何调度。
     * 
     * @param source 写入来源标识
     * @param data   新的学生数据
     */
    public void updateState(String source, List<Student> data) {
        currentState = data;
        long v = version.incrementAndGet();
        System.out.println("[UI-STATE] update from " + source + " | version=" + v + " students=" + (data != null ? data.size() : 0));
    }

    /**
     * 拉取最新状态供 scheduler 渲染使用。
     * 
     * @return 最新的学生数据，可能为 null
     */
    public List<Student> pullLatest() {
        return currentState;
    }

    /** 获取当前版本号（用于调试） */
    public long getVersion() {
        return version.get();
    }
}
