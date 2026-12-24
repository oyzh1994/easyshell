package cn.oyzh.easyshell.qa.scope;

import cn.oyzh.fx.db.DBClient;

/**
 * 数据库/模式生命周期能力模型。
 *
 * <p>不同产品对「库」与「模式」的支持范围差异很大：有的两者都支持（PostgreSQL / SQL Server），
 * 有的只有库（MySQL / MariaDB，模式是库的别名），有的只有模式（Oracle / DB2 / 达梦 / H2），
 * 有的几乎只读（SQLite）。把差异显式建模，测试才能「按能力狠测」而不是一刀切或静默跳过。</p>
 *
 * <p>能力项都对应 {@link DBClient} 的真实契约入口；不支持的操作要么是基类空实现，
 * 要么是方言明确抛异常 / 返回 false，测试据此显式记 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class ScopeCapability {

    /** 方言标识（矩阵行名）。 */
    public final String id;

    // 数据库级能力（renameDatabase = 支持 ALTER DATABASE ... RENAME TO）
    public final boolean createDatabase;
    public final boolean renameDatabase;
    public final boolean dropDatabase;
    public final boolean readDatabases;

    // 模式级能力（renameSchema = 支持 ALTER SCHEMA/USER ... RENAME TO）
    public final boolean createSchema;
    public final boolean renameSchema;
    public final boolean dropSchema;
    public final boolean readSchemas;

    /** 模式的完整限定名是否需要带库名前缀（PG 按库连接；SQLServer 按库连接）。 */
    public final boolean schemaNeedsDb;

    /** createSchema 是否等价于 createDatabase（MySQL：SCHEMA 是 DATABASE 别名）。 */
    public final boolean schemaIsDatabaseAlias;

    /** alterSchema 是否需要密码字段（Oracle：SCHEMA=USER，改口令）。 */
    public final boolean schemaAlterByPassword;

    /** 是否支持删除「含对象的模式」（CASCADE），false 表示 RESTRICT / 不支持。 */
    public final boolean dropSchemaCascade;

    /** 库改名后原名是否可立即重建（SQLServer 物理 .mdf 文件名不随改名改变，重建同名库会冲突）。 */
    public final boolean renameFreesOriginalName;

    private ScopeCapability(String id,
                            boolean createDatabase, boolean renameDatabase, boolean dropDatabase, boolean readDatabases,
                            boolean createSchema, boolean renameSchema, boolean dropSchema, boolean readSchemas,
                            boolean schemaNeedsDb, boolean schemaIsDatabaseAlias,
                            boolean schemaAlterByPassword, boolean dropSchemaCascade,
                            boolean renameFreesOriginalName) {
        this.id = id;
        this.createDatabase = createDatabase;
        this.renameDatabase = renameDatabase;
        this.dropDatabase = dropDatabase;
        this.readDatabases = readDatabases;
        this.createSchema = createSchema;
        this.renameSchema = renameSchema;
        this.dropSchema = dropSchema;
        this.readSchemas = readSchemas;
        this.schemaNeedsDb = schemaNeedsDb;
        this.schemaIsDatabaseAlias = schemaIsDatabaseAlias;
        this.schemaAlterByPassword = schemaAlterByPassword;
        this.dropSchemaCascade = dropSchemaCascade;
        this.renameFreesOriginalName = renameFreesOriginalName;
    }

    // ---- 库 + 模式都支持，且模式可改名、可级联删除 ----
    public static ScopeCapability kingbase() {
        return new ScopeCapability("kingbase",
                true, true, true, true,
                true, true, true, true,
                true, false, false, true, true);
    }

    public static ScopeCapability postgresql() {
        return new ScopeCapability("postgresql",
                true, true, true, true,
                true, true, true, true,
                true, false, false, true, true);
    }

    // ---- 库 + 模式都支持，但模式改名被明确拒绝（TRANSFER 会破坏引用）----
    public static ScopeCapability sqlserver() {
        return new ScopeCapability("sqlserver",
                true, true, true, true,
                true, false, true, true,
                true, false, false, false, false);
    }

    // ---- 只有库；SCHEMA 是 DATABASE 别名，schema 改名不支持 ----
    public static ScopeCapability mysql(boolean mariadb) {
        return new ScopeCapability(mariadb ? "mariadb" : "mysql",
                true, false, true, true,
                !mariadb, false, !mariadb, false,
                false, !mariadb, false, true, true);
    }

    // ---- 只有模式（SCHEMA=USER）；库不可删 ----
    public static ScopeCapability oracle() {
        return new ScopeCapability("oracle",
                false, false, false, false,
                true, false, true, true,
                false, false, true, true, true);
    }

    // ---- 只有模式；库 CRUD 明确抛异常；模式改名仅告警返回 ----
    public static ScopeCapability db2() {
        return new ScopeCapability("db2",
                false, false, false, true,
                true, false, true, true,
                false, false, false, true, true);
    }

    // ---- 只有模式；库不可删；模式改名明确抛异常 ----
    public static ScopeCapability dameng() {
        return new ScopeCapability("dameng",
                false, false, false, false,
                true, false, true, true,
                false, false, false, true, true);
    }

    // ---- 只有模式（单库文件）；库不可删；模式可改名、可级联删除 ----
    public static ScopeCapability h2() {
        return new ScopeCapability("h2",
                false, false, false, true,
                true, true, true, true,
                false, false, false, true, true);
    }

    // ---- 几乎只读：仅 databaseNames / selectDatabases，无 CRUD ----
    public static ScopeCapability sqlite() {
        return new ScopeCapability("sqlite",
                false, false, false, true,
                false, false, false, false,
                false, false, false, false, false);
    }

    @Override
    public String toString() {
        return id;
    }
}
