package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengUtil;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.data.handler.DataTransportHandler;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 达梦自引用外键数据传输回归测试（SREF_CON_TRIG 违反引用约束）。
 *
 * <p>对应用户传输日志中的 {@code -2672: SREF_CON_TRIG..._AS line 23}「违反引用约束」。
 * 达梦为自引用外键建立语句级内部触发器，{@code SELECT *} 无 ORDER BY 时按索引顺序
 * 返回，子行可能先于父行落入 insertBatch 而报错。真实数据（DEMO.object_test）完整，
 * 子行在前（CHILD-1/CHILD-2/ROOT-1/ROOT-2）可稳定复现。</p>
 *
 * <p>修复：{@link ShellDamengUtil#selectSelfReferenceConstraintNames} 识别自引用外键，
 * 传输该表数据前临时 DISABLE 约束、数据落盘后 ENABLE（数据完整时校验通过）。
 * 非自引用外键由表级依赖排序保证，不在此列。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DamengSelfRefTransportTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "25237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA001");
    private static final String SCHEMA = "ESDM_SELFREF";
    private static final String TARGET_SCHEMA = "ESDM_SELFREF_T";
    private static final String TABLE = "OBJECT_TEST";
    private static final String FK_PARENT = "FK_SELF_PARENT";
    private static final String FK_OWNER = "FK_SELF_OWNER";

    private static ShellDamengClient client;
    private static ShellDataAdapter adapter;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        Assume.assumeTrue("Dameng data adapter is not registered", adapter != null);
        dropSchema(SCHEMA);
        dropSchema(TARGET_SCHEMA);
        createSchema(SCHEMA);
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropSchema(SCHEMA);
                dropSchema(TARGET_SCHEMA);
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 自引用外键识别：只认引用目标为本表的外键，不误伤引用别表的外键。
     */
    @Test
    public void detectsOnlySelfReferenceConstraints() {
        List<String> names = ShellDamengUtil.selectSelfReferenceConstraintNames(client, SCHEMA, TABLE);
        assertTrue("应识别两个自引用外键: " + names, names.contains(FK_PARENT));
        assertTrue("应识别两个自引用外键: " + names, names.contains(FK_OWNER));
        assertEquals("自引用外键数量", 2, names.size());
    }

    /**
     * 传输自引用表数据成功，且约束最终恢复 ENABLED。
     *
     * <p>夹具数据按 code 索引顺序为 CHILD 先于 ROOT，分页 selectLimit=2 时第一批全是子行。
     * 反向验证：去掉 transportTable 的 DISABLE/ENABLE 包裹，本用例会因 -2672 精确失败；
     * 若只 DISABLE 不 ENABLE，末尾约束状态断言会精确失败。</p>
     */
    @Test
    public void transportsSelfReferenceTableWithConstraintsRestored() throws Exception {
        createSchema(TARGET_SCHEMA);
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = transportObjects(
                Map.of(ShellDataObjectType.TABLE, List.of(TABLE)));
        DataTransportHandler handler = adapter.createTransportHandler();
        adapter.applyTransportHandler(handler, client, client, SCHEMA, TARGET_SCHEMA, 0, objects);
        // 强制分页边界：每批 2 行，第一批为 CHILD-1/CHILD-2（子行先于父行）
        ((DBDataTransportHandler) handler).setSelectLimit(2);
        handler.doAction();

        assertEquals("四行数据都应传输成功",
                "4", client.queryString(null, TARGET_SCHEMA,
                        "SELECT COUNT(*) FROM " + qualifiedTarget(TABLE)));
        assertEquals("父行数据应完整", "ROOT-1",
                client.queryString(null, TARGET_SCHEMA,
                        "SELECT " + quoted("CODE") + " FROM " + qualifiedTarget(TABLE)
                                + " WHERE " + quoted("ID") + " = 1"));
        assertEquals("子行应指向父行", "ROOT-1",
                client.queryString(null, TARGET_SCHEMA,
                        "SELECT " + quoted("PARENT_CODE") + " FROM " + qualifiedTarget(TABLE)
                                + " WHERE " + quoted("ID") + " = 3"));
        // 约束必须恢复为 ENABLED，不能停留在 DISABLED
        assertEquals("自引用外键应恢复 ENABLED",
                "ENABLED", constraintStatus(TARGET_SCHEMA, FK_PARENT));
        assertEquals("自引用外键应恢复 ENABLED",
                "ENABLED", constraintStatus(TARGET_SCHEMA, FK_OWNER));
    }

    // ===== 辅助方法 =====

    private static String constraintStatus(String schema, String name) {
        return client.queryString(null, schema,
                "SELECT STATUS FROM ALL_CONSTRAINTS WHERE OWNER = '" + schema
                        + "' AND CONSTRAINT_NAME = '" + name + "'");
    }

    private static void prepareFixture() throws Exception {
        // 与用户 DEMO.object_test 同构：ID 主键设为 NOT CLUSTER，NAME 建 CLUSTER INDEX，
        // 使 SELECT * 无 ORDER BY 时按 name 聚集索引返回，CHILD-* < ROOT-*（子行在前）。
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualifiedSource(TABLE) + " ("
                + quoted("ID") + " INT NOT NULL,"
                + quoted("CODE") + " VARCHAR(32),"
                + quoted("NAME") + " VARCHAR(64),"
                + quoted("PARENT_CODE") + " VARCHAR(32),"
                + quoted("OWNER_CODE") + " VARCHAR(32),"
                + "CONSTRAINT " + quoted("PK_OBJ") + " NOT CLUSTER PRIMARY KEY (" + quoted("ID") + "),"
                + "CONSTRAINT " + quoted("UK_OBJ_CODE") + " UNIQUE (" + quoted("CODE") + "))");
        client.executeSqlSimple(null, SCHEMA, "ALTER TABLE " + qualifiedSource(TABLE)
                + " ADD CONSTRAINT " + quoted(FK_PARENT) + " FOREIGN KEY (" + quoted("PARENT_CODE")
                + ") REFERENCES " + qualifiedSource(TABLE) + "(" + quoted("CODE") + ") ON DELETE SET NULL WITH INDEX");
        client.executeSqlSimple(null, SCHEMA, "ALTER TABLE " + qualifiedSource(TABLE)
                + " ADD CONSTRAINT " + quoted(FK_OWNER) + " FOREIGN KEY (" + quoted("OWNER_CODE")
                + ") REFERENCES " + qualifiedSource(TABLE) + "(" + quoted("CODE") + ") ON DELETE SET NULL WITH INDEX");
        client.executeSqlSimple(null, SCHEMA, "CREATE CLUSTER INDEX " + quoted("IDX_OBJ_NAME")
                + " ON " + qualifiedSource(TABLE) + " (" + quoted("NAME") + ")");
        // 数据完整：父 ROOT-1/ROOT-2，子 CHILD-1->ROOT-1、CHILD-2->ROOT-2
        // NAME 用 aa-/bb- 给子行、cc-/dd- 给父行，使 SELECT * 按 name 索引顺序时子行在前
        // （与用户 DEMO.object_test 的 'child one'<'root one' 返回顺序一致），从而稳定复现 bug。
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (1,'ROOT-1','cc-root-one',NULL,NULL)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (2,'ROOT-2','dd-root-two',NULL,NULL)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (3,'CHILD-1','aa-child-one','ROOT-1','ROOT-2')");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (4,'CHILD-2','bb-child-two','ROOT-2','ROOT-1')");
    }

    private static Map<ShellDataObjectType, List<DBDataTransportObject>> transportObjects(
            Map<ShellDataObjectType, List<String>> selected) {
        Map<ShellDataObjectType, List<DBDataTransportObject>> objects = new EnumMap<>(ShellDataObjectType.class);
        for (ShellDataObjectType type : adapter.capabilities().transportObjects()) {
            List<DBDataTransportObject> list = new ArrayList<>();
            for (String name : selected.getOrDefault(type, List.of())) {
                DBDataTransportObject object = new DBDataTransportObject();
                object.setName(name);
                list.add(object);
            }
            objects.put(type, list);
        }
        return objects;
    }

    private static void createSchema(String schema) {
        DamengSchema object = new DamengSchema();
        object.setName(schema);
        client.createSchema(object);
    }

    private static void dropSchema(String schema) {
        try {
            if (client != null && client.existSchema(schema)) {
                client.dropSchema(null, schema);
            }
        } catch (Exception ignored) {
        }
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient c = new ShellDamengClient(connect);
        c.start(5000);
        assertTrue(c.isConnected());
        return c;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String qualifiedSource(String name) {
        return quoted(SCHEMA) + "." + quoted(name);
    }

    private static String qualifiedTarget(String name) {
        return quoted(TARGET_SCHEMA) + "." + quoted(name);
    }

    private static String quoted(String name) {
        return "\"" + name + "\"";
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
