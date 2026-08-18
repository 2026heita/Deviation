package deviation.config;

/** Snapshot 配置：正式 GameSnapshot schema 版本与稳定性常量 */
public final class SnapshotConfig {

    /** GameSnapshot schema 版本。新增字段时递增并写 v1→v2 迁移 */
    public static final int SAVE_SCHEMA_VERSION = 2;

    /** 明确不支持的旧版本号 */
    public static final int FIRST_SUPPORTED_SCHEMA_VERSION = 2;

    private SnapshotConfig() {}
}