package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.fx.db.ShellDBSelectTextField;
import cn.oyzh.easyshell.fx.db.table.ShellDBFieldTextFiled;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.mysql.object.MysqlDatabase;
import cn.oyzh.easyshell.mysql.object.MysqlForeignKey;
import cn.oyzh.easyshell.postgresql.object.PostgresqlForeignKey;
import cn.oyzh.easyshell.sqlite.object.SQLiteForeignKey;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 外键引用字段控件不得在引用库/表为空时查询字段。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBForeignKeyControlTest {

    /**
     * 初始化 JavaFX
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 新增外键时不能拿 null 当库名查字段
     *
     * @throws Exception 异常
     */
    @Test
    public void newForeignKeyDoesNotQueryColumns() throws Exception {
        runOnFx(() -> {
            List<DBColumnSelectParam> calls = new ArrayList<>();
            MysqlForeignKey key = foreignKey(trackingClient(calls));
            ShellDBFieldTextFiled control = key.getReferencedColumnControl();
            assertNotNull(control);
            assertTrue(calls.isEmpty());
            assertEquals("", control.getText());
        });
    }

    /**
     * 没有引用库时回退到当前库，避免 Unknown database 'null'
     *
     * @throws Exception 异常
     */
    @Test
    public void missingReferencedDatabaseFallsBackToCurrentDatabase() throws Exception {
        runOnFx(() -> {
            List<DBColumnSelectParam> calls = new ArrayList<>();
            MysqlForeignKey key = foreignKey(trackingClient(calls));
            key.setReferencedTable("parent");
            key.getReferencedColumnControl();
            assertEquals(1, calls.size());
            assertEquals("app", calls.get(0).getDbName());
            assertEquals("parent", calls.get(0).getTableName());
        });
    }

    /**
     * 已指定引用库时使用引用库查询
     *
     * @throws Exception 异常
     */
    @Test
    public void referencedDatabaseIsUsedWhenAvailable() throws Exception {
        runOnFx(() -> {
            List<DBColumnSelectParam> calls = new ArrayList<>();
            MysqlForeignKey key = foreignKey(trackingClient(calls));
            key.setReferencedDatabase("other");
            key.setReferencedTable("parent");
            key.getReferencedColumnControl();
            assertEquals(1, calls.size());
            assertEquals("other", calls.get(0).getDbName());
            assertEquals("parent", calls.get(0).getTableName());
        });
    }

    /**
     * PostgreSQL 引用模式不能被当成数据库名查询字段
     *
     * @throws Exception 异常
     */
    @Test
    public void postgresReferencedSchemaIsNotUsedAsDatabase() throws Exception {
        runOnFx(() -> {
            List<DBColumnSelectParam> calls = new ArrayList<>();
            PostgresqlForeignKey key = new PostgresqlForeignKey();
            key.setDbClient(trackingClient(calls, DBDialect.POSTGRESQL));
            key.setReferencedDatabase("demo");
            key.setReferencedTable("parent");
            key.getReferencedColumnControl();
            assertEquals(1, calls.size());
            assertNull(calls.get(0).getDbName());
            assertEquals("demo", calls.get(0).getSchema());
            assertEquals("parent", calls.get(0).getTableName());
        });
    }

    /**
     * PostgreSQL 引用表下拉也要按模式查询，不能连同名数据库
     *
     * @throws Exception 异常
     */
    @Test
    public void postgresReferencedTableUsesSchemaScope() throws Exception {
        runOnFx(() -> {
            List<String[]> calls = new ArrayList<>();
            DBClient client = (DBClient) Proxy.newProxyInstance(DBClient.class.getClassLoader(),
                    new Class[]{DBClient.class}, (proxy, method, args) -> {
                        if ("selectTablesSimple".equals(method.getName())) {
                            calls.add(new String[]{(String) args[0], (String) args[1]});
                            return List.of();
                        }
                        if ("getDialect".equals(method.getName())) {
                            return DBDialect.POSTGRESQL;
                        }
                        return null;
                    });
            PostgresqlForeignKey key = new PostgresqlForeignKey();
            key.setReferencedDatabase("demo");
            ShellDBSelectTextField field = ShellDBForeignKeyControlHelper.referencedTableControl(key, client);
            assertNotNull(field);
            assertEquals(1, calls.size());
            assertNull(calls.get(0)[0]);
            assertEquals("demo", calls.get(0)[1]);
        });
    }

    /**
     * SQLite 单连接方言：即使引用库为空也必须查询被引用字段（客户端兜底 main）。
     * 旧守卫把空库名拦掉，设计页「被引用字段」下拉恒为空。
     *
     * @throws Exception 异常
     */
    @Test
    public void sqliteReferencedColumnsQueriedWithBlankScope() throws Exception {
        runOnFx(() -> {
            List<DBColumnSelectParam> calls = new ArrayList<>();
            SQLiteForeignKey key = new SQLiteForeignKey("fk_sqlite");
            key.setDbClient(trackingClient(calls, DBDialect.SQLITE));
            key.setReferencedTable("parent");
            key.getReferencedColumnControl();
            assertEquals("被引用字段查询次数不正确", 1, calls.size());
            assertNull("SQLite 单连接方言不应要求库名", calls.get(0).getDbName());
            assertNull("SQLite 无模式层级", calls.get(0).getSchema());
            assertEquals("parent", calls.get(0).getTableName());
        });
    }

    /**
     * 客户端为空时不抛异常
     *
     * @throws Exception 异常
     */
    @Test
    public void nullClientDoesNotThrow() throws Exception {
        runOnFx(() -> {
            MysqlForeignKey key = foreignKey(null);
            key.setReferencedTable("parent");
            assertNotNull(key.getReferencedColumnControl());
        });
    }

    /**
     * MySQL 引用库下拉要列出数据库，而不是空列表
     *
     * @throws Exception 异常
     */
    @Test
    public void mysqlReferencedDatabaseUsesDatabaseList() throws Exception {
        runOnFx(() -> {
            MysqlForeignKey key = foreignKey(null);
            ShellDBSelectTextField field = ShellDBForeignKeyControlHelper.referencedDatabaseControl(
                    key, scopeClient(DBDialect.MYSQL, List.of("demo2"), List.of()));
            assertTrue(field.getAllItems().contains("demo2"));
            assertEquals("demo2", key.getReferencedDatabase());
        });
    }

    /**
     * 模式方言仍使用模式列表
     *
     * @throws Exception 异常
     */
    @Test
    public void schemaDialectUsesSchemaList() throws Exception {
        runOnFx(() -> {
            PostgresqlForeignKey key = new PostgresqlForeignKey();
            ShellDBSelectTextField field = ShellDBForeignKeyControlHelper.referencedDatabaseControl(
                    key, scopeClient(DBDialect.POSTGRESQL, List.of(), List.of("public")));
            assertTrue(field.getAllItems().contains("public"));
            assertEquals("public", key.getReferencedDatabase());
        });
    }

    /**
     * 设计页加载外键后补写归属库不应标记变更
     *
     * @throws Exception 异常
     */
    @Test
    public void designPageContextDoesNotMarkChanged() throws Exception {
        runOnFx(() -> {
            MysqlForeignKey source = new MysqlForeignKey();
            source.setName("fk_10785");
            source.setUpdatePolicy("CASCADE");
            source.setDeletePolicy("CASCADE");
            source.setReferencedTable("t1");
            source.setReferencedDatabase("demo2");
            source.addColumn("t1_id");
            source.addReferencedColumn("id");

            MysqlForeignKey key = new MysqlForeignKey();
            key.copy(source);
            // 表设计页 initForeignKeyTable 会把当前库补进外键
            key.setDbName("demo2");
            key.setSchema(null);

            assertFalse(key.isChanged());
            assertEquals("demo2", key.getDbName());
            assertEquals("t1", key.getReferencedTable());
        });
    }

    /**
     * 构造测试外键
     *
     * @param client 数据库客户端
     * @return 外键
     */
    private static MysqlForeignKey foreignKey(DBClient client) {
        MysqlForeignKey key = new MysqlForeignKey();
        key.setDbName("app");
        key.setDbClient(client);
        return key;
    }

    /**
     * 构造只记录字段查询参数的客户端代理
     *
     * @param calls 查询参数收集器
     * @return 客户端
     */
    private static DBClient trackingClient(List<DBColumnSelectParam> calls) {
        return trackingClient(calls, DBDialect.MYSQL);
    }

    /**
     * 构造只记录字段查询参数的客户端代理
     *
     * @param calls   查询参数收集器
     * @param dialect 方言
     * @return 客户端
     */
    private static DBClient trackingClient(List<DBColumnSelectParam> calls, DBDialect dialect) {
        return (DBClient) Proxy.newProxyInstance(DBClient.class.getClassLoader(),
                new Class[]{DBClient.class}, (proxy, method, args) -> {
                    if ("selectColumns".equals(method.getName())) {
                        calls.add((DBColumnSelectParam) args[0]);
                        return List.of();
                    }
                    if ("getDialect".equals(method.getName())) {
                        return dialect;
                    }
                    return null;
                });
    }

    /**
     * 构造返回指定库/模式列表的客户端代理
     *
     * @param dialect   方言
     * @param databases 数据库名称
     * @param schemas   模式名称
     * @return 客户端
     */
    private static DBClient scopeClient(DBDialect dialect, List<String> databases, List<String> schemas) {
        return (DBClient) Proxy.newProxyInstance(DBClient.class.getClassLoader(),
                new Class[]{DBClient.class}, (proxy, method, args) -> {
                    if ("selectDatabases".equals(method.getName())) {
                        return databases.stream().map(name -> {
                            MysqlDatabase database = new MysqlDatabase();
                            database.setName(name);
                            return database;
                        }).toList();
                    }
                    if ("selectSchemas".equals(method.getName())) {
                        return schemas.stream().map(name -> {
                            PostgresqlSchema schema = new PostgresqlSchema();
                            schema.setName(name);
                            return schema;
                        }).toList();
                    }
                    if ("getDialect".equals(method.getName())) {
                        return dialect;
                    }
                    return null;
                });
    }

    /**
     * 在 JavaFX 线程执行断言
     *
     * @param runnable 执行体
     * @throws Exception 异常
     */
    private static void runOnFx(FxRunnable runnable) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error[0] != null) {
            throw new AssertionError(error[0]);
        }
    }

    /**
     * JavaFX 执行体
     */
    @FunctionalInterface
    private interface FxRunnable {
        void run();
    }
}
