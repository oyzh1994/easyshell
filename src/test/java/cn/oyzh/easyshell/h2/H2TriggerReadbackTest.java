package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/**
 * H2 触发器回读测试。
 *
 * <p>覆盖 SCRIPT 回显为 {@code AS U&'...'} 的 Java 源码触发器（init.sql 风格）
 * 在表设计页/信息页必须可见（definition 非空），且应用生成的 SQL 主体触发器不受影响。</p>
 */
public class H2TriggerReadbackTest {

    private static final String SCHEMA = "SCRIPT_TRG";

    private Path tempDir;
    private ShellH2Client client;

    @Before
    public void setUp() throws Throwable {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
        tempDir = Files.createTempDirectory("easyshell-h2-trigger-readback-");
        client = new ShellH2Client(this.connect(tempDir.resolve("db")));
        client.start(5);
        client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA " + SCHEMA);
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + SCHEMA + ".TRG_TAB (ID BIGINT PRIMARY KEY)");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + SCHEMA + ".AUDIT (ID BIGINT PRIMARY KEY)");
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
     * init.sql 风格 Java 源码触发器（AS $$...$$ / prepareStatement）必须能被回读显示。
     */
    @Test
    public void javaSourceTriggerIsVisible() {
        String ddl = """
                CREATE TRIGGER SCRIPT_TRG.TRG_JAVA AFTER INSERT ON SCRIPT_TRG.TRG_TAB FOR EACH ROW AS $$
                    org.h2.api.Trigger create() {
                        return new org.h2.api.Trigger() {
                            public void init(java.sql.Connection conn, String schemaName, String triggerName,
                                             String tableName, boolean before, int type) {}
                            public void fire(java.sql.Connection conn, Object[] oldRow, Object[] newRow)
                                    throws java.sql.SQLException {
                                try (java.sql.PreparedStatement ps = conn.prepareStatement(
                                        "INSERT INTO SCRIPT_TRG.AUDIT (ID) VALUES (1)")) {
                                    ps.execute();
                                }
                            }
                            public void close() {}
                            public void remove() {}
                        };
                    }
                $$;
                """;
        client.executeSqlSimple(null, SCHEMA, ddl);

        List<cn.oyzh.easyshell.h2.object.H2Trigger> triggers =
                client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, "TRG_TAB"));
        Assert.assertEquals("应回读到 1 个触发器", 1, triggers.size());
        cn.oyzh.easyshell.h2.object.H2Trigger loaded = triggers.getFirst();
        Assert.assertFalse("Java 源码触发器的 definition 不得为空（否则表设计页过滤后不显示）："
                        + "\nDDL=" + loaded.getCreateDefinition()
                        + "\ndefinition=" + loaded.getDefinition(),
                loaded.isInvalid());
        Assert.assertTrue("definition 应包含可辨识的触发器体",
                loaded.getDefinition() != null && loaded.getDefinition().contains("AUDIT"));

        // 保存路径：回读的 Java 源码触发器不得被生成器二次包装成 statement.execute("...")。
        String recreated = loaded.toCreateSql("TRG_TAB");
        int asCount = countIgnoreCase(recreated, " AS ");
        Assert.assertEquals("AS 子句只能出现一次（不得二次包装）", 1, asCount);
        Assert.assertFalse("不得把 Java 源码再包进 statement.execute",
                recreated.contains("statement.execute"));
        Assert.assertTrue("应保留原始 Java 源码特征",
                recreated.contains("org.h2.api.Trigger"));
        // 归一化改表路径：生成语句仍为单层 CREATE TRIGGER。
        String normalized = loaded.normalizedDefinition("TRG_TAB", "TRG_TAB");
        Assert.assertEquals("归一化后 AS 子句只能出现一次", 1, countIgnoreCase(normalized, " AS "));
    }

    /**
     * 应用生成的 SQL 主体触发器回读仍为纯 SQL 主体，不得被误判为 Java 源码。
     */
    @Test
    public void sqlBodyTriggerStillReadbackAsSql() {
        cn.oyzh.easyshell.h2.object.H2Trigger trigger =
                new cn.oyzh.easyshell.h2.object.H2Trigger("TRG_SQL");
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("INSERT INTO SCRIPT_TRG.AUDIT (ID) VALUES (9);");
        client.executeSqlSimple(null, SCHEMA, trigger.toCreateSql("TRG_TAB"));

        cn.oyzh.easyshell.h2.object.H2Trigger loaded =
                client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, "TRG_TAB")).getFirst();
        Assert.assertEquals("SQL 主体触发器回读应为纯 SQL，不得带 Java 源码特征",
                "INSERT INTO SCRIPT_TRG.AUDIT (ID) VALUES (9);", loaded.getDefinition());
        Assert.assertFalse("SQL 主体不应被识别为 Java 源码",
                cn.oyzh.easyshell.h2.object.H2Trigger.isJavaSource(loaded.getDefinition()));
    }

    private static int countIgnoreCase(String value, String token) {
        int count = 0;
        String lower = value.toLowerCase();
        String needle = token.toLowerCase();
        int index = 0;
        while ((index = lower.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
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
