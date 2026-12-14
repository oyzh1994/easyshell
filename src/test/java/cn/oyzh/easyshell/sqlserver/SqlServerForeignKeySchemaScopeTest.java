package cn.oyzh.easyshell.sqlserver;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.fx.db.ShellDBSelectTextField;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerForeignKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTableTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.table.DBTableComboBox;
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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * SQL Server 外键引用模式作用域回归测试。
 *
 * <p>复现用户截图场景：库 {@code EASYSHELL_SQLSERVER} / 模式 {@code EASYSHELL_SRC} / 表 {@code OBJECT_TEST}，
 * 新增外键时“被引用模式”列落到系统角色模式（db_datareader），引用表下拉为空。
 * 根因是新增外键时未把当前表所在模式补写到引用模式快照，下拉按空作用域查询 {@code SYS.SCHEMAS} 首个系统模式。
 * 本类锁定模型回退链、设计页补写、下拉查询作用域三个环节，与 H2 同类修复对称。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class SqlServerForeignKeySchemaScopeTest {

    private static final String DB = "EASYSHELL_SQLSERVER";

    private static final String SCHEMA = "EASYSHELL_SRC";

    private static final String TABLE = "OBJECT_TEST";

    @BeforeClass
    public static void startJavaFx() {
        ShellJdbcDriverContext.initialize();
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 新建外键的显式引用模式默认必须是空的，才能与回退值区分。
     */
    @Test
    public void explicitReferencedSchemaIsNullByDefault() {
        SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
        assertNull("新建外键不应带显式引用模式", foreignKey.explicitReferencedSchema());
    }

    /**
     * 未显式写引用模式时，回退到外键所属模式，且不污染显式快照。
     */
    @Test
    public void referencedDatabaseFallsBackToOwningSchema() {
        SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
        foreignKey.setDbName(DB);
        foreignKey.setSchema(SCHEMA);
        assertEquals(SCHEMA, foreignKey.getReferencedDatabase());
        assertNull("回退不应污染显式模式快照", foreignKey.explicitReferencedSchema());
    }

    /**
     * SQL Server 的 dbName 是库名而非模式名，绝不能被当成引用模式回退。
     * 该用例直接锁死“库名污染模式”这条错误回退路径。
     */
    @Test
    public void referencedDatabaseNeverFallsBackToDbName() {
        SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
        foreignKey.setDbName(DB);
        assertNull("库名不能当引用模式回退", foreignKey.getReferencedDatabase());
    }

    /**
     * 用户显式选择的引用模式（含 dbo）必须被保留，不能被当前模式覆盖。
     */
    @Test
    public void explicitReferencedSchemaTakesPrecedence() {
        SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
        foreignKey.setSchema(SCHEMA);
        foreignKey.setReferencedDatabase("dbo");
        assertEquals("dbo", foreignKey.getReferencedDatabase());
        assertEquals("dbo", foreignKey.explicitReferencedSchema());
    }

    /**
     * 新增外键经真实 initDesignForeignKey 后，必须补写当前表所在模式，
     * 否则引用表下拉会落到 SYS.SCHEMAS 的系统角色模式。
     */
    @Test
    public void initDesignForeignKeyBackfillsCurrentSchemaForNewForeignKey() throws Throwable {
        runFx(() -> {
            SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
            this.tableTreeItem().initDesignForeignKey(foreignKey, List.of(), TABLE);
            assertEquals(SCHEMA, foreignKey.explicitReferencedSchema());
            assertEquals(SCHEMA, foreignKey.getReferencedDatabase());
            assertEquals("库名应随作用域补写", DB, foreignKey.getDbName());
        });
    }

    /**
     * 回读的已有外键带显式引用模式时，initDesignForeignKey 不得覆盖它。
     */
    @Test
    public void initDesignForeignKeyDoesNotOverwriteExplicitSchema() throws Throwable {
        runFx(() -> {
            SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_existing");
            foreignKey.setReferencedDatabase("dbo");
            this.tableTreeItem().initDesignForeignKey(foreignKey, List.of(), TABLE);
            assertEquals("显式引用模式被设计页覆盖", "dbo", foreignKey.explicitReferencedSchema());
        });
    }

    /**
     * 模式下拉必须按当前外键所属库查询，不能走无参查询落到 master 只剩系统角色。
     */
    @Test
    public void referencedSchemaControlLoadsUserSchemasFromCurrentDatabase() throws Throwable {
        runFx(() -> {
            List<String> queriedDatabases = new ArrayList<>();
            DBClient trackingClient = (DBClient) Proxy.newProxyInstance(
                    DBClient.class.getClassLoader(), new Class[]{DBClient.class},
                    (proxy, method, args) -> {
                        if ("getDialect".equals(method.getName())) {
                            return DBDialect.SQLSERVER;
                        }
                        if ("selectSchemas".equals(method.getName())) {
                            queriedDatabases.add(args == null || args.length == 0 ? null : (String) args[0]);
                            SqlServerSchema user = new SqlServerSchema();
                            user.setName(SCHEMA);
                            SqlServerSchema system = new SqlServerSchema();
                            system.setName("db_datareader");
                            return List.of(system, user);
                        }
                        return null;
                    });
            SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
            foreignKey.setDbName(DB);
            foreignKey.setReferencedDatabase(SCHEMA);
            ShellDBSelectTextField field = ShellDBForeignKeyControlHelper.referencedDatabaseControl(
                    foreignKey, trackingClient);
            assertEquals("模式下拉查询次数不正确", 1, queriedDatabases.size());
            assertEquals("模式下拉未按外键所属库查询", DB, queriedDatabases.get(0));
            assertTrue("模式下拉未列出当前库的用户模式: " + field.getAllItems(),
                    field.getAllItems().contains(SCHEMA));
        });
    }

    /**
     * 引用表下拉必须同时按外键所属库与引用模式查询：SQL Server 连接按库划分，
     * 库名为空会连到 master，即使模式名正确也查不到当前库的表。
     */
    @Test
    public void referencedTableControlQueriesByCurrentSchema() throws Throwable {
        runFx(() -> {
            List<String[]> calls = new ArrayList<>();
            DBClient trackingClient = (DBClient) Proxy.newProxyInstance(
                    DBClient.class.getClassLoader(), new Class[]{DBClient.class},
                    (proxy, method, args) -> {
                        if ("selectTablesSimple".equals(method.getName())) {
                            calls.add(new String[]{(String) args[0], (String) args[1]});
                            SqlServerTable parent = new SqlServerTable();
                            parent.setName("PARENT");
                            return List.of(parent);
                        }
                        if ("getDialect".equals(method.getName())) {
                            return DBDialect.SQLSERVER;
                        }
                        return null;
                    });
            SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
            foreignKey.setDbName(DB);
            foreignKey.setSchema(SCHEMA);
            foreignKey.setReferencedDatabase(SCHEMA);
            ShellDBSelectTextField field = ShellDBForeignKeyControlHelper.referencedTableControl(
                    foreignKey, trackingClient);
            assertEquals("引用表下拉查询次数不正确", 1, calls.size());
            assertEquals("引用表下拉未传外键所属库", DB, calls.get(0)[0]);
            assertEquals("引用表下拉未按当前模式查询", SCHEMA, calls.get(0)[1]);
            assertEquals("引用表下拉未列出父表", "PARENT", field.getAllItems().get(0));
        });
    }

    /**
     * 被引用字段下拉必须按外键所属库建立连接、按引用模式与表名查询字段。
     * SQL Server 的 selectColumns 用 param.getDbName() 建连接，库名为空会连到
     * master，导致当前库模式下的表字段查不到——界面表现为“被引用字段”下拉为空。
     */
    @Test
    public void referencedColumnControlQueriesColumnsByCurrentDatabase() throws Throwable {
        runFx(() -> {
            List<String[]> calls = new ArrayList<>();
            DBClient trackingClient = (DBClient) Proxy.newProxyInstance(
                    DBClient.class.getClassLoader(), new Class[]{DBClient.class},
                    (proxy, method, args) -> {
                        if ("selectColumns".equals(method.getName())) {
                            DBColumnSelectParam param = (DBColumnSelectParam) args[0];
                            calls.add(new String[]{param.getDbName(), param.getSchema(), param.getTableName()});
                            return List.of();
                        }
                        if ("getDialect".equals(method.getName())) {
                            return DBDialect.SQLSERVER;
                        }
                        return null;
                    });
            SqlServerForeignKey foreignKey = new SqlServerForeignKey("fk_new");
            foreignKey.setDbName(DB);
            foreignKey.setSchema(SCHEMA);
            foreignKey.setReferencedDatabase(SCHEMA);
            foreignKey.setReferencedTable("t1");
            ShellDBForeignKeyControlHelper.referencedColumnControl(foreignKey, trackingClient, SCHEMA);
            assertEquals("被引用字段查询次数不正确", 1, calls.size());
            assertEquals("被引用字段查询未传外键所属库（会连到master）", DB, calls.get(0)[0]);
            assertEquals("被引用字段查询未按引用模式查询", SCHEMA, calls.get(0)[1]);
            assertEquals("被引用字段查询表名不正确", "t1", calls.get(0)[2]);
        });
    }

    /**
     * 构造挂在作用域下的真实 SQL Server 表树节点，覆盖 schema/dbName 以模拟
     * 真库树层级（schema 节点沿父链提供 EASYSHELL_SRC）。
     */
    private ShellSqlServerTableTreeItem tableTreeItem() {
        ShellSqlServerTreeView treeView = new ShellSqlServerTreeView();
        SqlServerTable table = new SqlServerTable();
        table.setName(TABLE);
        return new ShellSqlServerTableTreeItem(table, treeView) {
            @Override
            public String schema() {
                return SCHEMA;
            }

            @Override
            public String dbName() {
                return DB;
            }

            @Override
            public DBDialect getDialect() {
                return DBDialect.SQLSERVER;
            }
        };
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    private static void runFx(ThrowingRunnable action) throws Throwable {
        CountDownLatch latch = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX 断言超时");
        }
        if (error[0] != null) {
            throw error[0];
        }
    }
}
