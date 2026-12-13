package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengUtil;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦位图索引内部表（BM$_&lt;数字&gt;）导出/传输过滤回归测试。
 *
 * <p>对应用户 00:38 日志中的 {@code 无效的表名[BM$_33565266]}：达梦为位图索引
 * （如 {@code CREATE BITMAP INDEX idx ON t(name)}）自动创建内部辅助表 {@code BM$_<数字>}，
 * 它出现在 {@code ALL_TABLES}、{@code DBMS_METADATA.GET_DDL('TABLE',...)} 能导出，
 * 但达梦禁止用户单独 CREATE（报「无效的表名」）。旧实现 {@code selectTables} 从 ALL_TABLES
 * 全量抓取，把内部表当普通表进入 UI 列表/导出/传输，回放转储 SQL 时建表失败并级联
 * 注释、插入失败。</p>
 *
 * <p>修复：{@link ShellDamengClient#selectTables} 与 {@code selectTriggers} 用
 * {@code NOT LIKE 'BM$%'} 从源头过滤；{@link ShellDamengUtil#isBitmapInternalObjectName(String)}
 * 供解析旧转储文件时容错。本类建一张带位图索引的表，验证内部表被识别、不再出现在
 * selectTables 结果与整库转储 SQL 中，用户表与用户位图索引仍保留。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DamengBitmapInternalTableTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "25237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA001");
    private static final String SCHEMA = "ESDM_BITMAP";
    private static final String TABLE = "BM_SRC";
    private static final String BITMAP_INDEX = "IDX_BM_SRC_NAME";

    private static ShellDamengClient client;
    private static ShellDataAdapter adapter;
    private static Path workDirectory;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        Assume.assumeTrue("Dameng data adapter is not registered", adapter != null);
        workDirectory = Files.createTempDirectory("easyshell-dm-bitmap-");
        dropSchema(SCHEMA);
        createSchema(SCHEMA);
        prepareFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropSchema(SCHEMA);
                client.close();
            }
        } catch (Exception ignored) {
        } finally {
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(java.util.Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 内部对象名识别：覆盖辅助表、内部触发器与普通表/索引的边界（纯逻辑，无数据库依赖）。
     */
    @Test
    public void recognizesBitmapInternalObjectNames() {
        assertTrue("辅助表应识别", ShellDamengUtil.isBitmapInternalObjectName("BM$_33565266"));
        assertTrue("内部触发器应识别", ShellDamengUtil.isBitmapInternalObjectName("BM$_TRG_33565266"));
        assertFalse("普通表不应误伤", ShellDamengUtil.isBitmapInternalObjectName(TABLE));
        assertFalse("用户位图索引不应误伤", ShellDamengUtil.isBitmapInternalObjectName(BITMAP_INDEX));
        assertFalse("空名不应误伤", ShellDamengUtil.isBitmapInternalObjectName(""));
        assertFalse("null 不应误伤", ShellDamengUtil.isBitmapInternalObjectName(null));

        assertTrue("SQL 中引用辅助表应识别",
                ShellDamengUtil.containsBitmapInternalObject("CREATE TABLE \"BM$_33565266\" (...)"));
        assertTrue("COMMENT 引用辅助表应识别",
                ShellDamengUtil.containsBitmapInternalObject("COMMENT ON TABLE \"BM$_33565266\" IS '';"));
        assertFalse("普通建表语句不应误伤",
                ShellDamengUtil.containsBitmapInternalObject("CREATE TABLE \"" + TABLE + "\" (...)"));
    }

    /**
     * 真库位图索引应产生 BM$_ 内部辅助表，且被 selectTables 过滤掉。
     *
     * <p>反向验证：直接查 ALL_TABLES 能看到内部表，但走修复后的 selectTables 看不到；
     * 去掉 SQL 的 NOT LIKE 'BM$%' 后本用例会精确失败。</p>
     */
    @Test
    public void selectTablesExcludesBitmapInternalTable() throws Exception {
        // 先确认夹具确实产生了内部辅助表（证明测试有效）
        String cnt = client.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER = '" + SCHEMA + "' AND TABLE_NAME LIKE 'BM$%'");
        assertTrue("位图索引应产生 BM$_ 内部辅助表，否则本用例无效: count=" + cnt,
                cnt != null && Integer.parseInt(cnt) > 0);
        String internal = client.queryString(null, SCHEMA,
                "SELECT TABLE_NAME FROM ALL_TABLES WHERE OWNER = '" + SCHEMA + "' AND TABLE_NAME LIKE 'BM$%'");
        assertTrue("内部表名应可被识别: " + internal, ShellDamengUtil.isBitmapInternalObjectName(internal));

        // 走修复后的 selectTables：用户表在、内部表不在
        DBTableSelectParam param = new DBTableSelectParam(null, SCHEMA);
        param.setFull(true);
        param.setSchema(SCHEMA);
        List<DamengTable> tables = client.selectTables(param);
        assertTrue("用户表必须仍在: " + tables, tables.stream().anyMatch(t -> TABLE.equalsIgnoreCase(t.getName())));
        assertFalse("位图内部表不得出现在 selectTables: " + tables,
                tables.stream().anyMatch(t -> ShellDamengUtil.isBitmapInternalObjectName(t.getName())));
    }

    /**
     * 整库转储 SQL 不含位图内部表定义，但保留用户表与用户位图索引。
     *
     * <p>反向验证：去掉 selectTables 的过滤后，转储文件会出现 "BM$_..." 而精确失败。</p>
     */
    @Test
    public void dumpExcludesBitmapInternalTableButKeepsUserIndex() throws Exception {
        Path dump = workDirectory.resolve("dump-bitmap.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCHEMA);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 1); // 仅结构
        dumpHandler.doAction();

        String content = Files.readString(dump);
        assertTrue("转储应包含用户表", content.contains(TABLE));
        assertTrue("用户位图索引必须保留: " + content, content.contains(BITMAP_INDEX));
        assertFalse("位图内部表不得出现在转储 SQL: " + content,
                Pattern.compile("\"BM\\$_(TRG_)?\\d+\"").matcher(content).find());
    }

    // ===== 辅助方法 =====

    private static void prepareFixture() throws Exception {
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified(TABLE) + " ("
                + quoted("ID") + " INT NOT NULL,"
                + quoted("NAME") + " VARCHAR(64),"
                + "CONSTRAINT " + quoted("PK_BM_SRC") + " PRIMARY KEY (" + quoted("ID") + "))");
        client.executeSqlSimple(null, SCHEMA, "CREATE BITMAP INDEX " + quoted(BITMAP_INDEX)
                + " ON " + qualified(TABLE) + " (" + quoted("NAME") + ")");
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

    private static String qualified(String name) {
        return quoted(SCHEMA) + "." + quoted(name);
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
