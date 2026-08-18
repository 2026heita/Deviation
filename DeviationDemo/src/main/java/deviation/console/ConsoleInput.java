package deviation.console;

import deviation.model.*;
import deviation.engine.GrowthTreeEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class ConsoleInput {

    private Scanner scanner;
    private int currentWeek;

    public ConsoleInput() {
        this.scanner = new Scanner(System.in);
        this.currentWeek = 1;
    }

    public void setCurrentWeek(int week) {
        this.currentWeek = week;
    }

    public WeeklyPlan getPlayerInput(GrowthTreeEngine growthTree) {
        WeeklyPlan plan = new WeeklyPlan();

        System.out.println("\n=== 第" + currentWeek + "周策略选择 ===");
        System.out.println("请按提示输入数字选择:");

        plan.setMainSubject(selectMainSubject());
        plan.setKeepSubject(selectKeepSubject(plan.getMainSubject()));
        plan.setWeakSubject(selectWeakSubject(plan.getMainSubject(), plan.getKeepSubject()));
        plan.setLifeMode(selectLifeMode());
        plan.setWeekendAction(selectWeekendAction());
        plan.setGrowthNodeId(selectGrowthNode(growthTree));

        return plan;
    }

    private List<Subject> getCoreSubjects() {
        List<Subject> core = new ArrayList<>();
        for (Subject s : Subject.values()) {
            if (s.isCore()) core.add(s);
        }
        return core;
    }

    private Subject selectMainSubject() {
        System.out.println("\n[主攻科] 选择 (深度科):");
        List<Subject> core = getCoreSubjects();
        for (int i = 0; i < core.size(); i++) {
            Subject s = core.get(i);
            System.out.println(String.format("  %d. %s", i + 1, s.getName()));
        }
        int idx = getChoiceIndex(core.size()) - 1;
        return core.get(idx);
    }

    private Subject selectKeepSubject(Subject main) {
        System.out.println("\n[保底科] 选择 (深度科):");
        List<Subject> core = getCoreSubjects();
        List<Subject> options = new ArrayList<>();
        for (int i = 0; i < core.size(); i++) {
            Subject s = core.get(i);
            if (s != main) {
                System.out.println(String.format("  %d. %s", options.size() + 1, s.getName()));
                options.add(s);
            }
        }
        int idx = getChoiceIndex(options.size()) - 1;
        Subject chosen = options.get(idx);
        return chosen != null ? chosen : Subject.CHINESE;
    }

    private Subject selectWeakSubject(Subject main, Subject keep) {
        System.out.println("\n[补弱科] 选择:");
        System.out.println("  0. 不专门补弱");
        Subject[] all = Subject.values();
        List<Subject> options = new ArrayList<>();
        for (int i = 0; i < all.length; i++) {
            Subject s = all[i];
            if (s != main && s != keep) {
                System.out.println(String.format("  %d. %s", options.size() + 1, s.getName()));
                options.add(s);
            }
        }
        int choice = getChoiceIndexWithZero(options.size());
        if (choice == 0) return Subject.CHINESE;
        Subject chosen = options.get(choice - 1);
        return chosen != null ? chosen : Subject.CHINESE;
    }

    private LifeMode selectLifeMode() {
        System.out.println("\n[生活模式] 选择:");
        LifeMode[] modes = LifeMode.values();
        for (int i = 0; i < modes.length; i++) {
            System.out.println(String.format("  %d. %s", i + 1, modes[i].getName()));
        }
        int idx = getChoiceIndex(modes.length) - 1;
        return modes[idx];
    }

    private WeekendAction selectWeekendAction() {
        System.out.println("\n[周末行动] 选择:");
        WeekendAction[] actions = WeekendAction.values();
        for (int i = 0; i < actions.length; i++) {
            System.out.println(String.format("  %d. %s", i + 1, actions[i].getName()));
        }
        int idx = getChoiceIndex(actions.length) - 1;
        return actions[idx];
    }

    private String selectGrowthNode(GrowthTreeEngine growthTree) {
        System.out.println("\n[成长树节点] 选择:");
        Map<String, GrowthNode> allNodes = growthTree.getAllNodes();
        String[] nodeIds = allNodes.keySet().toArray(new String[0]);
        for (int i = 0; i < nodeIds.length; i++) {
            String id = nodeIds[i];
            GrowthNode node = allNodes.get(id);
            System.out.println(String.format("  %d. %s - %s [%d/%d] %s",
                    i + 1, id, node.getName(),
                    node.getProgressWeeks(), node.getRequiredWeeks(),
                    node.isCompleted() ? "(已完成)" : ""));
        }
        int choice = getChoiceIndex(nodeIds.length);
        return nodeIds[choice - 1];
    }

    private int getChoiceIndex(int max) {
        while (true) {
            try {
                String input = scanner.nextLine().trim();
                if (input.isEmpty()) {
                    System.out.print("请输入数字: ");
                    continue;
                }
                int choice = Integer.parseInt(input);
                if (choice >= 1 && choice <= max) {
                    return choice;
                }
                System.out.print("无效选择，请重新输入: ");
            } catch (NumberFormatException e) {
                System.out.print("无效输入，请输入数字: ");
            }
        }
    }

    private int getChoiceIndexWithZero(int max) {
        while (true) {
            try {
                String input = scanner.nextLine().trim();
                if (input.isEmpty()) {
                    System.out.print("请输入数字: ");
                    continue;
                }
                int choice = Integer.parseInt(input);
                if (choice == 0 || (choice >= 1 && choice <= max)) {
                    return choice;
                }
                System.out.print("无效选择，请重新输入: ");
            } catch (NumberFormatException e) {
                System.out.print("无效输入，请输入数字: ");
            }
        }
    }

    public void close() {
        scanner.close();
    }
}
