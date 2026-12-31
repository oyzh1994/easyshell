package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.driver.DbDriverSupport;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Derby 改表时触发器依赖重建回归测试。
 *
 * <p>Derby 会拒绝在存在触发器的表上执行 RENAME COLUMN/RENAME TABLE
 * （即使触发器并未引用被改名的字段），改表前必须快照并删除触发器，
 * 改名后再按新表名/新列名重建，保证触发器继续生效。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyTableAlertTriggerTest {

    private static final String SCHEMA = "TRG_SCHEMA";

    private static Path tempDir;
    private static ShellDerbyClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        DbDriverSupport.initializeDriverContext();
        tempDir = Files.createTempDirectory("easyshell-derby-alert-trigger-");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-alert-trigger");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(tempDir.resolve("alert-trigger").toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(10);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        client = new ShellDerbyClient(connect);
        client.start(10000);
        client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA " + SCHEMA);
    }

    @AfterClass
    public static void tearDown() throws Throwable {
        try {
            if (client != null) {
                client.close();
            }
        } finally {
            if (tempDir != null && Files.exists(tempDir)) {
                Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
    }

    private static void exec(String sql) {
        client.executeSqlSimple(null, SCHEMA, sql);
    }

    @Test
    public void renameColumnRecreatesTriggers() {
        String tableName = "OBJECT_TEST";
        exec("CREATE TABLE " + SCHEMA + "." + tableName
                + " (ID INT PRIMARY KEY, AA VARCHAR(20), BB INT)");
        exec("CREATE TABLE " + SCHEMA + ".AUDIT (ID INT, VAL VARCHAR(20))");
        exec("CREATE TRIGGER " + SCHEMA + ".TRG_OBJECT_TEST_INSERT AFTER INSERT ON "
                + SCHEMA + "." + tableName + " REFERENCING NEW AS N FOR EACH ROW"
                + " INSERT INTO " + SCHEMA + ".AUDIT(ID, VAL) VALUES (1, N.AA)");
        // 不引用被改名字段的触发器，同样会阻止 RENAME COLUMN
        exec("CREATE TRIGGER " + SCHEMA + ".TRG_OBJECT_TEST_DELETE AFTER DELETE ON "
                + SCHEMA + "." + tableName + " FOR EACH ROW"
                + " INSERT INTO " + SCHEMA + ".AUDIT(ID, VAL) VALUES (2, 'deleted')");

        DBColumns<DerbyColumn> columns = new DBColumns<>(
                client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)));
        DerbyColumn column = columns.column("AA");
        assertNotNull(column);
        column.setName("AA11");

        DerbyTable source = new DerbyTable(tableName);
        source.setSchema(SCHEMA);
        source.setOriginalName(tableName);
        DBTableAlertParam<DerbyTable> param = new DBTableAlertParam<>(source);
        param.setTable(source);
        param.setTableName(tableName);
        param.setColumns(columns);
        param.setTriggers(DBTriggers.of(client.selectTriggers(
                DBTriggerSelectParam.of(null, SCHEMA, tableName))));
        client.alertTable(param);

        // 字段已改名
        DBColumns<DerbyColumn> after = new DBColumns<>(
                client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)));
        assertNotNull(after.column("AA11"));
        assertNull(after.column("AA"));

        // 触发器仍存在且定义已使用新列名
        List<DerbyTrigger> triggers = client.selectTriggers(
                DBTriggerSelectParam.of(null, SCHEMA, tableName));
        assertEquals(2, triggers.size());
        DerbyTrigger insertTrigger = triggers.stream()
                .filter(item -> "TRG_OBJECT_TEST_INSERT".equalsIgnoreCase(item.getName()))
                .findFirst().orElse(null);
        assertNotNull(insertTrigger);
        assertNotNull(insertTrigger.getDefinition());
        assertTrue(insertTrigger.getDefinition(),
                insertTrigger.getDefinition().toUpperCase(Locale.ROOT).contains("AA11"));

        // 重建后的触发器继续生效
        exec("INSERT INTO " + SCHEMA + "." + tableName + " (ID, AA11, BB) VALUES (1, 'hello', 2)");
        assertEquals("hello", client.queryString(null, SCHEMA,
                "SELECT VAL FROM " + SCHEMA + ".AUDIT WHERE ID = 1"));
        exec("DELETE FROM " + SCHEMA + "." + tableName + " WHERE ID = 1");
        assertEquals("deleted", client.queryString(null, SCHEMA,
                "SELECT VAL FROM " + SCHEMA + ".AUDIT WHERE ID = 2"));
    }
}
