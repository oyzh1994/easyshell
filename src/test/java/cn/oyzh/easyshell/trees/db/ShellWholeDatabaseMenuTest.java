package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.database.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.schema.PostgresqlSchema;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import javafx.scene.control.MenuItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 整库级数据操作（转储、传输）的方言门控测试。
 * <p>
 * 只有库层级（如 MySQL）能整库转储/传输；存在模式层级（库-模式-对象）的方言必须先选模式，
 * 库节点的入口以禁用态保留，模式节点不受影响。本类放在 {@code trees.db} 包下，
 * 以便直接调用 {@code protected} 的能力判定与菜单构建方法。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellWholeDatabaseMenuTest {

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
     * 两级结构（库-表）：整库转储与传输可用
     */
    @Test
    public void mysqlDatabaseKeepsWholeDatabaseActions() {
        ShellMysqlTreeView treeView = new ShellMysqlTreeView();
        treeView.setClient(new ShellMysqlClient(this.connect(ShellPrototype.MYSQL)));
        MysqlDatabase database = new MysqlDatabase();
        database.setName("es_menu_db");
        ShellMysqlDatabaseTreeItem databaseItem = new ShellMysqlDatabaseTreeItem(database, treeView);
        treeView.root().addChild(databaseItem);

        assertTrue("MySQL 只有库层级，应支持整库操作", databaseItem.supportWholeDatabase());

        List<MenuItem> items = databaseItem.getMenuItems();
        MenuItem dump = this.find(items, I18nHelper.dumpData());
        MenuItem transport = this.find(items, I18nHelper.transportData());
        assertTrue("两级结构应提供转储入口", dump != null);
        assertTrue("两级结构应提供传输入口", transport != null);
        assertFalse("两级结构不应禁用转储", dump.isDisable());
        assertFalse("两级结构不应禁用传输", transport.isDisable());
    }

    /**
     * 三级结构（库-模式-对象）：库节点的整库转储与传输禁用
     */
    @Test
    public void hierarchicalDatabaseDisablesWholeDatabaseActions() {
        ShellPostgresqlTreeView treeView = new ShellPostgresqlTreeView();
        treeView.setClient(new ShellPostgresqlClient(this.connect(ShellPrototype.POSTGRESQL)));
        PostgresqlDatabase database = new PostgresqlDatabase();
        database.setName("es_menu_db");
        ShellPostgresqlDatabaseTreeItem databaseItem = new ShellPostgresqlDatabaseTreeItem(database, treeView);
        treeView.root().addChild(databaseItem);

        assertFalse("三级结构整库操作无法定位对象，应不支持", databaseItem.supportWholeDatabase());

        List<MenuItem> items = databaseItem.getMenuItems();
        MenuItem dump = this.find(items, I18nHelper.dumpData());
        MenuItem transport = this.find(items, I18nHelper.transportData());
        assertTrue("三级结构应保留转储入口（禁用态）", dump != null);
        assertTrue("三级结构应保留传输入口（禁用态）", transport != null);
        assertTrue("三级结构的转储入口必须禁用", dump.isDisable());
        assertTrue("三级结构的传输入口必须禁用", transport.isDisable());
    }

    /**
     * 模式节点不受影响：转储与传输仍然可用
     */
    @Test
    public void schemaNodeKeepsDataWorkflowActions() {
        ShellPostgresqlTreeView treeView = new ShellPostgresqlTreeView();
        treeView.setClient(new ShellPostgresqlClient(this.connect(ShellPrototype.POSTGRESQL)));
        PostgresqlDatabase database = new PostgresqlDatabase();
        database.setName("es_menu_db");
        ShellPostgresqlDatabaseTreeItem databaseItem = new ShellPostgresqlDatabaseTreeItem(database, treeView);
        treeView.root().addChild(databaseItem);
        PostgresqlSchema schema = new PostgresqlSchema();
        schema.setName("es_menu_schema");
        ShellPostgresqlSchemaTreeItem schemaItem = new ShellPostgresqlSchemaTreeItem(schema, treeView);
        databaseItem.addChild(schemaItem);

        List<MenuItem> items = schemaItem.getMenuItems();
        MenuItem dump = this.find(items, I18nHelper.dumpData());
        MenuItem transport = this.find(items, I18nHelper.transportData());
        assertTrue("模式节点应提供转储入口", dump != null);
        assertTrue("模式节点应提供传输入口", transport != null);
        assertFalse("模式节点不应禁用转储", dump.isDisable());
        assertFalse("模式节点不应禁用传输", transport.isDisable());
    }

    /**
     * 按文本查找菜单项
     *
     * @param items 菜单项列表
     * @param text  菜单文本
     * @return 菜单项，未找到时返回null
     */
    private MenuItem find(List<MenuItem> items, String text) {
        for (MenuItem item : items) {
            if (text.equals(item.getText())) {
                return item;
            }
        }
        return null;
    }

    /**
     * 构建连接信息
     *
     * @param type 连接类型
     * @return 连接信息
     */
    private ShellConnect connect(String type) {
        ShellConnect connect = new ShellConnect();
        connect.setType(type);
        connect.setOsType(type);
        connect.setHost("127.0.0.1:13306");
        connect.setConnectTimeOut(3);
        return connect;
    }
}
