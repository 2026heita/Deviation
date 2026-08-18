package deviation.gameplay.weekend;

import deviation.model.Subject;

/**
 * WeekendActionSelection：一次周末行动的 typed 表示，保留可选学科身份。
 *
 * 语义：
 *   type = 行动类型
 *   subject = 可选学科（仅部分行动携带，如 DEEP_STUDY 会带上"数学/英语"等）
 *
 * 目的：
 *   避免"数学强化/英语强化/物理强化"在解析后只退化成 DEEP_STUDY 而丢失学科身份。
 *   subject 为 null 表示非学科行动（补觉/社交等），不继承上一次的学科。
 */
public final class WeekendActionSelection {

    private final WeekendActionType type;
    private final Subject subject; // nullable

    public WeekendActionSelection(WeekendActionType type) {
        this(type, null);
    }

    public WeekendActionSelection(WeekendActionType type, Subject subject) {
        this.type = type;
        this.subject = subject;
    }

    public WeekendActionType getType() { return type; }

    /** 可选学科；非学科行动返回 null */
    public Subject getSubject() { return subject; }

    /** 是否携带学科身份 */
    public boolean hasSubject() {
        return subject != null;
    }

    @Override
    public String toString() {
        return "WeekendActionSelection(type=" + type
            + (subject != null ? ", subject=" + subject : "") + ")";
    }
}