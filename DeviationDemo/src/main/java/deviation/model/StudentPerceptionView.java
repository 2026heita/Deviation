package deviation.model;

public final class StudentPerceptionView {
    private final String studentId;
    private final String name;
    private final int displayRank;
    private final String rankDisplayStr;
    private final String displayScoreStr;
    private final String rankChangeStr;
    private final String typeStr;
    private final double midpoint;
    private final int phase;
    private final boolean isPlayer;
    private final boolean isUnlocked;

    /**
     * 构造函数：必须先通过 InformationAccessController 检查权限
     *
     * 参数说明：
     *   - viewer：查看者（通常是 player）
     *   - student：被查看的学生
     *   - currentWeek：当前周
     *   - rank：排名（可选，未解锁时为 0）
     *   - mode：视图模式
     */
    public StudentPerceptionView(Student viewer, Student student, int currentWeek, int rank, ViewMode mode) {
        this.studentId = student.getName();
        this.isPlayer = student.isPlayer();
        this.isUnlocked = InformationAccessController.canView(viewer, student, currentWeek);
        this.phase = isPlayer ? 99 : student.getInfoUnlockPhase();

        // EXAM mode: always show real scores, bypass access check
        if (mode == ViewMode.EXAM) {
            this.name = student.getName();
            double realScore = student.getTotalScore();
            this.midpoint = realScore;
            this.displayScoreStr = String.format("%.0f", realScore);
            this.displayRank = rank;
            this.rankDisplayStr = deviation.ui.ScoreFormatter.formatRank(rank);
            int rankChange = student.getLastClassRank() - student.getClassRank();
            this.rankChangeStr = deviation.ui.ScoreFormatter.formatRankChange(rankChange);
            if (isPlayer) {
                this.typeStr = "玩家";
            } else if (student.getNpcProfile() != null) {
                this.typeStr = getCompetitionType(student);
            } else {
                this.typeStr = "未知";
            }
            return;
        }

        if (!this.isUnlocked) {
            InformationAccessController.LockedView locked = InformationAccessController.getLockedView(student);
            System.out.println("[SPV-Locked] name=" + student.getName() + " lockedName=" + locked.getName()
                + " score=" + locked.getScore() + " phase=" + student.getInfoUnlockPhase()
                + " identityHash=" + System.identityHashCode(student));
            this.name = locked.getName();
            this.midpoint = locked.getMidpoint();
            this.displayScoreStr = locked.getScore();
            this.displayRank = 0;
            this.rankDisplayStr = locked.getRank();
            this.rankChangeStr = "？？";
            this.typeStr = locked.getType();
            return;
        }

        // 已解锁：正常进入 PerceptionLayer
        this.name = student.getName();

        double realScore = student.getTotalScore();
        PerceptionLayer.PerceptionResult result = PerceptionLayer.calculate(student);
        this.midpoint = result.getMidpoint();

        System.out.println("[SPV-Unlocked] name=" + student.getName() + " isPlayer=" + this.isPlayer
            + " identityHash=" + System.identityHashCode(student)
            + " phase=" + this.phase
            + " realScore=" + realScore
            + " perceptionMin=" + result.getMin()
            + " perceptionMax=" + result.getMax()
            + " midpoint=" + this.midpoint);

        switch (mode) {
            case EXAM:
            case REVEAL:
                this.displayScoreStr = String.format("%.0f", realScore);
                break;
            case NORMAL:
            default:
                if (result.getMin() == result.getMax()) {
                    this.displayScoreStr = String.format("%.0f", this.midpoint);
                } else {
                    this.displayScoreStr = String.format("[%.0f~%.0f]", result.getMin(), result.getMax());
                }
                break;
        }

        this.displayRank = rank;
        this.rankDisplayStr = deviation.ui.ScoreFormatter.formatRank(rank);
        int rankChange = student.getLastClassRank() - student.getClassRank();
        this.rankChangeStr = deviation.ui.ScoreFormatter.formatRankChange(rankChange);

        if (isPlayer) {
            this.typeStr = "玩家";
        } else if (phase == 1) {
            this.typeStr = getNpcName(student);
        } else if (phase == 2) {
            this.typeStr = getPersonalityType(student);
        } else {
            this.typeStr = getCompetitionType(student);
        }
    }

    /**
     * 兼容构造函数（用于不需要 viewer 上下文的情况，如排名表）
     */
    public StudentPerceptionView(Student student, int rank, ViewMode mode) {
        this(student, student, 1, rank, mode);
    }

    /**
     * 玩家状态栏构造函数（viewer == target == player）
     */
    public StudentPerceptionView(Student viewer, int currentWeek, int rank, ViewMode mode) {
        this(viewer, viewer, currentWeek, rank, mode);
    }

    private static String formatRankChange(int change) {
        if (change > 0) return "↑" + change;
        if (change < 0) return "↓" + Math.abs(change);
        return "—";
    }

    private static String getNpcName(Student s) {
        return s.getName();
    }

    private static String getPersonalityType(Student s) {
        if (s.getNpcProfile() != null) {
            return s.getNpcProfile().getName();
        }
        return s.getName();
    }

    private static String getCompetitionType(Student s) {
        if (s.getType() != null) {
            return s.getType().getDisplayName();
        }
        if (s.getNpcProfile() != null) {
            return s.getNpcProfile().getName();
        }
        return s.getName();
    }

    public String getStudentId() { return studentId; }
    public String getName() { return name; }
    public int getDisplayRank() { return displayRank; }
    public String getRankDisplayStr() { return rankDisplayStr; }
    public String getDisplayScoreStr() { return displayScoreStr; }
    public String getRankChangeStr() { return rankChangeStr; }
    public String getTypeStr() { return typeStr; }
    public double getMidpoint() { return midpoint; }
    public int getPhase() { return phase; }
    public boolean isPlayer() { return isPlayer; }
    public boolean isUnlocked() { return isUnlocked; }
}
