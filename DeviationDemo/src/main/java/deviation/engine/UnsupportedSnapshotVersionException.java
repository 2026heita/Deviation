package deviation.engine;

/** Snapshot 版本不支持（明确拒绝恢复，不静默降级 / NPE）。 */
public class UnsupportedSnapshotVersionException extends RuntimeException {
    public UnsupportedSnapshotVersionException(String message) {
        super(message);
    }
}