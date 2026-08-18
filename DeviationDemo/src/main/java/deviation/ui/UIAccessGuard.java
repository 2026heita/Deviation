package deviation.ui;

import deviation.model.Student;

public final class UIAccessGuard {

    public static void assertNoRawAccess(Object obj) {
        if (obj instanceof Student) {
            Student s = (Student) obj;
            if (!s.isPlayer()) {
                throw new RuntimeException(
                    "❌ UI 禁止直接访问 NPC Student，必须通过 StudentPerceptionView + ViewMode"
                );
            }
        }
    }

    private UIAccessGuard() {}
}
