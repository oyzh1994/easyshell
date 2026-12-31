package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

/**
 * Derby 触发器回读测试：从 SYS.SYSTRIGGERS 重建完整 DDL、保留 REFERENCING/WHEN，
 * 并且回读后再次生成 DDL 不丢 NO CASCADE。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyTriggerReadbackTest {

    private static final String SCHEMA = "TRG_READ";

    private static Path tempDir;
    private static Path databaseDir;
    private static ShellDerbyClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        tempDir = Files.createTempDirectory("easyshell-derby-trigger-readback-");
        databaseDir = tempDir.resolve("db");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-trigger-readback");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(databaseDir.toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(10);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        client = new ShellDerbyClient(connect);
        client.start(10000);
        client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA " + SCHEMA);
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + SCHEMA + ".TRG_TAB (ID BIGINT NOT NULL PRIMARY KEY, NAME VARCHAR(20))");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + SCHEMA + ".AUDIT (ID BIGINT)");
    }

    @AfterClass
    public static void tearDown() throws Throwable {
        try {
            if (client != null) {
                client.close();
            }
        } finally {
            if (tempDir != null && Files.exists(tempDir)) {
                Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    @Test
    public void afterTriggerReadbackAndRecreate() throws Throwable {
        DerbyTrigger trigger = new DerbyTrigger("TRG_SQL");
        trigger.setSchema(SCHEMA);
        trigger.setPolicy("AFTER INSERT");
        trigger.setReferencingClause("REFERENCING NEW AS N");
        trigger.setDefinition("INSERT INTO " + SCHEMA + ".AUDIT (ID) VALUES (N.ID)");
        client.executeSqlSimple(null, SCHEMA, trigger.toCreateSql("TRG_TAB"));

        List<DerbyTrigger> triggers = client.selectTriggers(
                DBTriggerSelectParam.of(null, SCHEMA, "TRG_TAB"));
        DerbyTrigger loaded = triggers.stream()
                .filter(item -> "TRG_SQL".equalsIgnoreCase(item.getName()))
                .findFirst().orElse(null);
        Assert.assertNotNull("应回读到 AFTER INSERT 触发器", loaded);
        Assert.assertEquals("AFTER INSERT", loaded.getPolicy());
        Assert.assertEquals("REFERENCING NEW AS N", loaded.getReferencingClause());
        Assert.assertTrue("definition 应包含动作主体：" + loaded.getDefinition(),
                loaded.getDefinition() != null && loaded.getDefinition().contains("AUDIT"));
        Assert.assertNotNull("createDefinition 应保留完整 CREATE TRIGGER", loaded.getCreateDefinition());
        Assert.assertFalse(loaded.isInvalid());

        String recreated = loaded.toCreateSql("TRG_TAB");
        Assert.assertTrue(recreated, recreated.contains(
                "CREATE TRIGGER \"TRG_READ\".\"TRG_SQL\" AFTER INSERT ON \"TRG_READ\".\"TRG_TAB\""));
        Assert.assertTrue(recreated, recreated.contains("REFERENCING NEW AS N FOR EACH ROW"));
        Assert.assertFalse("动作主体不应再嵌套 CREATE TRIGGER", recreated.contains("CREATE TRIGGER \"TRG_READ\".\"TRG_SQL\" AFTER INSERT ON \"TRG_READ\".\"TRG_TAB\" CREATE"));
        Assert.assertEquals("FOR EACH ROW 只能出现一次", 1,
                countIgnoreCase(recreated, "FOR EACH ROW"));

        // 真实执行验证：插入数据应触发审计写入
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO " + SCHEMA + ".TRG_TAB (ID, NAME) VALUES (1, 'a')");
        try (DBRawQueryResults results = client.executeSqlRaw(null,
                "SELECT COUNT(*) FROM " + SCHEMA + ".AUDIT");
             java.sql.ResultSet resultSet = results.getResultSets().getFirst()) {
            Assert.assertTrue(resultSet.next());
            Assert.assertTrue("插入后触发器应写入 AUDIT", resultSet.getLong(1) >= 1);
        }
    }

    @Test
    public void beforeTriggerKeepsNoCascade() throws Throwable {
        // Derby 的 BEFORE 触发器动作只能是 SIGNAL 或存储过程调用，不支持直接 DML
        client.executeSqlSimple(null, SCHEMA, "CREATE PROCEDURE " + SCHEMA + ".BEF_NOP() "
                + "PARAMETER STYLE JAVA LANGUAGE JAVA NO SQL EXTERNAL NAME 'java.lang.System.gc'");
        String ddl = "CREATE TRIGGER " + SCHEMA + ".TRG_BEFORE NO CASCADE BEFORE DELETE ON "
                + SCHEMA + ".TRG_TAB REFERENCING OLD AS O FOR EACH ROW CALL " + SCHEMA + ".BEF_NOP()";
        client.executeSqlSimple(null, SCHEMA, ddl);

        List<DerbyTrigger> triggers = client.selectTriggers(
                DBTriggerSelectParam.of(null, SCHEMA, "TRG_TAB"));
        DerbyTrigger loaded = triggers.stream()
                .filter(item -> "TRG_BEFORE".equalsIgnoreCase(item.getName()))
                .findFirst().orElse(null);
        Assert.assertNotNull("应回读到 BEFORE DELETE 触发器", loaded);
        Assert.assertEquals("BEFORE DELETE", loaded.getPolicy());
        Assert.assertEquals("REFERENCING OLD AS O", loaded.getReferencingClause());

        String recreated = loaded.toCreateSql("TRG_TAB");
        Assert.assertTrue("BEFORE 触发器必须重建为 NO CASCADE BEFORE：" + recreated,
                recreated.toUpperCase().contains("NO CASCADE BEFORE DELETE"));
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
}
