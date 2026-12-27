package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.trigger.DBTrigger;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 达梦触发器改名集成测试。
 *
 * <p>达梦 {@code DBMS_METADATA.GET_DDL('TRIGGER', ...)} 会返回
 * {@code CREATE OR REPLACE TRIGGER "name" ...}。设计页把定义里的名称改成新名后，
 * 若不再删除原触发器，REPLACE 语句会新建一个触发器，导致改名后多出一个触发器。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengTriggerRenameIntegrationTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "EASYSHELL_DAMENG_TRIGGER_RENAME_IT";
    private static final String TABLE = "t_trigger_rename";
    private static final String OLD_NAME = "trg_old";
    private static final String NEW_NAME = "trg_new";

    private static ShellDamengClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE + "\" (\"id\" INT, \"name\" VARCHAR(64))");
    }

    /**
     * 每个用例前重建源触发器，避免改名/删除用例污染后续用例
     */
    @Before
    public void resetTrigger() {
        for (DBTrigger trigger : client.selectTriggers(new DBTriggerSelectParam(null, SCHEMA, null))) {
            client.dropTrigger(trigger);
        }
        executeTriggerSql("CREATE TRIGGER \"" + OLD_NAME + "\" AFTER UPDATE ON \"" + TABLE
                + "\" FOR EACH ROW BEGIN INSERT INTO \"" + TABLE + "\"(\"id\") VALUES (1); END");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 复现：直接执行改名后的 CREATE OR REPLACE，旧触发器会残留
     */
    @Test
    public void replaceWithNewNameLeavesDuplicate() {
        String definition = client.showCreateTrigger(client.trigger(null, SCHEMA, OLD_NAME));
        String newDefinition = ShellTriggerHelper.renameDefinition(definition, NEW_NAME);
        // 模拟修复前的保存逻辑：OR REPLACE 语句不触发 drop
        client.executeTriggerSql(null, SCHEMA, parse(newDefinition));
        assertTrue("old trigger should still exist", exist(OLD_NAME));
        assertTrue("new trigger created as duplicate", exist(NEW_NAME));
        assertEquals(2, client.selectTriggers(
                new DBTriggerSelectParam(null, SCHEMA, null)).size());
        // 清理，避免影响其他测试
        client.dropTrigger(client.trigger(null, SCHEMA, NEW_NAME));
    }

    /**
     * 改名保存：只保留新触发器，原触发器必须被删除
     */
    @Test
    public void renameTriggerKeepsOnlyNewOne() {
        String definition = client.showCreateTrigger(client.trigger(null, SCHEMA, OLD_NAME));
        String newDefinition = ShellTriggerHelper.renameDefinition(definition, NEW_NAME);
        List<String> sqlList = parse(newDefinition);

        // 改名后 CREATE OR REPLACE 是新建对象，必须先删除原触发器
        assertTrue("renamed OR REPLACE should require dropping original trigger",
                ShellTriggerHelper.requiresDropBeforeCreate(sqlList, OLD_NAME));
        assertTrue("original trigger should exist before save", exist(OLD_NAME));
        client.dropTrigger(client.trigger(null, SCHEMA, OLD_NAME));
        client.executeTriggerSql(null, SCHEMA, sqlList);

        assertTrue("renamed trigger missing", exist(NEW_NAME));
        assertFalse("original trigger should be dropped after rename", exist(OLD_NAME));
        assertEquals(1, client.selectTriggers(
                new DBTriggerSelectParam(null, SCHEMA, null)).size());
    }

    /**
     * 同名 OR REPLACE 修改定义：属于原地替换，不应删除原触发器
     */
    @Test
    public void sameNameReplaceDoesNotRequireDrop() {
        String definition = client.showCreateTrigger(client.trigger(null, SCHEMA, OLD_NAME));
        List<String> sqlList = parse(definition);
        assertFalse("same-name OR REPLACE is in-place",
                ShellTriggerHelper.requiresDropBeforeCreate(sqlList, OLD_NAME));
    }

    private static List<String> parse(String definition) {
        return DBSqlParser.getParser(definition, DBDialect.DAMENG).parseSql()
                .stream().filter(s -> s != null && !s.isBlank()).toList();
    }

    private static boolean exist(String name) {
        return client.existTrigger(client.trigger(null, SCHEMA, name));
    }

    private static void executeTriggerSql(String sql) {
        client.executeTriggerSql(null, SCHEMA, List.of(sql));
    }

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

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property,
                System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
