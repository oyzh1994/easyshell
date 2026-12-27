package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * 作用域删除模板方法测试。
 * <p>
 * 删除流程是模板方法，唯一有差异的「删什么」由 {@link ShellDBTreeItem#dropScope()} 按维度决定：
 * 节点自身有模式维度时删模式，否则删库。本类放在 {@code trees.db} 包下，以便直接调用
 * {@code protected} 的模板方法（跨包测试无法访问）。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ScopeDropTemplateTest {

    /**
     * 临时模式名称
     */
    private static final String DROP_SCHEMA = "ES_DROP_SCOPE";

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
     * 有模式维度：模式节点删除自己的模式，而不是整个库
     *
     * @throws Throwable 异常
     */
    @Test
    public void schemaNodeDropsSchemaDimension() throws Throwable {
        Path file = Files.createTempDirectory("easyshell-drop-h2-").resolve("drop_h2");
        Path directory = file.getParent();
        ShellH2Client client = this.h2Client(file);
        try {
            client.createSchema(new H2Schema(DROP_SCHEMA));
            ShellH2TreeView treeView = new ShellH2TreeView();
            treeView.setClient(client);
            ShellH2RootTreeItem root = treeView.root();
            H2Schema schema = new H2Schema();
            schema.setName(DROP_SCHEMA);
            ShellH2SchemaTreeItem schemaItem = new ShellH2SchemaTreeItem(schema, treeView);
            root.addChild(schemaItem);

            ShellDBTreeItem<?, ?> item = schemaItem;
            assertTrue("删除模式应成功", item.dropScope());
            assertFalse("模式应已删除", this.hasSchema(client, DROP_SCHEMA));
            // 库仍然可用：删的是模式维度，不是库
            assertTrue("库应仍可查询", client.selectSchemas(null).size() > 0);
        } finally {
            client.close();
            this.delete(directory);
        }
    }

    /**
     * 无模式维度：只有库维度的节点走删库分支
     *
     * @throws Throwable 异常
     */
    @Test
    public void databaseScopeDropsDatabaseDimension() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-drop-sqlite-");
        Path file = directory.resolve("drop_sqlite.db");
        ShellSqliteClient client = this.sqliteClient(file);
        try {
            ShellSqliteTreeView treeView = new ShellSqliteTreeView();
            treeView.setClient(client);
            ShellSqliteRootTreeItem root = treeView.root();
            // SQLite 只有库维度，且该方言不支持通过连接删库：抛出的异常即证明走的是删库分支
            ShellDBTreeItem<?, ?> item = root;
            ShellException ex = assertThrows(ShellException.class, item::dropScope);
            assertTrue("应走删库分支，实际异常：" + ex.getMessage(),
                    ex.getMessage() != null && ex.getMessage().contains("does not support dropping databases"));
        } finally {
            client.close();
            this.delete(directory);
        }
    }

    /**
     * 判断模式是否存在
     *
     * @param client 客户端
     * @param schema 模式名称
     * @return 结果
     */
    private boolean hasSchema(ShellH2Client client, String schema) {
        return client.selectSchemas(null).stream().anyMatch(item -> schema.equalsIgnoreCase(item.getName()));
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
