
package deviation.engine;

import deviation.model.Event;
import deviation.model.Event.EventType;
import deviation.model.Event.Category;
import deviation.model.Event.EventOption;
import deviation.model.Identity;
import deviation.model.Student;
import deviation.model.Subject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class EventPool {

    private static final Random random = new Random();
    private static final List<Event> allEvents = new ArrayList<>();

    static {
        initializeFormalEvents();
    }

    private static void initializeFormalEvents() {
        addInterpersonalEvents();
        addStudyEvents();
        addEnvironmentalEvents();
    }

    private static void addInterpersonalEvents() {
        Event deskmateHelp = new Event(
                "deskmate_help",
                "同桌的帮助",
                "你的同桌看你最近有些疲惫，主动分享了一些笔记",
                EventType.NORMAL,
                Category.INTERPERSONAL
        );
        deskmateHelp.addOption(new EventOption("感谢并收下").emotion(4).confidence(3));
        deskmateHelp.addOption(new EventOption("礼貌拒绝").emotion(-2).selfConsistency(5));
        allEvents.add(deskmateHelp);

        Event groupDiscussion = new Event(
                "group_discussion",
                "小组讨论",
                "老师组织了小组讨论，大家正在积极发言",
                EventType.NORMAL,
                Category.INTERPERSONAL
        );
        groupDiscussion.addOption(new EventOption("积极参与").fatigue(2).confidence(5));
        groupDiscussion.addOption(new EventOption("静静倾听").fatigue(-3).selfConsistency(3));
        allEvents.add(groupDiscussion);

        // 添加更多人际事件
        Event teacherQuestion = new Event(
                "teacher_question",
                "老师提问",
                "数学老师突然点你起来回答问题，你还没完全准备好",
                EventType.NORMAL,
                Category.TEACHER_RELATION
        );
        teacherQuestion.addOption(new EventOption("坦诚说不会").confidence(-3).selfConsistency(5));
        teacherQuestion.addOption(new EventOption("尝试回答").fatigue(3).confidence(4));
        allEvents.add(teacherQuestion);
    }

    private static void addStudyEvents() {
        Event mathChallenge = new Event(
                "math_challenge",
                "一道数学难题",
                "今天的数学作业最后一题特别难，大家都在讨论",
                EventType.NORMAL,
                Category.ACADEMIC_PRESSURE
        );
        mathChallenge.addOption(new EventOption("花时间攻克").fatigue(8).confidence(6).subject(Subject.MATH).mastery(5));
        mathChallenge.addOption(new EventOption("先做其他题").fatigue(-2).confidence(-2));
        allEvents.add(mathChallenge);

        // 添加更多学业事件
        Event lateNightStudy = new Event(
                "late_night_study",
                "要不要熬夜",
                "今天作业很多，你在想是否要熬夜完成",
                EventType.NORMAL,
                Category.ACADEMIC_PRESSURE
        );
        lateNightStudy.addOption(new EventOption("熬夜写完").fatigue(12).confidence(4));
        lateNightStudy.addOption(new EventOption("早点睡觉").fatigue(-5).confidence(-2).selfConsistency(3));
        allEvents.add(lateNightStudy);
    }

    private static void addEnvironmentalEvents() {
        Event weatherChange = new Event(
                "weather_change",
                "天气变了",
                "今天突然降温，大家都有些不适应",
                EventType.NORMAL,
                Category.ENVIRONMENTAL
        );
        weatherChange.addOption(new EventOption("加件衣服").emotion(3).fatigue(-2));
        weatherChange.addOption(new EventOption("坚持一下").fatigue(4).confidence(2));
        allEvents.add(weatherChange);

        Event classroomNoise = new Event(
                "classroom_noise",
                "教室很吵",
                "晚自习时，教室后面有些吵，影响学习",
                EventType.NORMAL,
                Category.ENVIRONMENTAL
        );
        classroomNoise.addOption(new EventOption("戴上耳机").fatigue(2).selfConsistency(4));
        classroomNoise.addOption(new EventOption("去安静的走廊").fatigue(1).confidence(2));
        allEvents.add(classroomNoise);
    }

    public static List<Event> getAllEvents() {
        return new ArrayList<>(allEvents);
    }

    // ===== 事件抽选已移动到 EventEngine（instance，注入 Random），
    //     保证"roll type == actual event type"，此处在全局只保留事件目录 =====

    public enum RelationshipEventType {
        FRIENDLY_POSITIVE,
        NEUTRAL,
        COMPETITIVE_NEGATIVE
    }

    public static RelationshipEventType rollRelationshipEventType(Student npc) {
        return rollRelationshipEventType(npc, new Random());
    }

    /** 注入 Random 版：关系事件类型选择走统一随机上下文（NPC_REACTION 通道）。 */
    public static RelationshipEventType rollRelationshipEventType(Student npc, Random rng) {
        double modifier = RelationshipEngine.getEventWeightModifier(npc);
        double friendlyWeight = modifier > 1.0 ? modifier : 1.0;
        double neutralWeight = 1.0;
        double competitiveWeight = modifier < 1.0 ? 1.0/modifier : 1.0;
        double totalWeight = friendlyWeight + neutralWeight + competitiveWeight;
        double roll = (rng != null ? rng : EventPool.random).nextDouble() * totalWeight;

        if (roll < friendlyWeight) {
            return RelationshipEventType.FRIENDLY_POSITIVE;
        } else if (roll < friendlyWeight + neutralWeight) {
            return RelationshipEventType.NEUTRAL;
        } else {
            return RelationshipEventType.COMPETITIVE_NEGATIVE;
        }
    }

    public static String getRelationshipEventDescription(RelationshipEventType type, Student npc) {
        String npcName = npc.getName();
        switch(type) {
            case FRIENDLY_POSITIVE:
                String[] positiveMessages = {
                    npcName + "主动过来跟你分享了一些复习资料",
                    npcName + "告诉你这次考试的重点范围",
                    npcName + "邀请你一起参加学习小组"
                };
                return positiveMessages[random.nextInt(positiveMessages.length)];
            case NEUTRAL:
                String[] neutralMessages = {
                    npcName + "像往常一样跟你打招呼",
                    npcName + "问你借了一块橡皮",
                    npcName + "没有特别的举动"
                };
                return neutralMessages[random.nextInt(neutralMessages.length)];
            case COMPETITIVE_NEGATIVE:
                String[] negativeMessages = {
                    npcName + "明显把你当成了主要竞争对手，最近学习更拼了",
                    npcName + "在老师面前暗示你学习状态不好",
                    npcName + "最近刻意跟你保持距离"
                };
                return negativeMessages[random.nextInt(negativeMessages.length)];
            default:
                return npcName + "没有特别的举动";
        }
    }
}

