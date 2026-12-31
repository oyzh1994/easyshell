package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.derby.object.DerbyView;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.derby.ShellDerbyExecuteResult;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * docker/derby/init.sql 初始化脚本回归测试：脚本必须能在空库完整执行，
 * 并创建外键、索引、触发器、视图、序列、例程及对应样例数据。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyInitScriptTest {

    private static final String SCHEMA = "APP";

    private static Path tempDir;
    private static ShellDerbyClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        tempDir = Files.createTempDirectory("easyshell-derby-init-script-");
        Path dir = tempDir.resolve("db");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-init-script");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(dir.toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(10);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        client = new ShellDerbyClient(connect);
        client.start(10000);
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
    public void executeInitScriptAndVerifyObjects() throws Exception {
        Path script = Path.of("docker", "derby", "init.sql");
        Assert.assertTrue("缺少 Derby init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script);
        DBQueryResults<ShellDerbyExecuteResult> results = client.executeSql(null, SCHEMA, sql);
        Assert.assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        for (ShellDerbyExecuteResult result : results.getResults()) {
            Assert.assertTrue(result.getContent() + " -> " + result.getMsg(), result.isSuccess());
        }

        // 基础表与数据
        List<String> tables = client.selectTables(new DBTableSelectParam(null, SCHEMA))
                .stream().map(DerbyTable::getName).map(name -> name.toUpperCase(Locale.ROOT)).toList();
        Assert.assertTrue(tables.toString(), tables.contains("OBJECT_TEST"));
        Assert.assertTrue(tables.toString(), tables.contains("TRIGGER_TARGET"));
        Assert.assertTrue(tables.toString(), tables.contains("COMPLEX_TYPES"));
        Assert.assertEquals("4", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM OBJECT_TEST"));
        Assert.assertEquals("2", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM TRIGGER_TARGET"));
        Assert.assertEquals("3", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM COMPLEX_TYPES"));

        // 外键（Derby 限制每表最多一条自引用外键）
        List<DerbyForeignKey> foreignKeys = client.selectForeignKeys(
                new DBForeignKeySelectParam(null, SCHEMA, "OBJECT_TEST"));
        Assert.assertTrue("应存在 OBJECT_TEST 自引用外键: " + foreignKeys.stream()
                        .map(fk -> fk.getName() + ":" + fk.getColumns() + "->" + fk.getReferencedTable()
                                + fk.getReferencedColumns()).toList(),
                foreignKeys.stream().anyMatch(fk -> "FK_OBJECT_TEST_PARENT".equalsIgnoreCase(fk.getName())
                        && fk.getColumns().stream().anyMatch("PARENT_CODE"::equalsIgnoreCase)
                        && "OBJECT_TEST".equalsIgnoreCase(fk.getReferencedTable())
                        && fk.getReferencedColumns().stream().anyMatch("CODE"::equalsIgnoreCase)));

        // 显式索引
        List<String> indexes = client.selectIndexes(new DBIndexSelectParam(null, SCHEMA, null))
                .stream().map(DerbyIndex::getName).map(name -> name.toUpperCase(Locale.ROOT)).toList();
        Assert.assertTrue(indexes.toString(), indexes.contains("IDX_OBJECT_TEST_NAME"));
        Assert.assertTrue(indexes.toString(), indexes.contains("IDX_OBJECT_TEST_OWNER_CODE"));
        Assert.assertTrue(indexes.toString(), indexes.contains("IDX_TRIGGER_TARGET_REF_ID"));
        Assert.assertTrue(indexes.toString(), indexes.contains("IDX_COMPLEX_TYPES_VARCHAR"));

        // 触发器（AFTER INSERT 与 NO CASCADE BEFORE UPDATE）
        List<DerbyTrigger> triggers = client.selectTriggers(
                DBTriggerSelectParam.of(null, SCHEMA, "OBJECT_TEST"));
        Assert.assertEquals(triggers.toString(), 2, triggers.size());
        Assert.assertTrue(triggers.stream().anyMatch(t -> "TRG_OBJECT_TEST_INSERT".equalsIgnoreCase(t.getName())
                && "AFTER INSERT".equalsIgnoreCase(t.getPolicy())));
        Assert.assertTrue(triggers.stream().anyMatch(t -> "TRG_OBJECT_TEST_UPDATE".equalsIgnoreCase(t.getName())
                && "BEFORE UPDATE".equalsIgnoreCase(t.getPolicy())));

        // 视图、序列、例程
        List<String> views = client.selectViews(new DBViewSelectParam(null, SCHEMA, null))
                .stream().map(DerbyView::getName).map(name -> name.toUpperCase(Locale.ROOT)).toList();
        Assert.assertTrue(views.toString(), views.contains("V_OBJECT_TEST"));
        Assert.assertTrue(views.toString(), views.contains("V_TRIGGER_TARGET"));
        Assert.assertTrue(views.toString(), views.contains("V_COMPLEX_TYPES"));
        List<String> sequences = client.selectSequences(new DBSequenceSelectParam(null, SCHEMA, null))
                .stream().map(DerbySequence::getName).map(name -> name.toUpperCase(Locale.ROOT)).toList();
        Assert.assertTrue(sequences.toString(), sequences.contains("SEQ_OBJECT"));
        Assert.assertTrue(sequences.toString(), sequences.contains("SEQ_AUDIT"));
        Assert.assertNotNull(client.selectFunction(
                new cn.oyzh.fx.db.param.DBFunctionSelectParam(null, SCHEMA, "FN_ADD")));
        Assert.assertNotNull(client.selectFunction(
                new cn.oyzh.fx.db.param.DBFunctionSelectParam(null, SCHEMA, "FN_LABEL")));
        Assert.assertNotNull(client.selectProcedure(
                new cn.oyzh.fx.db.param.DBProcedureSelectParam(null, SCHEMA, "SP_NOOP")));
        Assert.assertNotNull(client.selectProcedure(
                new cn.oyzh.fx.db.param.DBProcedureSelectParam(null, SCHEMA, "SP_RESET_STATUS")));

        // 例程与触发器动作可执行性：插入/更新触发 CALL 过程，函数、序列可取值
        client.executeSqlSimple(null, SCHEMA,
                "INSERT INTO OBJECT_TEST (CODE, NAME, PARENT_CODE, STATUS, AMOUNT) VALUES ('CHILD-3', 'child three', 'ROOT-1', 'NEW', 1.00)");
        client.executeSqlSimple(null, SCHEMA, "UPDATE OBJECT_TEST SET NAME = 'root one' WHERE CODE = 'ROOT-1'");
        Assert.assertEquals("5", client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM OBJECT_TEST"));
        Assert.assertEquals("5", client.queryString(null, SCHEMA, "SELECT FN_ADD(2, 3) FROM SYSIBM.SYSDUMMY1"));
        Assert.assertEquals("10", client.queryString(null, SCHEMA, "SELECT FN_LABEL(16) FROM SYSIBM.SYSDUMMY1"));
        Assert.assertEquals("1", client.queryString(null, SCHEMA, "SELECT NEXT VALUE FOR SEQ_OBJECT FROM SYSIBM.SYSDUMMY1"));
        Assert.assertEquals("第一行：中文-😀", client.queryString(null, SCHEMA,
                "SELECT C_UPPER FROM COMPLEX_TYPES WHERE C_INT = 123456"));
    }
}
