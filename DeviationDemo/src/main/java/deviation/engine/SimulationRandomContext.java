package deviation.engine;

import java.util.EnumMap;
import java.util.Random;

/**
 * 一局游戏唯一的随机上下文：从 rootSeed 确定性派生多个独立随机通道。
 * 通道隔离：某通道多消耗随机数不会影响其它通道序列。
 */
public final class SimulationRandomContext {
    private final long rootSeed;
    private final EnumMap<RandomChannel, Random> channels;

    public SimulationRandomContext(long rootSeed) {
        this.rootSeed = rootSeed;
        this.channels = new EnumMap<>(RandomChannel.class);
        for (RandomChannel c : RandomChannel.values()) {
            channels.put(c, new Random(mix64(rootSeed ^ salt(c))));
        }
    }

    public long getRootSeed() { return rootSeed; }

    public Random get(RandomChannel channel) {
        Random r = channels.get(channel);
        return r != null ? r : new Random(rootSeed);
    }

    /** 固定通道盐：不得依赖运行顺序 / 时钟 / 对象地址。 */
    private static long salt(RandomChannel c) {
        switch (c) {
            case INITIALIZATION: return 0x9E3779B97F4A7C15L;
            case EXAM:           return 0xBF58476D1CE4E5B9L;
            case PERTURBATION:   return 0x94D049BB133111EBL;
            case EVENT:          return 0x243F6A88885A308DL;
            case MOBILITY:       return 0x13198A2E03707344L;
            case DISTRIBUTION:   return 0xA4093822299F31D0L;
            case NPC_REACTION:    return 0x082EFA98EC4E6C89L;
            case NPC_ACADEMIC:    return 0x516332795AD2D4D0L;
            case IDENTITY:        return 0x8CB2BA36780620A9L;
            case RELATIONSHIP:    return 0x0564C4BFC82114F8L;
            case WORLD_RESPONSE:  return 0xB1BEA795A4A2A4B1L;
            case TIMETABLE:       return 0x2B2B2B2B2B2B2B2BL;
            case WEEKEND:         return 0x1234567890ABCDEFL;
            case BELIEF:          return 0xA5A5A5A5A5A5A5A5L;
            default:              return 0xDEADBEEFCAFEBABEL;
        }
    }

    /** SplitMix64 finalizer：稳定确定性 mix。 */
    private static long mix64(long x) {
        x += 0x9E3779B97F4A7C15L;
        x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L;
        x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL;
        return x ^ (x >>> 31);
    }
}
