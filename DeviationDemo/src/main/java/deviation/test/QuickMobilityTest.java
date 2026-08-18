package deviation.test;

import deviation.data.DemoDataFactory;
import deviation.engine.*;
import deviation.model.*;

import java.util.*;

public class QuickMobilityTest {
    public static void main(String[] args) {
        System.out.println("=== Quick Mobility Test ===");
        MobilityLayer.reset();

        GameState state = DemoDataFactory.createInitialGameState();

        // Run exam week 1
        List<Student> students = new ArrayList<>(state.getAllStudents());
        ExamEngine.processBatchExam(students, 1);

        // Check results
        System.out.println("\n--- Results ---");
        int moved = 0;
        for (Student s : students) {
            StudentTier eff = MobilityLayer.getEffectiveTier(s);
            StudentTier st = s.getTier();
            String flag = (eff != st) ? " ** MOVED **" : "";
            System.out.printf("  %-10s static=%s effective=%s%s\n",
                s.getName(), st.name(), eff.name(), flag);
            if (eff != st) moved++;
        }
        System.out.println("Total moved: " + moved);
    }
}
