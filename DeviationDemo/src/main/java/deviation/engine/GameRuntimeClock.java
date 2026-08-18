package deviation.engine;

/**
 * 游戏运行时时钟（Gameplay Schema v1.0 — Runtime Stabilization）
 *
 * 职责：
 * - 统一 deltaTime 计算
 * - 提供 pause/resume
 * - 提供 timeScale 控制
 * - 不直接依赖任何业务系统
 */
public class GameRuntimeClock {

    private boolean running;
    private boolean paused;
    private float timeScale;
    private long lastTickNanos;
    private long totalElapsedMs;

    public GameRuntimeClock() {
        this.running = false;
        this.paused = false;
        this.timeScale = 1.0f;
        this.lastTickNanos = 0;
        this.totalElapsedMs = 0;
    }

    /** 驱动时钟一帧，返回有效 deltaTime（毫秒）。如果暂停或未启动，返回 0。 */
    public long tick(long nowNanos) {
        if (!running || paused) {
            lastTickNanos = nowNanos;
            return 0;
        }
        if (lastTickNanos == 0) {
            lastTickNanos = nowNanos;
            return 0;
        }
        long deltaNs = nowNanos - lastTickNanos;
        lastTickNanos = nowNanos;
        long deltaMs = deltaNs / 1_000_000L;
        totalElapsedMs += (long) (deltaMs * timeScale);
        return (long) (deltaMs * timeScale);
    }

    /** 启动时钟 */
    public void start() {
        running = true;
        lastTickNanos = 0;
    }

    /** 暂停时钟 */
    public void pause() {
        paused = true;
    }

    /** 恢复时钟 */
    public void resume() {
        paused = false;
    }

    /** 停止时钟 */
    public void stop() {
        running = false;
        lastTickNanos = 0;
    }

    /** 设置时间缩放倍率 */
    public void setTimeScale(float scale) {
        this.timeScale = Math.max(0.0f, scale);
    }

    public float getTimeScale() { return timeScale; }
    public boolean isRunning() { return running; }
    public boolean isPaused() { return paused; }
    public long getTotalElapsedMs() { return totalElapsedMs; }
}
