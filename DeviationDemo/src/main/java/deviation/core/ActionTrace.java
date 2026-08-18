package deviation.core;

public class ActionTrace {

    public static void log(String type, String nodeId, String result) {
        System.out.println(
            "[ActionTrace] type=" + type +
            " node=" + nodeId +
            " result=" + result
        );
    }
}
