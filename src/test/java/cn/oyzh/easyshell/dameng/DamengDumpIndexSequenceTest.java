package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengUtil;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦转储 SQL 运行异常回归测试（系统索引 + 序列边界）。
 *
 * <p>对应用户 23:13 日志中的两类工具 bug：</p>
 * <ol>
 *   <li>{@code CREATE OR REPLACE INDEX "INDEX3356xxxx"} 报「无效的索引名」/「此列列表已索引」：
 *       达梦为主键/唯一/外键约束自动创建的系统索引名形如 {@code INDEX}+数字，随建表语句生成、
 *       目标库重建时改名且禁止按旧名操作。转储曾把它们当作普通索引写出，运行必然失败。
 *       修复：{@link ShellDamengUtil#isSystemGeneratedIndexName(String)} 识别并在转储时跳过。</li>
 *   <li>{@code CREATE SEQUENCE ... START WITH 1 MINVALUE 2} 报 -3605：
 *       序列值推进后 GET_DDL 回读的 START WITH 与 MINVALUE 冲突。
 *       修复：转储序列时调用 {@link ShellDamengUtil#normalizeSequenceCreateDdl(String)}（与传输对齐）。</li>
 * </ol>
 *
 * <p>本类建一张带主键/唯一/外键（产生系统索引）+ 用户显式索引的表、和一个值推进后
 * ALTER MINVALUE 的冲突序列，dump 成 SQL 文件后断言文件里不含系统索引定义、序列 DDL
 * 已归一化，再把文件运行到新模式验证用户索引与序列都能建成。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengDumpIndexSequenceTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "25237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA001");
    private static final String SCHEMA = "ESDM_DUMP_IS";
    private static final String TARGET_SCHEMA = "ESDM_DUMP_IS_T";
    private static final String TABLE = "T_INDEX_SEQ";
    private static final String USER_INDEX = "IDX_T_INDEX_SEQ_NAME";
    private static final String SEQUENCE = "SEQ_CONFLICT";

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
        workDirectory = Files.createTempDirectory("easyshell-dm-dump-is-");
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
     * 系统自动索引识别：覆盖主键/外键系统索引与用户显式索引的边界。
     */
    @Test
    public void systemGeneratedIndexNameRecognition() {
        assertTrue("主键系统索引应被识别", ShellDamengUtil.isSystemGeneratedIndexName("INDEX33564036"));
        assertTrue("外键系统索引应被识别", ShellDamengUtil.isSystemGeneratedIndexName("INDEX33"));
        assertFalse("用户显式索引不应被误伤", ShellDamengUtil.isSystemGeneratedIndexName(USER_INDEX));
        assertFalse("含字母的数字索引名不应误伤", ShellDamengUtil.isSystemGeneratedIndexName("INDEX33A"));
        assertFalse("空名不应误伤", ShellDamengUtil.isSystemGeneratedIndexName(""));
        assertFalse("null 不应误伤", ShellDamengUtil.isSystemGeneratedIndexName(null));
    }

    /**
     * 转储文件不得包含系统索引定义，但必须保留用户显式索引。
     *
     * <p>反向验证：去掉 dumpIndex 中 isSystemGeneratedIndexName 过滤，本用例会因
     * 转储文件出现 {@code "INDEX3356xxxx"} 而精确失败。</p>
     */
    @Test
    public void dumpExcludesSystemIndexesButKeepsUserIndex() throws Exception {
        String content = Files.readString(dumpWholeSchema("dump-index.sql"));
        assertTrue("转储应包含用户表", content.contains(TABLE));
        assertTrue("用户显式索引必须被转储: " + content, content.contains(USER_INDEX));
        assertFalse("系统自动索引不得出现在转储 SQL 中: " + content,
                Pattern.compile("\"INDEX\\d+\"").matcher(content).find());
    }

    /**
     * 转储文件里的冲突序列 DDL 必须已归一化，且能在新库建成。
     *
     * <p>反向验证：去掉 dumpSequence 的 normalizeSequenceCreateDdl 调用，本用例会因
     * 文件残留 {@code MINVALUE 2} 且目标库建序列报 -3605 而精确失败。</p>
     */
    @Test
    public void dumpNormalizesConflictingSequenceAndRestores() throws Throwable {
        Path dump = dumpWholeSchema("dump-sequence.sql");
        String content = Files.readString(dump);
        assertTrue("转储应包含冲突序列", content.contains(SEQUENCE));
        assertFalse("原始冲突边界 MINVALUE 2 必须被归一化: " + content,
                content.contains("MINVALUE 2"));
        assertTrue("归一化后应下调 MINVALUE: " + content, content.contains("MINVALUE 0"));

        createSchema(TARGET_SCHEMA);
        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_SCHEMA);
        runHandler.file(dump.toFile());
        runHandler.doAction();

        assertNotNull("冲突序列应能在目标库建成",
                client.selectSequence(new DBSequenceSelectParam(null, TARGET_SCHEMA, SEQUENCE)));
        assertTrue("用户显式索引应随表恢复",
                client.existIndex(client.index(null, TARGET_SCHEMA, USER_INDEX)));
        assertNotNull("表应恢复", client.selectTable(client.tableParam(null, TARGET_SCHEMA, TABLE)));
    }

    // ===== 辅助方法 =====

    private static Path dumpWholeSchema(String fileName) throws Exception {
        Path dump = workDirectory.resolve(fileName);
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCHEMA);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 1); // 仅结构，避免本测试表无数据的干扰
        dumpHandler.doAction();
        return dump;
    }

    private static void prepareFixture() throws Exception {
        // 主键(id) + 唯一(code) + 外键(t1_id->id) 会产生 INDEX+数字 系统索引；
        // 自引用父列 code 为唯一，保证外键可建。
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualified(TABLE) + " ("
                + quoted("ID") + " INT NOT NULL,"
                + quoted("CODE") + " VARCHAR(32),"
                + quoted("NAME") + " VARCHAR(64),"
                + quoted("PARENT_ID") + " INT,"
                + "CONSTRAINT " + quoted("PK_IS") + " PRIMARY KEY (" + quoted("ID") + "),"
                + "CONSTRAINT " + quoted("UK_IS_CODE") + " UNIQUE (" + quoted("CODE") + "),"
                + "CONSTRAINT " + quoted("FK_IS_PARENT") + " FOREIGN KEY (" + quoted("PARENT_ID")
                + ") REFERENCES " + qualified(TABLE) + "(" + quoted("ID") + "))");
        client.executeSqlSimple(null, SCHEMA, "CREATE INDEX " + quoted(USER_INDEX)
                + " ON " + qualified(TABLE) + " (" + quoted("NAME") + ")");

        // 值推进到 >=2 后再 ALTER MINVALUE 2，使 GET_DDL 回读 START WITH 1 / MINVALUE 2 冲突
        client.executeSqlSimple(null, SCHEMA, "CREATE SEQUENCE " + qualified(SEQUENCE)
                + " INCREMENT BY 1 START WITH 1 MAXVALUE 999999 MINVALUE 1 CACHE 10");
        for (int i = 0; i < 3; i++) {
            client.queryString(null, SCHEMA, "SELECT " + qualified(SEQUENCE) + ".NEXTVAL FROM DUAL");
        }
        client.executeSqlSimple(null, SCHEMA, "ALTER SEQUENCE " + qualified(SEQUENCE) + " MINVALUE 2");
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
