package deviation.model;

/**
 * 信息访问控制器（Information Access Controller）
 *
 * 职责：
 *   - 作为所有 Student 数据访问的唯一入口控制层
 *   - 控制信息可见性（谁能在什么时候看到什么信息）
 *   - 与 perception 层解耦：access = 权限，perception = 模糊化，UI = 渲染
 *   - 控制 NPC 是否参与排名排序
 *
 * 核心原则：
 *   - 权限决策与视图展示分离
 *   - Week1/Week2 全量锁定，只有玩家可见
 *   - 渐进式解锁（依赖 InformationUnlockEngine 的 phase 系统）
 *   - 未解锁 → 返回 baseline/locked 数据，不参与排名
 *
 * 禁止：
 *   - UI 直接访问 Student 的 phase/score 信息
 *   - ViewMode 参与权限控制（ViewMode 只控制 display style）
 *   - 任何绕过 access controller 的路径
 */
public final class InformationAccessController {

    /**
     * 检查 viewer 是否能在当前周查看 targetStudent 的信息
     *
     * 规则：
     *   - 玩家永远可以查看自己
     *   - NPC 需要 phase >= 1 才能被查看
     *   - Week1/Week2 所有 NPC 锁定（phase = 0）
     */
    public static boolean canView(Student viewer, Student targetStudent, int currentWeek) {
        if (targetStudent.isPlayer()) {
            return true;
        }
        return targetStudent.getInfoUnlockPhase() >= 1;
    }

    /**
     * 检查 student 是否能参与排名排序
     *
     * 规则：
     *   - 玩家永远参与排名
     *   - NPC 需要 phase >= 1 才能参与排名
     *   - 未解锁 NPC 不参与 midpoint 排序
     */
    public static boolean canParticipateRanking(Student student) {
        if (student.isPlayer()) {
            return true;
        }
        return student.getInfoUnlockPhase() >= 1;
    }

    /**
     * 获取锁定状态下的显示数据（名字永远显示，其他信息锁定为 ???）
     */
    public static LockedView getLockedView(Student targetStudent) {
        return new LockedView(targetStudent.getName());
    }

    /**
     * 检查是否应该显示 NPC 名字
     */
    public static boolean shouldRevealName(Student targetStudent) {
        if (targetStudent.isPlayer()) return true;
        return targetStudent.getInfoUnlockPhase() >= 1;
    }

    /**
     * 检查是否应该显示 NPC 人格类型
     */
    public static boolean shouldRevealPersonality(Student targetStudent) {
        if (targetStudent.isPlayer()) return true;
        return targetStudent.getInfoUnlockPhase() >= 2;
    }

    /**
     * 检查是否应该显示 NPC 竞争倾向
     */
    public static boolean shouldRevealCompetition(Student targetStudent) {
        if (targetStudent.isPlayer()) return true;
        return targetStudent.getInfoUnlockPhase() >= 3;
    }

    /**
     * 锁定状态下的视图对象（名字永远显示，其他信息锁定）
     */
    public static final class LockedView {
        private final String name;

        public LockedView(String name) {
            this.name = name;
        }

        public String getName() { return name; }
        public String getScore() { return "???"; }
        public String getRank() { return "???"; }
        public String getType() { return "???"; }
        public double getMidpoint() { return Double.MAX_VALUE; }
    }
}
