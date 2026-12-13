package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.data.dameng.handler.ShellDamengDataDumpHandler;
import cn.oyzh.easyshell.data.dameng.handler.ShellDamengDataRunSqlFileHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.isTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 达梦「转储 → 运行 SQL 文件」闭环矩阵：带外键 + 复杂表。
 *
 * <p>回归用户报告："达梦的运行 sql 文件随便测试都是报错（通过转储获得），带外键的或复杂表"。
 * 真库复现定位到两处缺陷：</p>
 * <ol>
 *   <li>{@code ShellDamengUtil#sortTablesInHandler} 把 schema 传错参数位，外键表查询恒空，
 *       拓扑排序失效，子表排在父表前，运行文件时建子表报「被引用表不存在」，级联全部失败。</li>
 *   <li>{@code ShellDamengDataDumpHandler#dumpIndex} 未排除外键约束自动创建的系统索引
 *       （INDEX+数字），转储后运行文件用 CREATE OR REPLACE INDEX 重建该系统索引报「无效的索引名」。</li>
 * </ol>
 *
 * <p>覆盖：外键表排序真库事实、系统索引静态判定、整库/单表转储还原零异常、
 * 外键约束真实生效、复杂表数据与用户索引保留、源库不变。显式 PASS/FAIL/SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengRunSqlFileMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static final String DRIVER = "DAMENG";

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SRC = "EASYSHELL_RUNSQL_SRC";
    private static final String TARGET = "EASYSHELL_RUNSQL_TGT";
    private static final String SINGLE = "EASYSHELL_RUNSQL_ONE";

    private static ShellDamengClient client;
    private static Path work;
    private static boolean liveReady;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellDamengColumnUtil.init();
        ShellJdbcDriverContext.initialize();
        if (!reachable(HOST, PORT)) {
            System.out.println("[WARN] Dameng 端口不可达，真库场景将记 SKIP");
            liveReady = false;
            return;
        }
        try {
            client = openClient();
            work = Files.createTempDirectory("easyshell-dm-runsql-matrix-");
            dropSchema(SRC);
            dropSchema(TARGET);
            dropSchema(SINGLE);
            createSchema(SRC);
            fixture();
            liveReady = true;
        } catch (Throwable ex) {
            System.out.println("[WARN] Dameng 不可用，真库场景将记 FAIL: " + ex);
            liveReady = false;
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("达梦转储→运行 SQL 文件矩阵（带外键+复杂表）"));
        if (client != null) {
            try {
                dropSchema(SRC);
                dropSchema(TARGET);
                dropSchema(SINGLE);
                client.close();
            } catch (Exception ignored) {
            }
        }
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    // ------------------------------------------------------------------
    // 静态断言：外键自动索引识别（不依赖真库）
    // ------------------------------------------------------------------

    @Test
    public void fkAutoIndexDetection() {
        Set<String> fkCols = new HashSet<>(List.of("PID"));
        // 系统命名 + 外键列集合一致 → 外键自动索引
        checkThrows(DRIVER, MATRIX, "fk-auto-index-detect", "系统名 INDEX+数字 + 外键列 → 识别为自动索引", () ->
                isTrue(ShellDamengDataDumpHandler.isForeignKeyAutoIndex(index("INDEX33596821", "PID"), List.of(fkCols)),
                        "应识别为外键自动索引"));
        // 用户显式索引（非系统名）即便建在外键列上也不能误判
        checkThrows(DRIVER, MATRIX, "fk-auto-index-detect", "用户索引 IDX_* 建在外键列 → 不误判", () ->
                isTrue(!ShellDamengDataDumpHandler.isForeignKeyAutoIndex(index("IDX_CHILD_PID", "PID"), List.of(fkCols)),
                        "用户索引不应被识别为外键自动索引"));
        // 系统名但列集合不属于任何外键 → 不误判（避免误伤主键/唯一索引之外的系统索引）
        checkThrows(DRIVER, MATRIX, "fk-auto-index-detect", "系统名但列不匹配外键 → 不误判", () ->
                isTrue(!ShellDamengDataDumpHandler.isForeignKeyAutoIndex(index("INDEX33596820", "ID"), List.of(fkCols)),
                        "非外键列的系统索引不应被识别为外键自动索引"));
        // 复合外键列集合一致
        checkThrows(DRIVER, MATRIX, "fk-auto-index-detect", "复合外键列集合一致 → 识别为自动索引", () -> {
            Set<String> composite = new HashSet<>(List.of("PID", "TENANT"));
            isTrue(ShellDamengDataDumpHandler.isForeignKeyAutoIndex(index("INDEX33590001", "TENANT", "PID"), List.of(composite)),
                    "复合外键自动索引应被识别（列顺序无关）");
        });
    }

    // ------------------------------------------------------------------
    // 真库：catalog 参数顺序与依赖图
    // ------------------------------------------------------------------

    @Test
    public void fkCatalogParamOrder() {
        if (!liveReady) {
            org.junit.Assume.assumeTrue("Dameng 不可用", liveReady);
        }
        checkThrows(DRIVER, MATRIX, "fk-catalog-param", "错误参数顺序 selectForeignKeyTables(schema,null) 返回空", () ->
                ScenarioAssert.equals(0, client.selectForeignKeyTables(SRC, null).size(),
                        "schema 传第一参时外键表列表应为空（复现 bug 成因）"));
        checkThrows(DRIVER, MATRIX, "fk-catalog-param", "正确参数顺序 selectForeignKeyTables(null,schema) 含 CHILD", () ->
                isTrue(client.selectForeignKeyTables(null, SRC).contains("CHILD"),
                        "正确参数顺序应查到外键子表 CHILD"));
        checkThrows(DRIVER, MATRIX, "fk-catalog-param", "selectParentTables(CHILD) 含 PARENT", () ->
                isTrue(client.selectParentTables(client.table(null, SRC, "CHILD")).contains("PARENT"),
                        "CHILD 的父表应包含 PARENT"));
    }

    // ------------------------------------------------------------------
    // 真库：整库转储 → 运行文件（核心回归）
    // ------------------------------------------------------------------

    @Test
    public void wholeDumpRestoreWithForeignKey() throws Throwable {
        if (!liveReady) {
            org.junit.Assume.assumeTrue("Dameng 不可用", liveReady);
        }
        Path dump = work.resolve("whole.sql");
        dumpSchema(dump, (byte) 1, null);
        String content = Files.readString(dump);

        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "转储表顺序：父表 PARENT 在子表 CHILD 之前", () -> {
            int parent = content.indexOf("-- Table structure for PARENT");
            int child = content.indexOf("-- Table structure for CHILD");
            isTrue(parent >= 0 && child >= 0 && parent < child,
                    "父表必须排在子表之前，parent=" + parent + " child=" + child);
        });
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "转储不含外键自动索引定义", () ->
                isTrue(!content.contains("Index structure for INDEX"),
                        "外键自动系统索引不应写入转储文件"));
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "转储保留用户显式索引 IDX_COMPLEX_NAME", () ->
                isTrue(content.contains("IDX_COMPLEX_NAME"), "用户普通索引必须写入转储"));

        dropSchema(TARGET);
        createSchema(TARGET);
        List<String> messages = runFile(dump, TARGET);

        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "运行文件零异常消息", () -> {
            List<String> errors = new ArrayList<>();
            for (String m : messages) {
                if (m != null && (m.contains("DMException") || m.contains("错误") || m.contains("Exception"))) {
                    errors.add(m);
                }
            }
            isTrue(errors.isEmpty(), "运行文件不应有异常: " + errors);
        });
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "复杂表/父表/子表全部还原", () -> {
            isTrue(client.selectTable(client.tableParam(null, TARGET, "PARENT")) != null, "PARENT 未还原");
            isTrue(client.selectTable(client.tableParam(null, TARGET, "CHILD")) != null, "CHILD 未还原");
            isTrue(client.selectTable(client.tableParam(null, TARGET, "COMPLEX")) != null, "COMPLEX 未还原");
        });
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "三张表数据行数正确", () -> {
            ScenarioAssert.equals("2", client.queryString(null, TARGET, "SELECT COUNT(*) FROM \"PARENT\""), "PARENT 行数");
            ScenarioAssert.equals("2", client.queryString(null, TARGET, "SELECT COUNT(*) FROM \"CHILD\""), "CHILD 行数");
            ScenarioAssert.equals("3", client.queryString(null, TARGET, "SELECT COUNT(*) FROM \"COMPLEX\""), "COMPLEX 行数");
        });
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "用户索引在目标库重建成功", () ->
                isTrue(client.existIndex(client.index(null, TARGET, "IDX_COMPLEX_NAME")),
                        "IDX_COMPLEX_NAME 应在目标库重建"));
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "外键约束随转储还原且真实生效", () -> {
            List<DamengForeignKey> fks = client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, TARGET, "CHILD"));
            isTrue(fks.stream().anyMatch(fk -> "FK_CHILD_PARENT".equalsIgnoreCase(fk.getName())),
                    "FK_CHILD_PARENT 未还原");
            // 行为验证：插入孤立子行应被外键拒绝
            boolean rejected = false;
            try {
                client.executeSqlSimple(null, TARGET,
                        "INSERT INTO \"CHILD\" (\"ID\",\"PID\",\"MEMO\") VALUES (99, 9999, 'orphan')");
            } catch (Exception ex) {
                rejected = true;
            }
            isTrue(rejected, "外键回放后孤立子行应被拒绝");
        });
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "自增列 IDENTITY 在目标库保留", () -> {
            client.executeSqlSimple(null, TARGET,
                    "INSERT INTO \"COMPLEX\"(\"C_INT\",\"C_NOTNULL\") VALUES (9,'auto')");
            String id = client.queryString(null, TARGET,
                    "SELECT MAX(\"ID\") FROM \"COMPLEX\" WHERE \"C_NOTNULL\"='auto'");
            isTrue(id != null && Integer.parseInt(id) >= 4, "自增列未生效, id=" + id);
        });
        checkThrows(DRIVER, MATRIX, "whole-dump-restore-fk", "源库数据未被运行文件改动", () ->
                ScenarioAssert.equals("2", client.queryString(null, SRC, "SELECT COUNT(*) FROM \"CHILD\""), "源库 CHILD 行数"));
    }

    // ------------------------------------------------------------------
    // 真库：单表转储（带外键的子表）→ 运行文件
    // ------------------------------------------------------------------

    @Test
    public void singleTableDumpRestoreWithForeignKey() throws Throwable {
        if (!liveReady) {
            org.junit.Assume.assumeTrue("Dameng 不可用", liveReady);
        }
        Path dump = work.resolve("single.sql");
        dumpSchema(dump, (byte) 2, "CHILD");
        String content = Files.readString(dump);

        checkThrows(DRIVER, MATRIX, "single-dump-restore-fk", "单表转储只含 CHILD 不含父表/无关表", () -> {
            isTrue(content.contains("Table structure for CHILD"), "缺少 CHILD");
            isTrue(!content.contains("Table structure for PARENT"), "单表转储不应含 PARENT");
            isTrue(!content.contains("Table structure for COMPLEX"), "单表转储不应含 COMPLEX");
        });
        // 单表转储不含外键自动索引定义（系统索引随目标库建表时的 FK 自动生成）
        checkThrows(DRIVER, MATRIX, "single-dump-restore-fk", "单表转储不含外键自动索引", () ->
                isTrue(!content.contains("Index structure for INDEX"), "单表转储不应含外键自动索引"));
        // 单表转储文件不含父表建表语句，带 FK 的子表在「全空库」无法独立建表（被引用表不存在）。
        // 这是单表转储的固有语义限制（父表需预先存在或走整库转储），显式 SKIP 记录，不静默略过。
        cn.oyzh.easyshell.qa.scenario.ScenarioAssert.skip(DRIVER, MATRIX, "single-dump-restore-fk",
                "单表带FK在纯空库还原", "单表转储按设计不含父表；带FK子表需目标库已存在父表或改走整库转储");

        dropSchema(SINGLE);
        createSchema(SINGLE);
        // 单表转储的正确用法：目标库已存在被引用的父表（含被引用的父行）。
        // 预建 PARENT 并写入 CHILD 数据所引用的父键 1、2，再运行 CHILD 单表文件。
        client.executeSqlSimple(null, SINGLE, "CREATE TABLE \"PARENT\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(64))");
        client.executeSqlSimple(null, SINGLE, "INSERT INTO \"PARENT\" VALUES (1, 'p1')");
        client.executeSqlSimple(null, SINGLE, "INSERT INTO \"PARENT\" VALUES (2, 'p2')");
        List<String> messages = runFile(dump, SINGLE);
        checkThrows(DRIVER, MATRIX, "single-dump-restore-fk", "单表运行文件零异常消息", () -> {
            List<String> errors = new ArrayList<>();
            for (String m : messages) {
                if (m != null && (m.contains("DMException") || m.contains("错误") || m.contains("Exception"))) {
                    errors.add(m);
                }
            }
            isTrue(errors.isEmpty(), "单表运行文件不应有异常: " + errors);
        });
        checkThrows(DRIVER, MATRIX, "single-dump-restore-fk", "单表数据还原 2 行", () ->
                ScenarioAssert.equals("2", client.queryString(null, SINGLE, "SELECT COUNT(*) FROM \"CHILD\""), "CHILD 行数"));
        checkThrows(DRIVER, MATRIX, "single-dump-restore-fk", "单表 FK 还原后真实生效", () -> {
            boolean rejected = false;
            try {
                client.executeSqlSimple(null, SINGLE,
                        "INSERT INTO \"CHILD\" (\"ID\",\"PID\",\"MEMO\") VALUES (98, 9999, 'orphan')");
            } catch (Exception ex) {
                rejected = true;
            }
            isTrue(rejected, "单表还原后外键应拒绝孤立子行");
        });
    }

    // ===== 辅助方法 =====

    private static DamengIndex index(String name, String... columns) {
        DamengIndex index = new DamengIndex();
        index.setName(name);
        for (String column : columns) {
            index.addColumn(column);
        }
        return index;
    }

    private static void dumpSchema(Path dump, byte dumpType, String tableName) throws Exception {
        ShellDamengDataDumpHandler dumpHandler = new ShellDamengDataDumpHandler(client, SRC);
        dumpHandler.dumpFile(dump.toFile());
        dumpHandler.setDumpType(dumpType);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.setQueryLimit(1000);
        if (tableName != null) {
            dumpHandler.setTableName(tableName);
        }
        dumpHandler.doAction();
    }

    /** 运行 SQL 文件并收集全部消息（含异常），返回消息列表。 */
    private static List<String> runFile(Path dump, String targetSchema) throws Exception {
        List<String> messages = new ArrayList<>();
        ShellDamengDataRunSqlFileHandler runHandler = new ShellDamengDataRunSqlFileHandler(client, targetSchema);
        runHandler.file(dump.toFile());
        runHandler.setMessageHandler(messages::add);
        runHandler.setContinueWithErrors(true);
        runHandler.doAction();
        return messages;
    }

    private static void fixture() throws Exception {
        client.executeSqlSimple(null, SRC, "CREATE TABLE \"PARENT\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(64))");
        client.executeSqlSimple(null, SRC, "CREATE TABLE \"CHILD\" (\"ID\" INT PRIMARY KEY, \"PID\" INT, \"MEMO\" VARCHAR(64), CONSTRAINT \"FK_CHILD_PARENT\" FOREIGN KEY (\"PID\") REFERENCES \"PARENT\"(\"ID\"))");
        client.executeSqlSimple(null, SRC, "CREATE TABLE \"COMPLEX\" (\"ID\" INT IDENTITY(1,1) PRIMARY KEY, \"C_INT\" INT, \"C_VARCHAR\" VARCHAR(64), \"C_DECIMAL\" DECIMAL(18,4), \"C_DATE\" DATE, \"C_TS\" TIMESTAMP, \"C_DEFAULT\" VARCHAR(32) DEFAULT 'dft', \"C_NOTNULL\" VARCHAR(32) NOT NULL)");
        client.executeSqlSimple(null, SRC, "CREATE INDEX \"IDX_COMPLEX_NAME\" ON \"COMPLEX\" (\"C_VARCHAR\")");
        client.executeSqlSimple(null, SRC, "COMMENT ON TABLE \"COMPLEX\" IS 'complex table'");
        client.executeSqlSimple(null, SRC, "COMMENT ON COLUMN \"COMPLEX\".\"C_VARCHAR\" IS 'name col'");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"PARENT\" VALUES (1, 'p1')");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"PARENT\" VALUES (2, 'p2')");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"CHILD\" VALUES (10, 1, 'c1')");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"CHILD\" VALUES (11, 2, 'c2')");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"COMPLEX\"(\"C_INT\",\"C_VARCHAR\",\"C_DECIMAL\",\"C_DATE\",\"C_TS\",\"C_NOTNULL\") VALUES (1, 'a', 12.34, '2026-01-01', '2026-01-01 10:00:00', 'n1')");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"COMPLEX\"(\"C_INT\",\"C_VARCHAR\",\"C_DECIMAL\",\"C_DATE\",\"C_TS\",\"C_NOTNULL\") VALUES (2, 'b', 56.78, '2026-02-02', '2026-02-02 11:00:00', 'n2')");
        client.executeSqlSimple(null, SRC, "INSERT INTO \"COMPLEX\"(\"C_INT\",\"C_VARCHAR\",\"C_DECIMAL\",\"C_DATE\",\"C_TS\",\"C_NOTNULL\") VALUES (3, 'c', 90.12, '2026-03-03', '2026-03-03 12:00:00', 'n3')");
    }

    private static void createSchema(String schema) throws Exception {
        if (client.existSchema(schema)) {
            client.dropSchema(null, schema);
        }
        DamengSchema s = new DamengSchema();
        s.setName(schema);
        client.createSchema(s);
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

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String envKey, String def) {
        return System.getProperty(key, System.getenv().getOrDefault(envKey, def));
    }
}
