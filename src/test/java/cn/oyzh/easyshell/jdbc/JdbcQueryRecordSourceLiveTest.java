package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 查询结果来源与记录编辑实库测试（PostgreSQL）。
 * <p>
 * PostgreSQL 驱动的 {@code ResultSetMetaData} 不返回 catalog/schema，结果解析若把
 * 模式名回填进 dbName，查询结果页保存时会按错误库名新建连接，报
 * {@code FATAL: database "demo" does not exist}。这里验证结果来源能正确区分库与模式，
 * 并模拟查询结果页按 {@code result.dbName()/schema()} 更新、删除记录。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcQueryRecordSourceLiveTest {

    /**
     * 判断端口是否可达
     *
     * @param port 端口
     * @return 是否可达
     */
    private static boolean reachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 打开通用 JDBC 客户端
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("query-record-source-it");
        connect.setUser("postgres");
        connect.setPassword("postgres@2026");
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellJdbcHelper.setUrl(connect, "jdbc:postgresql://127.0.0.1:15432/postgres");
        ShellDBProviderConfig.select(connect, "postgresql-42", "42.7.15", "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * 执行查询并取首条成功结果
     *
     * @param client   客户端
     * @param database 库
     * @param schema   模式
     * @param sql      SQL
     * @return 结果
     */
    private static ShellJdbcExecuteResult execute(ShellJdbcClient client, String database,
                                                  String schema, String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(database, schema, sql);
        assertTrue("SQL 执行失败: " + results.getErrMsg(), results.isSuccess());
        List<? extends DBQueryResult> list = results.getResults();
        assertNotNull(list);
        assertTrue(!list.isEmpty());
        ShellJdbcExecuteResult result = (ShellJdbcExecuteResult) list.getFirst();
        assertTrue(result.isSuccess());
        return result;
    }

    /**
     * 按名称查找字段
     *
     * @param columns 字段列表
     * @param name    字段名称
     * @return 字段
     */
    private static DBColumn column(List<? extends DBColumn> columns, String name) {
        return columns.stream().filter(item -> name.equalsIgnoreCase(item.getName()))
                .findFirst().orElseThrow();
    }

    /**
     * 构造主键对象
     *
     * @param result 查询结果
     * @param record 记录
     * @return 主键
     */
    private static JdbcRecordPrimaryKey primaryKey(ShellJdbcExecuteResult result, JdbcRecord record) {
        DBColumn idColumn = column(result.columnList(), "id");
        Object id = record.getValue("id");
        JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
        key.setColumn(idColumn);
        key.setColumnName("id");
        key.setData(id);
        key.setOriginalData(id);
        return key;
    }

    /**
     * PostgreSQL：查询结果来源区分库与模式，并可按结果来源更新、删除记录。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlQueryResultSourceAndEdit() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String database = "postgres";
        String schemaName = "demo";
        String table = "jdbc_query_src_probe_t";
        try (ShellJdbcClient client = open()) {
            client.executeSqlSimple(database, null, "CREATE SCHEMA IF NOT EXISTS " + schemaName);
            client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS " + schemaName + "." + table);
            client.executeSqlSimple(database, null,
                    "CREATE TABLE " + schemaName + "." + table
                            + " (id integer PRIMARY KEY, name varchar(32))");
            client.executeSqlSimple(database, null,
                    "INSERT INTO " + schemaName + "." + table + " VALUES (1, 'init')");
            try {
                // 从 public 作用域显式查询 demo 模式的表
                ShellJdbcExecuteResult result = execute(client, database, "public",
                        "SELECT * FROM " + schemaName + "." + table);
                assertEquals("查询结果库名不应被模式名覆盖", database, result.dbName());
                assertEquals(schemaName, result.schema());
                assertEquals(table, result.tableName());
                assertTrue("主键应被识别", result.isUpdatable());
                assertEquals(1, result.getCount());
                JdbcRecord record = result.getRecords().getFirst();
                assertEquals("init", record.getValue("name"));

                // 模拟查询结果页保存：直接使用 result.dbName()/result.schema()
                DBRecordUpdateParam<JdbcRecordPrimaryKey> updateParam =
                        new DBRecordUpdateParam<>(result.dbName(), result.schema());
                updateParam.setDbName(result.dbName());
                updateParam.setSchema(result.schema());
                updateParam.setTableName(result.tableName());
                updateParam.setPrimaryKey(primaryKey(result, record));
                DBRecordData updateData = new DBRecordData();
                updateData.put(column(result.columnList(), "name"), "updated");
                updateParam.setUpdateRecord(updateData);
                assertEquals(1L, client.updateRecord(updateParam));

                DBRecordSelectParam<DBColumn, JdbcRecordPrimaryKey> selectParam =
                        new DBRecordSelectParam<>(database, schemaName, table);
                JdbcRecord updated = client.selectRecords(selectParam).getFirst();
                assertEquals("updated", updated.getValue("name"));

                // 当前模式下的非限定查询也应得到正确的库名与模式
                ShellJdbcExecuteResult scoped = execute(client, database, schemaName,
                        "SELECT * FROM " + table);
                assertEquals(database, scoped.dbName());
                assertEquals(schemaName, scoped.schema());
                assertEquals(table, scoped.tableName());
                assertTrue(scoped.isUpdatable());

                // 查询结果页删除同样按结果来源定位
                DBRecordDeleteParam<JdbcRecordPrimaryKey> deleteParam =
                        new DBRecordDeleteParam<>(result.dbName(), result.schema());
                deleteParam.setDbName(result.dbName());
                deleteParam.setSchema(result.schema());
                deleteParam.setTableName(result.tableName());
                deleteParam.setPrimaryKey(primaryKey(result, updated));
                assertEquals(1L, client.deleteRecord(deleteParam));
                assertTrue(client.selectRecords(selectParam).isEmpty());
            } finally {
                client.executeSqlSimple(database, null,
                        "DROP TABLE IF EXISTS " + schemaName + "." + table);
            }
        }
    }

    /**
     * PostgreSQL：查询结果应识别并跳过生成列，新增/更新记录不再写入生成列。
     *
     * @throws Throwable 异常
     */
    @Test
    public void postgresqlQueryResultGeneratedColumn() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        String database = "postgres";
        String schemaName = "demo";
        String table = "jdbc_query_generated_col_t";
        try (ShellJdbcClient client = open()) {
            client.executeSqlSimple(database, null, "CREATE SCHEMA IF NOT EXISTS " + schemaName);
            client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS " + schemaName + "." + table);
            client.executeSqlSimple(database, null,
                    "CREATE TABLE " + schemaName + "." + table
                            + " (id integer PRIMARY KEY, name varchar(32),"
                            + " c_upper varchar(32) GENERATED ALWAYS AS (upper(name)) STORED)");
            try {
                ShellJdbcExecuteResult result = execute(client, database, "public",
                        "SELECT * FROM " + schemaName + "." + table);
                DBColumn idColumn = column(result.columnList(), "id");
                DBColumn nameColumn = column(result.columnList(), "name");
                DBColumn upperColumn = column(result.columnList(), "c_upper");
                assertTrue("查询结果应识别生成列", upperColumn.isGenerated());
                assertFalse("普通列不应被标记为生成列", nameColumn.isGenerated());
                assertEquals(schemaName, upperColumn.getSchema());
                assertEquals(database, upperColumn.getDbName());

                // 模拟查询结果页新增行：填写 id、name，生成列即使带值也不应进入 INSERT
                JdbcRecord draft = new JdbcRecord(result.columnList());
                for (DBColumn column : result.columnList()) {
                    draft.putValue(column, null);
                }
                draft.putValue(idColumn, "1");
                draft.putValue(nameColumn, "abc");
                assertTrue("生成列属性应为只读", draft.getProperty("c_upper").isReadonly());
                DBRecordData insertData = draft.getRecordData();
                assertFalse("INSERT 不应包含生成列", insertData.columns().contains("c_upper"));
                assertTrue(insertData.columns().contains("name"));

                DBRecordInsertParam<JdbcRecordPrimaryKey> insertParam =
                        new DBRecordInsertParam<>(result.dbName(), result.schema());
                insertParam.setDbName(result.dbName());
                insertParam.setSchema(result.schema());
                insertParam.setTableName(result.tableName());
                insertParam.setRecord(insertData);
                assertEquals(1L, client.insertRecord(insertParam));

                ShellJdbcExecuteResult insertedResult = execute(client, database, "public",
                        "SELECT * FROM " + schemaName + "." + table);
                assertEquals(1, insertedResult.getCount());
                JdbcRecord inserted = insertedResult.getRecords().getFirst();
                assertEquals("abc", inserted.getValue("name"));
                assertEquals("ABC", inserted.getValue("c_upper"));

                // 更新：即使调用方误把生成列放进更新数据，也应跳过而非写入生成列
                DBRecordData updateData = new DBRecordData();
                updateData.put(column(insertedResult.columnList(), "name"), "xyz");
                updateData.put(column(insertedResult.columnList(), "c_upper"), "IGNORED");
                DBRecordUpdateParam<JdbcRecordPrimaryKey> updateParam =
                        new DBRecordUpdateParam<>(insertedResult.dbName(), insertedResult.schema());
                updateParam.setDbName(insertedResult.dbName());
                updateParam.setSchema(insertedResult.schema());
                updateParam.setTableName(insertedResult.tableName());
                updateParam.setPrimaryKey(primaryKey(insertedResult, inserted));
                updateParam.setUpdateRecord(updateData);
                assertEquals(1L, client.updateRecord(updateParam));

                JdbcRecord updated = execute(client, database, "public",
                        "SELECT * FROM " + schemaName + "." + table).getRecords().getFirst();
                assertEquals("xyz", updated.getValue("name"));
                assertEquals("XYZ", updated.getValue("c_upper"));
            } finally {
                client.executeSqlSimple(database, null,
                        "DROP TABLE IF EXISTS " + schemaName + "." + table);
            }
        }
    }
}
