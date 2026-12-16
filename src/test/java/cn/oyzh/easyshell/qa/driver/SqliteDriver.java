package cn.oyzh.easyshell.qa.driver;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteCheck;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteForeignKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverManager;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * SQLite 文件型方言适配器。
 *
 * <p>SQLite 无 schema 层，库名固定 {@code main}，schema 传 null。目录不回读列注释，
 * 因此注释类断言由场景按 {@link #supportsColumnComment()} 决定跳过，而不是强行失败。</p>
 *
 * <p>SQLite 的检查/外键不通过 param 的 checks/foreignKeys 直接生成，而是由 UI 表设计页
 * 拼成表级 constraints 字符串（见 ShellDBTreeItem#buildSqliteConstraints）。本适配器在
 * 构造参数时复刻同一逻辑，确保测到与 UI 保存一致的行为。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class SqliteDriver implements DbDriver {

    private static final String DB_NAME = "main";

    private ShellSqliteClient client;
    private Path workDirectory;
    private JdbcDriverManager testDriverManager;

    /**
     * 临时安装隔离的 SQLite JDBC provider，供未走 QA harness 的 UI 测试复用。
     * <p>
     * 开发环境通常只安装 PG/MySQL/DB2 等远程驱动，classpath 上的 sqlite-jdbc
     * 不会被内置 provider 识别；这里与 {@link #open()} 使用同一套隔离 registry，
     * 并在关闭时还原默认 provider，避免污染同 JVM 内的其他方言测试。
     *
     * @return 关闭后还原默认 provider 的资源
     * @throws Exception 导入驱动失败
     */
    public static AutoCloseable useTestProvider() throws Exception {
        DbDriverSupport.initializeDriverContext();
        Path driverJar = Path.of(Class.forName("org.sqlite.JDBC")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        Path driverRoot = Files.createTempDirectory("easyshell-qa-sqlite-provider-");
        try {
            JdbcDriverRegistry registry = new JdbcDriverRegistry(
                    driverRoot.resolve("drivers"), ShellJdbcDriverContext.SEED_RESOURCE);
            JdbcDriverManager manager = new JdbcDriverManager(registry);
            JdbcDriver driver = manager.importCustom(
                    "QA SQLite driver", driverJar, "org.sqlite.JDBC", "SQLITE");
            if (driver == null) {
                throw new IllegalStateException("无法导入 sqlite JDBC provider");
            }
            DBConnManager.configureProvider(manager, ignored -> {
            });
        } catch (Exception ex) {
            deleteQuietly(driverRoot);
            throw ex;
        }
        return () -> {
            try {
                DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
                });
            } finally {
                deleteQuietly(driverRoot);
            }
        };
    }

    /**
     * 临时安装隔离 SQLite provider 并把给定连接钉到导入后的真实 id/版本。
     *
     * @param connect 连接
     * @return 关闭后还原默认 provider 的资源
     * @throws Exception 导入失败
     */
    public static AutoCloseable useTestProvider(ShellConnect connect) throws Exception {
        DbDriverSupport.initializeDriverContext();
        Path driverJar = Path.of(Class.forName("org.sqlite.JDBC")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        Path driverRoot = Files.createTempDirectory("easyshell-qa-sqlite-provider-");
        try {
            JdbcDriverRegistry registry = new JdbcDriverRegistry(
                    driverRoot.resolve("drivers"), ShellJdbcDriverContext.SEED_RESOURCE);
            JdbcDriverManager manager = new JdbcDriverManager(registry);
            JdbcDriver driver = manager.importCustom(
                    "QA SQLite driver", driverJar, "org.sqlite.JDBC", "SQLITE");
            if (driver == null) {
                throw new IllegalStateException("无法导入 sqlite JDBC provider");
            }
            var version = driver.getVersions() == null || driver.getVersions().isEmpty()
                    ? null : driver.getVersions().get(0);
            ShellDBProviderConfig.select(connect, driver.getId(),
                    version == null ? null : version.getVersion(),
                    version == null ? null : version.getSource());
            DBConnManager.configureProvider(manager, ignored -> {
            });
        } catch (Exception ex) {
            deleteQuietly(driverRoot);
            throw ex;
        }
        return () -> {
            try {
                DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
                });
            } finally {
                deleteQuietly(driverRoot);
            }
        };
    }

    private static void deleteQuietly(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (Exception ignored) {
        }
    }

    @Override
    public String id() {
        return "sqlite";
    }

    @Override
    public DBDialect dialect() {
        return DBDialect.SQLITE;
    }

    @Override
    public void open() throws Throwable {
        DbDriverSupport.initializeDriverContext();
        // classpath 上的 sqlite-jdbc 未被内置 provider 识别为已安装版本，
        // 用隔离 registry 导入后临时切换 provider（与 DB2 契约测试同一做法）。
        Path driverJar = Path.of(Class.forName("org.sqlite.JDBC")
                .getProtectionDomain().getCodeSource().getLocation().toURI());
        Path driverRoot = Files.createTempDirectory("easyshell-qa-sqlite-provider-");
        JdbcDriverRegistry registry = new JdbcDriverRegistry(
                driverRoot.resolve("drivers"), ShellJdbcDriverContext.SEED_RESOURCE);
        this.testDriverManager = new JdbcDriverManager(registry);
        JdbcDriver driver = this.testDriverManager.importCustom(
                "QA SQLite driver", driverJar, "org.sqlite.JDBC", "SQLITE");
        if (driver == null) {
            throw new IllegalStateException("无法导入 sqlite JDBC provider");
        }
        DBConnManager.configureProvider(this.testDriverManager, ignored -> {
        });

        this.workDirectory = Files.createTempDirectory("easyshell-qa-sqlite-");
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-sqlite");
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(this.workDirectory.resolve("qa.db").toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
        // 隔离 registry 里 importCustom 生成的 id 是 custom-sqlite-<version>，与内置默认
        // driverId(sqlite-3) 不同；必须把连接钉到隔离 provider 的真实 id/版本，否则
        // DBConnManager 按 sqlite-3 在隔离 manager 里 findById 找不到 → provider not installed。
        var version = driver.getVersions() == null || driver.getVersions().isEmpty()
                ? null : driver.getVersions().get(0);
        ShellDBProviderConfig.select(connect, driver.getId(),
                version == null ? null : version.getVersion(),
                version == null ? null : version.getSource());
        this.client = new ShellSqliteClient(connect);
        this.client.start();
    }

    @Override
    public ShellSqliteClient client() {
        return this.client;
    }

    @Override
    public String dbName() {
        return DB_NAME;
    }

    @Override
    public String schema() {
        return null;
    }

    @Override
    public boolean supportsColumnComment() {
        return false;
    }

    @Override
    public boolean supportsColumnSizeReadback() {
        return false;
    }

    @Override
    public boolean supportsGeneratedColumn() {
        return true;
    }

    @Override
    public boolean supportsGeneratedAlter() {
        // SQLite 每次改表都重建，生成属性/表达式可通过重建定义切换。
        return true;
    }

    @Override
    public void configureGenerated(DBColumn column, String expression, String storage) {
        if (expression == null || expression.isBlank()) {
            column.setGenerated(false);
            column.setGeneratedExpression(null);
            column.setGeneratedStorage(null);
        } else {
            column.setGenerated(true);
            column.setGeneratedExpression(expression);
            column.setGeneratedStorage(storage);
        }
        if (column instanceof SQLiteColumn sqliteColumn) {
            sqliteColumn.normalizeGeneratedAttributes();
        }
    }

    @Override
    public boolean supportsAutoIncrement() {
        return true;
    }

    @Override
    public void configureAutoIncrement(DBColumn column, boolean autoIncrement) {
        column.setAutoIncrement(autoIncrement);
    }

    @Override
    public boolean supportsColumnPosition() {
        return true;
    }

    @Override
    public boolean supportsColumnCollation() {
        return true;
    }

    @Override
    public void configureColumnCollation(DBColumn column, String collation) {
        if (column instanceof SQLiteColumn sqliteColumn) {
            sqliteColumn.setCollate(collation);
        }
    }

    @Override
    public boolean supportsTableConstraints() {
        return true;
    }

    @Override
    public void setTableConstraints(DBTable table, String constraints) {
        if (table instanceof SQLiteTable sqliteTable) {
            sqliteTable.setConstraints(constraints);
        }
    }

    @Override
    public boolean supportsWithoutRowId() {
        return true;
    }

    @Override
    public void setWithoutRowId(DBTable table, boolean value) {
        if (table instanceof SQLiteTable sqliteTable) {
            sqliteTable.setWithoutRowid(value);
        }
    }

    @Override
    public boolean supportsStrictTable() {
        return true;
    }

    @Override
    public void setStrictTable(DBTable table, boolean value) {
        if (table instanceof SQLiteTable sqliteTable) {
            sqliteTable.setStrict(value);
        }
    }

    @Override
    public boolean supportsColumnUnique() {
        return true;
    }

    @Override
    public void setColumnUnique(DBColumn column, boolean unique) {
        if (column instanceof SQLiteColumn sqliteColumn) {
            sqliteColumn.setUnique(unique);
        }
    }

    @Override
    public boolean supportsColumnCheck() {
        return true;
    }

    @Override
    public void setColumnCheck(DBColumn column, String clause) {
        if (column instanceof SQLiteColumn sqliteColumn) {
            sqliteColumn.setCheck(clause);
        }
    }

    @Override
    public DBTable newTable(String name) {
        SQLiteTable table = new SQLiteTable(name);
        table.setDbName(DB_NAME);
        return table;
    }

    @Override
    public DBColumn newColumn(String name) {
        SQLiteColumn column = new SQLiteColumn(name);
        column.setDbName(DB_NAME);
        return column;
    }

    @Override
    public DBIndex newIndex(String tableName, String name, String column, boolean unique) {
        SQLiteIndex index = new SQLiteIndex(name);
        index.setTableName(tableName);
        index.setDbName(DB_NAME);
        String cols = column == null || column.isBlank() ? "" : SQLiteGeneratorUtil.quote(column);
        String def = "CREATE " + (unique ? "UNIQUE " : "") + "INDEX " + SQLiteGeneratorUtil.quote(name)
                + " ON " + SQLiteGeneratorUtil.quote(tableName) + " (" + cols + ");";
        index.setDefinition(def);
        index.setOriginalDefinition(def);
        index.setCreated(true);
        return index;
    }

    @Override
    public String triggerBody(String logTable, String event) {
        // 生成器会自行包裹 BEGIN...END，这里只返回体内 SQL 语句。
        return "INSERT INTO " + this.quote(logTable) + "(\"event\") VALUES ('" + event + "');";
    }

    @Override
    public DBTrigger newTrigger(String tableName, String name, String policy, String definition) {
        SQLiteTrigger trigger = new SQLiteTrigger(name);
        trigger.setTableName(tableName);
        trigger.setDbName(DB_NAME);
        trigger.setPolicy(policy);
        trigger.setDefinition(definition);
        trigger.setOriginalDefinition(definition);
        trigger.setCreated(true);
        return trigger;
    }

    @Override
    public DBCheck newCheck(String name, String clause) {
        SQLiteCheck check = new SQLiteCheck(name);
        check.setDbName(DB_NAME);
        check.setClause(clause);
        check.setCreated(true);
        return check;
    }

    @Override
    public DBForeignKey newForeignKey(String name, String column, String refTable,
                                      String refColumn, String deletePolicy) {
        SQLiteForeignKey fk = new SQLiteForeignKey(name);
        fk.setDbName(DB_NAME);
        fk.setColumns(List.of(column));
        fk.setReferencedTable(refTable);
        fk.setReferencedColumns(List.of(refColumn));
        if (deletePolicy != null) {
            fk.setDeletePolicy(deletePolicy);
        }
        fk.setCreated(true);
        return fk;
    }

    /**
     * 复刻 UI 表设计页的 SQLite 约束拼装：把外键与检查转成表级 constraints 字符串。
     */
    private String buildConstraints(SQLiteTable table, List<DBForeignKey> foreignKeys, List<DBCheck> checks) {
        List<String> definitions = new ArrayList<>();
        String base = table.getConstraints();
        if (StringUtil.isNotBlank(base)) {
            definitions.add(base);
        }
        for (DBForeignKey item : foreignKeys) {
            if (item instanceof SQLiteForeignKey fk && !fk.isDeleted() && !fk.isInvalid()) {
                definitions.add(fk.toConstraintSql());
            }
        }
        for (DBCheck item : checks) {
            if (item instanceof SQLiteCheck check && !check.isDeleted() && !check.isInvalid()) {
                definitions.add(check.toConstraintSql());
            }
        }
        return String.join(",\n", definitions);
    }

    @Override
    public DBTableCreateParam<?> createParam(String tableName, String comment, List<DBColumn> columns,
                                             List<DBIndex> indexes, List<DBTrigger> triggers,
                                             List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        SQLiteTable table = (SQLiteTable) this.newTable(tableName);
        table.setComment(comment);
        table.setConstraints(this.buildConstraints(table, foreignKeys, checks));
        List<SQLiteColumn> typed = DbDriverSupport.cast(columns, SQLiteColumn.class);
        for (SQLiteColumn column : typed) {
            column.setTableName(tableName);
        }
        DBTableCreateParam<SQLiteTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, SQLiteIndex.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, SQLiteTrigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, SQLiteCheck.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, SQLiteForeignKey.class)));
        return param;
    }

    @Override
    public DBTableAlertParam<?> alertParam(String tableName, List<DBColumn> columns,
                                           List<DBIndex> indexes, List<DBTrigger> triggers,
                                           List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        SQLiteTable table = (SQLiteTable) this.newTable(tableName);
        table.setOriginalName(tableName);
        // 与 UI 设计页一致：表级约束完全由传入的全量 checks/foreignKeys 生成。
        // 调用方需回读现存约束并原样传回（load→save 全量语义），避免与库中基线重复拼接。
        table.setConstraints(this.buildConstraints(table, foreignKeys, checks));
        List<SQLiteColumn> typed = DbDriverSupport.cast(columns, SQLiteColumn.class);
        for (SQLiteColumn column : typed) {
            column.setTableName(tableName);
        }
        DBTableAlertParam<SQLiteTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(typed));
        param.setIndexes(DBIndexs.of(DbDriverSupport.castAny(indexes, SQLiteIndex.class)));
        param.setTriggers(DBTriggers.of(DbDriverSupport.castAny(triggers, SQLiteTrigger.class)));
        param.setChecks(DBChecks.of(DbDriverSupport.castAny(checks, SQLiteCheck.class)));
        param.setForeignKeys(DBForeignKeys.of(DbDriverSupport.castAny(foreignKeys, SQLiteForeignKey.class)));
        param.setPrimaryKeys(this.client.selectPrimaryKeys(
                this.client.table(this.dbName(), this.schema(), tableName)));
        return param;
    }

    @Override
    public String previewCreate(DBTableCreateParam<?> param) {
        return DBTableCreateSqlGenerator.generateSqlSingle(param, SQLiteTableCreateSqlGenerator.class);
    }

    @Override
    public String previewAlter(DBTableAlertParam<?> param) {
        return DBTableAlertSqlGenerator.generateSqlSingle(param, SQLiteTableAlertSqlGenerator.class);
    }

    @Override
    public void saveCreate(DBTableCreateParam<?> param) {
        this.client.createTable(param);
    }

    @Override
    public void saveAlter(DBTableAlertParam<?> param, String originalName) {
        this.client.alertTable(param);
    }

    @Override
    public List<DBColumn> readColumns(String tableName) {
        return new ArrayList<>(this.client.selectColumns(
                new DBColumnSelectParam(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public List<DBIndex> readIndexes(String tableName) {
        // 第三参是索引名而非表名；按表过滤必须 setTableName。
        DBIndexSelectParam param = new DBIndexSelectParam(this.dbName(), this.schema(), null);
        param.setTableName(tableName);
        return new ArrayList<>(this.client.selectIndexes(param));
    }

    @Override
    public List<DBTrigger> readTriggers(String tableName) {
        return new ArrayList<>(this.client.selectTriggers(
                DBTriggerSelectParam.of(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public List<DBCheck> readChecks(String tableName) {
        return new ArrayList<>(this.client.selectChecks(
                new DBCheckSelectParam(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public List<DBForeignKey> readForeignKeys(String tableName) {
        return new ArrayList<>(this.client.selectForeignKeys(
                new DBForeignKeySelectParam(this.dbName(), this.schema(), tableName)));
    }

    @Override
    public void execute(String sql) {
        this.client.executeSqlSimple(this.dbName(), this.schema(), sql);
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeResult(String sql) {
        return this.client.executeSql(this.dbName(), this.schema(), sql);
    }

    @Override
    public void dropTableIfExists(String tableName) {
        try {
            this.execute("DROP TABLE IF EXISTS " + this.quote(tableName));
        } catch (Exception ignored) {
        }
    }

    @Override
    public String quote(String name) {
        return "\"" + name + "\"";
    }

    @Override
    public void close() {
        try {
            if (this.client != null) {
                this.client.close();
            }
        } finally {
            try {
                DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
                });
            } catch (Exception ignored) {
            }
            if (this.workDirectory != null && Files.exists(this.workDirectory)) {
                try (java.util.stream.Stream<Path> paths = Files.walk(this.workDirectory)) {
                    paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }
}
