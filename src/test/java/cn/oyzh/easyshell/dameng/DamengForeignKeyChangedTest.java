package cn.oyzh.easyshell.dameng;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.application.Platform;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦外键设计页打开即显示已编辑（行首 *）的回归测试。
 *
 * <p>根因：达梦 ALL_CONSTRAINTS 没有 UPDATE_RULE 列，旧查询硬编码 NULL，
 * 外键 updatePolicy 加载为 null；设计页初始化更新策略下拉时 selectFirstIfNull
 * 选中首项 CASCADE 并写回模型，与原始快照 null 不同，导致 changed=true、行首显示 *。
 * 修复：查询硬编码 'NO ACTION'（与 Oracle 一致），加载即为确定值，控件选中同值不标记变更。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengForeignKeyChangedTest {

    private static final String HOST = prop("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(prop("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = prop("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = prop("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    // 默认使用连接用户自身的 schema（SYSDBA 一定存在），避免依赖特定容器预置的 DEMO schema。
    private static final String SCHEMA = prop("dameng.schema", "DAMENG_SCHEMA", USER);

    private static ShellDamengClient client;

    /**
     * 启动 JavaFX 与客户端
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
        Assume.assumeTrue("Dameng endpoint is not reachable", reachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
    }

    /**
     * 关闭客户端
     */
    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    /**
     * 真实库加载的外键 updatePolicy 为确定值 NO ACTION，而非 null
     * <p>自建临时父子表，避免依赖各 docker 库预置数据差异。</p>
     */
    @Test
    public void loadedForeignKeyUpdatePolicyIsConcrete() {
        String parent = "FK_CHG_PARENT";
        String child = "FK_CHG_CHILD";
        try {
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + child + "\"");
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + parent + "\"");
            client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + parent + "\" (\"ID\" INT PRIMARY KEY)");
            client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + child + "\" ("
                    + "\"ID\" INT PRIMARY KEY, \"PID\" INT, "
                    + "CONSTRAINT \"FK_CHG\" FOREIGN KEY (\"PID\") REFERENCES \"" + parent + "\"(\"ID\") "
                    + "ON DELETE SET NULL ON UPDATE NO ACTION)");

            List<DamengForeignKey> keys = client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, SCHEMA, child));
            assertFalse("child table should have foreign keys", keys.isEmpty());
            for (DamengForeignKey key : keys) {
                assertEquals("NO ACTION", key.getUpdatePolicy());
                assertFalse("loaded foreign key should not be changed", key.isChanged());
            }
        } finally {
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + child + "\"");
            client.executeSqlSimple(null, SCHEMA, "DROP TABLE IF EXISTS \"" + parent + "\"");
        }
    }

    /**
     * 更新策略下拉以已加载值初始化时不应标记变更（直接复现行首 * 的触发链）
     */
    @Test
    public void policyControlInitDoesNotMarkChanged() throws Exception {
        runOnFx(() -> {
            DamengForeignKey key = new DamengForeignKey();
            key.setName("fk_changed_test");
            key.setTableName("child");
            key.setUpdatePolicy("NO ACTION");
            key.setDeletePolicy("SET NULL");
            key.setReferencedTable("parent");
            key.setReferencedDatabase("DEMO");
            key.addColumn("pid");
            key.addReferencedColumn("id");
            assertFalse(key.isChanged());

            FXComboBox<String> updateCombo = ShellDBForeignKeyControlHelper.updatePolicyControl(
                    new DBForeignKeyUpdatePolicyComboBox(DBDialect.DAMENG), key);
            assertNotNull(updateCombo);
            assertEquals("NO ACTION", updateCombo.getSelectedItem());
            assertEquals("NO ACTION", key.getUpdatePolicy());
            assertFalse("policy control init must not mark foreign key changed", key.isChanged());
        });
    }

    /**
     * 策略为 null 时（旧查询硬编码 NULL 的情形）控件会回写首项并标变更——说明修复针对的场景
     */
    @Test
    public void nullPolicyWouldMarkChanged() throws Exception {
        runOnFx(() -> {
            DamengForeignKey key = new DamengForeignKey();
            key.setUpdatePolicy(null);
            FXComboBox<String> updateCombo = ShellDBForeignKeyControlHelper.updatePolicyControl(
                    new DBForeignKeyUpdatePolicyComboBox(DBDialect.DAMENG), key);
            assertEquals("CASCADE", updateCombo.getSelectedItem());
            assertTrue("null policy回写首项会标记变更，正是旧查询硬编码 NULL 的后果", key.isChanged());
        });
    }

    /**
     * 打开客户端
     */
    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient client = new ShellDamengClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    /**
     * 端口可达判断
     */
    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取属性
     */
    private static String prop(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (StringUtil.isBlank(value)) {
            value = System.getenv(envKey);
        }
        return StringUtil.isBlank(value) ? defaultValue : value;
    }

    /**
     * 在 JavaFX 线程执行断言
     */
    private static void runOnFx(Runnable runnable) throws Exception {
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
}
