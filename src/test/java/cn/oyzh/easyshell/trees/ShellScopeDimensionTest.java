package cn.oyzh.easyshell.trees;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.table.ShellPostgresqlTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.dameng.table.ShellDamengTableTreeItem;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 树节点作用域维度解析测试。
 * <p>
 * 覆盖 {@link cn.oyzh.easyshell.trees.db.ShellDBScopeItem} 的三个维度约定：
 * {@code scopeName()} 自报名称，{@code dbName()} 与 {@code schema()} 只回答本节点拥有的维度，
 * 缺失时由 {@link cn.oyzh.easyshell.trees.db.ShellDBTreeItem} 沿父链继续查找。
 * <p>
 * 重点关注两类层级：
 * <ul>
 *     <li>无独立数据库节点的方言（H2、SQLite）：由根节点回答库维度，模式节点必须能向上取得库名，
 *     否则标签页标题会出现 {@code 表名@null(连接)}；</li>
 *     <li>库与模式分层的方言（PostgreSQL）：库节点回答库名、模式节点回答模式名。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellScopeDimensionTest {

    /**
     * H2 模式名称
     */
    private static final String H2_SCHEMA = "ES_SCOPE";

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * H2 没有独立数据库节点：根节点回答库名与模式名，模式节点向上取得库名
     *
     * @throws Throwable 异常
     */
    @Test
    public void h2ResolvesBothDimensionsWithoutDatabaseNode() throws Throwable {
        Path file = Files.createTempDirectory("easyshell-scope-h2-").resolve("scope_h2");
        Path directory = file.getParent();
        ShellH2Client client = this.h2Client(file);
        try {
            ShellH2TreeView treeView = new ShellH2TreeView();
            treeView.setClient(client);
            String dbName = client.defaultDatabaseName();

            ShellH2RootTreeItem root = treeView.root();
            H2Schema schema = new H2Schema();
            schema.setName(H2_SCHEMA);
            ShellH2SchemaTreeItem schemaItem = new ShellH2SchemaTreeItem(schema, treeView);
            root.addChild(schemaItem);
            ShellDBTablesTreeItem<ShellH2Client> tablesItem = new ShellDBTablesTreeItem<ShellH2Client>(treeView);
            schemaItem.addChild(tablesItem);
            ShellDBFunctionsTreeItem<ShellH2Client> functionsItem = new ShellDBFunctionsTreeItem<>(treeView);
            schemaItem.addChild(functionsItem);

            // 根节点自报两个维度
            assertEquals(dbName, root.dbName());
            assertEquals("PUBLIC", root.scopeName());
            assertEquals("PUBLIC", root.schema());

            // 模式节点没有库维度，必须向上由根节点回答（此处曾返回 null，标签页标题变成 @null）
            assertEquals(dbName, schemaItem.dbName());
            assertEquals(H2_SCHEMA, schemaItem.scopeName());
            assertEquals(H2_SCHEMA, schemaItem.schema());

            // 分组节点跨两级向上解析
            assertEquals(dbName, tablesItem.dbName());
            assertEquals(H2_SCHEMA, tablesItem.schema());

            // 数据页面按纯模式定位：H2 的库名（文件名或 mem）混进来会让转储/SQL文件找不到对象
            assertEquals(H2_SCHEMA, schemaItem.dataScope());

            // 例程分组必须取自己的模式，不能把库名当模式名
            assertEquals(H2_SCHEMA, functionsItem.schema());

            // 对象级分组同理：历史上各自覆写 schema(){ return this.dbName(); }，会把库名当模式名
            ShellDBSequencesTreeItem<ShellH2Client> sequencesItem = new ShellDBSequencesTreeItem<>(treeView);
            schemaItem.addChild(sequencesItem);
            assertEquals(H2_SCHEMA, sequencesItem.schema());
            assertEquals(dbName, sequencesItem.dbName());
        } finally {
            client.close();
            this.delete(directory);
        }
    }

    /**
     * SQLite 只有库维度：根节点与分组节点都回答库名，模式维度为空
     *
     * @throws Throwable 异常
     */
    @Test
    public void sqliteReportsDatabaseWithoutSchema() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-scope-sqlite-");
        Path file = directory.resolve("scope_sqlite.db");
        ShellSqliteClient client = this.sqliteClient(file);
        try {
            ShellSqliteTreeView treeView = new ShellSqliteTreeView();
            treeView.setClient(client);
            ShellSqliteRootTreeItem root = treeView.root();
            ShellDBTablesTreeItem<ShellSqliteClient> tablesItem = new ShellDBTablesTreeItem<ShellSqliteClient>(treeView);
            root.addChild(tablesItem);

            assertEquals("main", root.dbName());
            assertNull(root.schema());

            assertEquals("main", tablesItem.dbName());
            assertNull(tablesItem.schema());
        } finally {
            client.close();
            this.delete(directory);
        }
    }

    /**
     * 库与模式分层：库节点只回答库名，模式节点回答两者
     */
    @Test
    public void hierarchicalScopeSplitsDatabaseAndSchema() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setOsType(ShellPrototype.POSTGRESQL);
        connect.setHost("127.0.0.1:15432");
        connect.setDatabase("scope_db");
        connect.setConnectTimeOut(3);
        ShellPostgresqlClient client = new ShellPostgresqlClient(connect);

        ShellPostgresqlTreeView treeView = new ShellPostgresqlTreeView();
        treeView.setClient(client);
        PostgresqlDatabase database = new PostgresqlDatabase();
        database.setName("scope_db");
        ShellPostgresqlDatabaseTreeItem databaseItem = new ShellPostgresqlDatabaseTreeItem(database, treeView);
        treeView.root().addChild(databaseItem);
        PostgresqlSchema schema = new PostgresqlSchema();
        schema.setName("scope_sch");
        ShellPostgresqlSchemaTreeItem schemaItem = new ShellPostgresqlSchemaTreeItem(schema, treeView);
        databaseItem.addChild(schemaItem);

        assertEquals("scope_db", databaseItem.dbName());
        assertEquals("scope_db", databaseItem.scopeName());
        assertNull("库节点没有模式维度", databaseItem.schema());

        assertEquals("scope_db", schemaItem.dbName());
        assertEquals("scope_sch", schemaItem.schema());
        assertEquals("scope_sch", schemaItem.scopeName());
        // 分层方言的数据页面按「库.模式」定位
        assertEquals("scope_db.scope_sch", schemaItem.dataScope());

        // 对象节点跨三级解析：表节点必须拿到模式名，而不是库名
        ShellDBTablesTreeItem<ShellPostgresqlClient> tablesItem = new ShellDBTablesTreeItem<ShellPostgresqlClient>(treeView);
        schemaItem.addChild(tablesItem);
        PostgresqlTable table = new PostgresqlTable();
        table.setName("t_scope");
        ShellPostgresqlTableTreeItem tableItem = new ShellPostgresqlTableTreeItem(table, treeView);
        tablesItem.addChild(tableItem);

        assertEquals("scope_db", tableItem.dbName());
        assertEquals("scope_sch", tableItem.schema());
        assertEquals("scope_sch", tableItem.scopeName());
        // 数据工作流作用域必须是「库.模式」，不能把库名当模式名拼成「库.库」
        assertEquals("scope_db.scope_sch", tableItem.dataScope());
    }

    /**
     * 模式型方言表节点的数据工作流作用域必须是模式名。
     * <p>
     * 达梦表节点曾把 {@code dbName()} 传给导出向导，而达梦没有独立库节点，
     * 该值为空，导致「已选表仍要求重新选择数据库」。回归验证表节点与分组、
     * 模式节点解析出同一作用域（纯模式名，不含库名）。
     */
    @Test
    public void schemaDialectTableNodeDataScopeIsSchema() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setOsType(ShellPrototype.DAMENG);
        connect.setHost("127.0.0.1:15236");
        connect.setConnectTimeOut(3);
        ShellDamengClient damengClient = new ShellDamengClient(connect);
        ShellDamengTreeView damengView = new ShellDamengTreeView();
        damengView.setClient(damengClient);

        DamengSchema damengSchema = new DamengSchema();
        damengSchema.setName("SCOPE_DM_SCH");
        ShellDamengSchemaTreeItem damengSchemaItem =
                new ShellDamengSchemaTreeItem(damengSchema, damengView);
        damengView.root().addChild(damengSchemaItem);
        ShellDBTablesTreeItem<ShellDamengClient> damengTables =
                new ShellDBTablesTreeItem<>(damengView);
        damengSchemaItem.addChild(damengTables);
        DamengTable damengTable = new DamengTable();
        damengTable.setName("t_scope");
        ShellDamengTableTreeItem damengTableItem =
                new ShellDamengTableTreeItem(damengTable, damengView);
        damengTables.addChild(damengTableItem);

        // 达梦无独立库节点，dbName() 取不到值，正是旧实现传空 scope 的根因
        assertNull("达梦表节点不应有库维度", damengTableItem.dbName());
        assertEquals("SCOPE_DM_SCH", damengSchemaItem.dataScope());
        assertEquals("SCOPE_DM_SCH", damengTables.dataScope());
        assertEquals("SCOPE_DM_SCH", damengTableItem.dataScope());
    }

    /**
     * 打开H2客户端
     *
     * @param file 文件
     * @return 客户端
     * @throws Throwable 异常
     */
    private ShellH2Client h2Client(Path file) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start(5);
        return client;
    }

    /**
     * 打开SQLite客户端
     *
     * @param file 文件
     * @return 客户端
     * @throws Throwable 异常
     */
    private ShellSqliteClient sqliteClient(Path file) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
        ShellSqliteClient client = new ShellSqliteClient(connect);
        client.start();
        return client;
    }

    /**
     * 删除目录
     *
     * @param directory 目录
     */
    private void delete(Path directory) {
        if (directory == null || !Files.exists(directory)) {
            return;
        }
        try {
            Files.walk(directory).sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (Exception ignored) {
        }
    }
}
