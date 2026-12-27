package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.object.H2Check;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/**
 * H2 检查约束回读测试（bug 登记：命名 CHECK 不显示）。
 *
 * <p>SCRIPT 把 CHECK 回显为 {@code ALTER TABLE ... ADD CONSTRAINT ... CHECK(...) NOCHECK}。
 * 旧版 {@code enrichColumnChecks} 把所有只引用单列的约束都回填到字段属性，
 * 显式命名的表级 CHECK（如 {@code CK_STATUS}）随即被 {@code checksExcludingColumns}
 * 从表设计页「检查」页签排除 —— 约束存在却不显示。</p>
 *
 * <p>修复只回填 H2 自动命名的列级 check（{@code CONSTRAINT_xxxx}），
 * 显式命名的 CHECK 保留在「检查」页签；同时不破坏既有列级 check 回读。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2CheckReadbackTest {

    private static final String SCHEMA = "SCRIPT_CK";

    private Path tempDir;
    private ShellH2Client client;

    @Before
    public void setUp() throws Throwable {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
        tempDir = Files.createTempDirectory("easyshell-h2-check-readback-");
        client = new ShellH2Client(this.connect(tempDir.resolve("db")));
        client.start(5);
        client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA " + SCHEMA);
    }

    @After
    public void tearDown() throws Throwable {
        try {
            if (client != null) {
                client.executeSqlSimple(null, client.schema(), "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
                client.close();
            }
        } finally {
            if (tempDir != null && Files.exists(tempDir)) {
                Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    /**
     * init.sql 风格：显式命名的单列/多列 CHECK 必须显示在「检查」页签，
     * 不能被回填到字段属性后从页签排除。
     */
    @Test
    public void namedChecksStayInCheckTab() {
        client.executeSqlSimple(null, SCHEMA, """
                CREATE TABLE SCRIPT_CK.CK_TAB (
                    ID BIGINT PRIMARY KEY,
                    STATUS VARCHAR(16) NOT NULL,
                    AMOUNT DECIMAL(12,2) NOT NULL,
                    CONSTRAINT CK_STATUS CHECK (STATUS IN ('NEW','ACTIVE','CLOSED')),
                    CONSTRAINT CK_AMOUNT CHECK (AMOUNT >= 0),
                    CONSTRAINT CK_MULTI CHECK (STATUS <> 'X' AND AMOUNT > 0)
                )
                """);
        String createSql = client.showCreate(SCHEMA, "CK_TAB");
        List<H2Column> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, "CK_TAB"));
        List<H2Check> visible = H2ColumnDefinitionParser.checksExcludingColumns(createSql, columns);

        Assert.assertEquals("显式命名的 CHECK 都应留在「检查」页签（含单列 CK_STATUS/CK_AMOUNT）："
                        + "\n可见=" + names(visible),
                3, visible.size());
        Assert.assertTrue("应含 CK_STATUS", hasName(visible, "CK_STATUS"));
        Assert.assertTrue("应含 CK_AMOUNT", hasName(visible, "CK_AMOUNT"));
        Assert.assertTrue("应含 CK_MULTI", hasName(visible, "CK_MULTI"));
        Assert.assertTrue("CK_STATUS 的 clause 不应为空",
                visible.stream().filter(c -> "CK_STATUS".equals(c.getName())).findFirst().orElseThrow()
                        .getClause().contains("STATUS"));

        // 显式命名 CHECK 不应回填到列属性（否则保存时会走字段 check 路径重复生成）。
        Assert.assertTrue("STATUS 列不应被显式命名 CHECK 回填 checkName",
                columns.stream().filter(c -> "STATUS".equals(c.getName())).findFirst().orElseThrow()
                        .getCheckName() == null);
    }

    /**
     * 列级 check（保存后 H2 自动命名为 CONSTRAINT_xxxx）仍回填到字段属性，
     * 且不在「检查」页签重复显示 —— 保持既有设计，避免回归。
     */
    @Test
    public void columnLevelCheckStillBackfillsToColumn() {
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE SCRIPT_CK.CK_COL (ID BIGINT PRIMARY KEY, AMOUNT INT)");
        client.executeSqlSimple(null, SCHEMA, "ALTER TABLE SCRIPT_CK.CK_COL ADD CHECK (AMOUNT >= 0)");

        String createSql = client.showCreate(SCHEMA, "CK_COL");
        List<H2Check> parsed = H2ColumnDefinitionParser.checks(createSql);
        Assert.assertEquals("应解析出 1 个 CHECK", 1, parsed.size());
        Assert.assertTrue("列级 check 回读应为 H2 自动名，实际=" + parsed.getFirst().getName(),
                parsed.getFirst().getName().matches("(?i)CONSTRAINT_[0-9A-F]+"));

        List<H2Column> columns = client.selectColumns(new DBColumnSelectParam(null, SCHEMA, "CK_COL"));
        H2Column amount = columns.stream().filter(c -> "AMOUNT".equals(c.getName())).findFirst().orElseThrow();
        Assert.assertNotNull("自动名列级 check 应回填到列 checkName", amount.getCheckName());
        Assert.assertNotNull("自动名列级 check 应回填到列 check", amount.getCheck());

        List<H2Check> visible = H2ColumnDefinitionParser.checksExcludingColumns(createSql, columns);
        Assert.assertTrue("列级 check 已显示在字段属性，不应在「检查」页签重复显示", visible.isEmpty());
    }

    private static boolean hasName(List<H2Check> checks, String name) {
        return checks.stream().anyMatch(c -> name.equalsIgnoreCase(c.getName()));
    }

    private static String names(List<H2Check> checks) {
        StringBuilder sb = new StringBuilder();
        for (H2Check check : checks) {
            sb.append(check.getName()).append(' ');
        }
        return sb.toString();
    }

    private ShellConnect connect(Path file) {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        return connect;
    }
}
