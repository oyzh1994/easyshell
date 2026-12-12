package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 记录页真库 lane 的通用最小 {@link DbDriver} 适配。
 *
 * <p>只实现记录页需要的方言、作用域、客户端和 SQL 执行能力；表设计能力显式抛错，
 * 避免把「未测试」误当成「已通过」。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class SimpleLiveDbDriver implements DbDriver {

    private final String id;
    private final DBDialect dialect;
    private final DBClient client;
    private final String database;
    private final String schema;
    private final String quote;
    private final Function<String, DBQueryResults<? extends DBQueryResult>> executor;

    public SimpleLiveDbDriver(String id, DBDialect dialect, DBClient client,
                              String database, String schema, String quote,
                              Function<String, DBQueryResults<? extends DBQueryResult>> executor) {
        this.id = id;
        this.dialect = dialect;
        this.client = client;
        this.database = database;
        this.schema = schema;
        this.quote = quote;
        this.executor = executor;
    }

    public SimpleLiveDbDriver(String id, DBDialect dialect, DBClient client,
                              String database, String schema, String quote) {
        this(id, dialect, client, database, schema, quote,
                sql -> client.executeSql(database, schema, sql));
    }

    @Override
    public void close() {
        // 生命周期由真库测试统一持有。
    }

    @Override
    public String id() {
        return this.id;
    }

    @Override
    public DBDialect dialect() {
        return this.dialect;
    }

    @Override
    public void open() {
        // 连接由真库测试打开。
    }

    @Override
    public DBClient client() {
        return this.client;
    }

    @Override
    public String dbName() {
        return this.database;
    }

    @Override
    public String schema() {
        return this.schema;
    }

    @Override
    public void execute(String sql) {
        DBQueryResults<? extends DBQueryResult> results = this.exec(sql);
        if (results == null) {
            throw new IllegalStateException("SQL 执行失败（无结果）: " + sql);
        }
        String failures = results.getResults().stream()
                .filter(r -> !r.isSuccess())
                .map(r -> r.getContent() + " => " + r.getMsg())
                .collect(Collectors.joining("; "));
        if (!failures.isEmpty() || results.getErrMsg() != null && !results.getErrMsg().isEmpty()) {
            throw new IllegalStateException("SQL 执行失败: " + sql
                    + "\nerrMsg=" + results.getErrMsg()
                    + "\nfailures=" + failures);
        }
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeResult(String sql) {
        return this.exec(sql);
    }

    private DBQueryResults<? extends DBQueryResult> exec(String sql) {
        return this.executor.apply(sql);
    }

    @Override
    public void dropTableIfExists(String tableName) {
        this.execute("DROP TABLE IF EXISTS " + this.quote(tableName));
    }

    @Override
    public String quote(String name) {
        return this.quote + name + this.quote;
    }

    @Override
    public DBTable newTable(String name) {
        throw unsupported();
    }

    @Override
    public DBColumn newColumn(String name) {
        throw unsupported();
    }

    @Override
    public DBIndex newIndex(String tableName, String name, String column, boolean unique) {
        throw unsupported();
    }

    @Override
    public DBTrigger newTrigger(String tableName, String name, String policy, String definition) {
        throw unsupported();
    }

    @Override
    public String triggerBody(String logTable, String event) {
        throw unsupported();
    }

    @Override
    public DBCheck newCheck(String name, String clause) {
        throw unsupported();
    }

    @Override
    public DBForeignKey newForeignKey(String name, String column, String refTable,
                                      String refColumn, String deletePolicy) {
        throw unsupported();
    }

    @Override
    public DBTableCreateParam<?> createParam(String tableName, String comment, List<DBColumn> columns,
                                             List<DBIndex> indexes, List<DBTrigger> triggers,
                                             List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        throw unsupported();
    }

    @Override
    public DBTableAlertParam<?> alertParam(String tableName, List<DBColumn> columns,
                                           List<DBIndex> indexes, List<DBTrigger> triggers,
                                           List<DBCheck> checks, List<DBForeignKey> foreignKeys) {
        throw unsupported();
    }

    @Override
    public String previewCreate(DBTableCreateParam<?> param) {
        throw unsupported();
    }

    @Override
    public String previewAlter(DBTableAlertParam<?> param) {
        throw unsupported();
    }

    @Override
    public void saveCreate(DBTableCreateParam<?> param) {
        throw unsupported();
    }

    @Override
    public void saveAlter(DBTableAlertParam<?> param, String originalName) {
        throw unsupported();
    }

    @Override
    public List<DBColumn> readColumns(String tableName) {
        throw unsupported();
    }

    @Override
    public List<DBIndex> readIndexes(String tableName) {
        throw unsupported();
    }

    @Override
    public List<DBTrigger> readTriggers(String tableName) {
        throw unsupported();
    }

    @Override
    public List<DBCheck> readChecks(String tableName) {
        throw unsupported();
    }

    @Override
    public List<DBForeignKey> readForeignKeys(String tableName) {
        throw unsupported();
    }

    private static UnsupportedOperationException unsupported() {
        return new UnsupportedOperationException("记录页 live lane 不使用表设计能力");
    }
}
