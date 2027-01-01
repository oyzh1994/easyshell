package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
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

/**
 * 记录页真库 lane 使用的 CockroachDB {@link DbDriver} 最小适配。
 *
 * <p>记录页只需要方言/作用域/客户端/执行能力；表设计对象工厂在本 lane 中不使用，
 * 显式抛错以免误把「未测试」当成「已通过」。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBLiveDbDriver implements DbDriver {

    private final ShellCockroachDBClient client;

    private final String database;

    private final String schema;

    public CockroachDBLiveDbDriver(ShellCockroachDBClient client, String database, String schema) {
        this.client = client;
        this.database = database;
        this.schema = schema;
    }

    @Override
    public void close() {
        // 生命周期由真库测试统一持有。
    }

    @Override
    public String id() {
        return "cockroachdb-live";
    }

    @Override
    public DBDialect dialect() {
        return DBDialect.KINGBASE;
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
        DBQueryResults<? extends DBQueryResult> results = this.client.executeSql(this.database, this.schema, sql);
        if (results == null || results.getResults().stream().anyMatch(r -> !r.isSuccess())) {
            throw new IllegalStateException("SQL 执行失败: " + sql);
        }
    }

    @Override
    public DBQueryResults<? extends DBQueryResult> executeResult(String sql) {
        return this.client.executeSql(this.database, this.schema, sql);
    }

    @Override
    public void dropTableIfExists(String tableName) {
        this.execute("DROP TABLE IF EXISTS " + this.schema + ".\"" + tableName + "\"");
    }

    @Override
    public String quote(String name) {
        return "\"" + name + "\"";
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
