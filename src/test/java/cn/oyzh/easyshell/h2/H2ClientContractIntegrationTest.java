package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.column.H2Column;
import cn.oyzh.easyshell.h2.index.H2Index;
import cn.oyzh.easyshell.h2.sequence.H2Sequence;
import cn.oyzh.easyshell.h2.table.H2Table;
import cn.oyzh.easyshell.h2.trigger.H2Trigger;
import cn.oyzh.easyshell.h2.view.H2View;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBIndexBase;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBTriggerBase;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * H2 客户端契约集成测试。
 *
 * <p>H2 是单库、模式级方言：{@code database} 恒为空，模式名承载作用域。
 * 覆盖表/视图/索引/触发器/序列生命周期、外键父表模板、批量插入四参，
 * 以及本轮上提到 {@code DBClient} 的通用实现。</p>
 */
public class H2ClientContractIntegrationTest {

    private static final String SCHEMA = "CONTRACT";

    private static Path tempDir;
    private static ShellH2Client client;

    @BeforeClass
    public static void setUp() throws Throwable {
        ShellJdbcDriverContextHolder.initialize();
        tempDir = Files.createTempDirectory("easyshell-h2-contract-");
        client = openClient(tempDir.resolve("contract-db"));
        client.executeSqlSimple("CREATE SCHEMA " + SCHEMA);
    }

    @AfterClass
    public static void tearDown() throws Throwable {
        try {
            if (client != null) {
                client.executeSqlSimple("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
                client.close();
            }
        } catch (Exception ignored) {
        } finally {
            if (tempDir != null && Files.exists(tempDir)) {
                Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
            }
        }
    }

    /**
     * 表创建/查询/重命名/克隆/删除，及数量统计。
     */
    @Test
    public void tableLifecycle() {
        String tableName = "CONTRACT_TABLE";
        client.createTable(table(tableName, "ID", "NAME"));

        assertNotNull(client.selectTable(SCHEMA, null, tableName));
        assertTrue(client.selectTablesSimple(null, SCHEMA).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).isEmpty());

        String ddl = client.showCreateTable(null, SCHEMA, tableName);
        assertTrue(ddl, ddl.toUpperCase().contains("CREATE TABLE"));

        client.renameTable(null, SCHEMA, tableName, "CONTRACT_TABLE_RENAMED");
        assertNotNull(client.selectTable(SCHEMA, null, "CONTRACT_TABLE_RENAMED"));

        String cloneName = client.cloneTable(null, SCHEMA, "CONTRACT_TABLE_RENAMED", "CONTRACT_TABLE_CLONE", false);
        assertNotNull(cloneName);
        assertNotNull(client.selectTable(SCHEMA, null, cloneName));

        assertTrue(client.tableSize(null, SCHEMA) >= 1);
        client.dropTable(null, SCHEMA, cloneName);
        client.dropTable(null, SCHEMA, "CONTRACT_TABLE_RENAMED");
    }

    /**
     * 视图创建/查询/列/删除。
     */
    @Test
    public void viewLifecycle() {
        String tableName = "CONTRACT_VIEW_BASE";
        client.createTable(table(tableName, "ID", "NAME"));

        H2View view = new H2View("CONTRACT_VIEW");
        view.setDbName(SCHEMA);
        view.setDefinition("SELECT ID, NAME FROM " + SCHEMA + "." + tableName);
        DBViewCreateParam<H2View> param = new DBViewCreateParam<>(view);
        client.createView(param);

        assertNotNull(client.selectView(new DBViewSelectParam(null, SCHEMA, "CONTRACT_VIEW")));
        assertTrue(client.existView(null, SCHEMA, "CONTRACT_VIEW"));
        assertFalse(client.viewColumns(new DBColumnSelectParam(null, SCHEMA, "CONTRACT_VIEW")).isEmpty());
        assertTrue(client.viewSize(null, SCHEMA) >= 1);
        String ddl = client.showCreateView(null, SCHEMA, "CONTRACT_VIEW");
        assertTrue(ddl, ddl.toUpperCase().contains("VIEW"));

        client.dropView(client.selectView(new DBViewSelectParam(null, SCHEMA, "CONTRACT_VIEW")));
        assertFalse(client.existView(null, SCHEMA, "CONTRACT_VIEW"));
        client.dropTable(null, SCHEMA, tableName);
    }

    /**
     * 索引与触发器：验证 DBClient 的 {@code dropIndex} / {@code existTrigger} 模板。
     */
    @Test
    public void indexAndTrigger() {
        String tableName = "CONTRACT_INDEX_BASE";
        client.createTable(table(tableName, "ID", "NAME"));

        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE INDEX " + SCHEMA + ".IDX_CONTRACT_NAME ON " + SCHEMA + "." + tableName + " (NAME)"));
        assertTrue(client.existIndex(null, SCHEMA, "IDX_CONTRACT_NAME"));
        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, "IDX_CONTRACT_NAME");
        assertFalse(client.selectIndexes(indexParam).isEmpty());
        assertNotNull(client.selectIndexDefinition(null, SCHEMA, "IDX_CONTRACT_NAME"));

        H2Trigger trigger = new H2Trigger("TRG_CONTRACT");
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition("SELECT 1;");
        client.executeSqlSimple(null, SCHEMA, trigger.toCreateSql(tableName));
        assertTrue(client.existTrigger(null, SCHEMA, "TRG_CONTRACT"));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, tableName)).isEmpty());
        String triggerDdl = client.showCreateTrigger(null, SCHEMA, "TRG_CONTRACT");
        assertTrue(triggerDdl, triggerDdl.toUpperCase().contains("TRIGGER"));
        { DBTrigger t = new DBTriggerBase(); t.setDbName(null); t.setSchema(SCHEMA); t.setName("TRG_CONTRACT"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(null, SCHEMA, "TRG_CONTRACT"));

        // H2 的 DROP INDEX 只接受模式限定的索引名，不能带 ON 表名
        { DBIndex t = new DBIndexBase(); t.setDbName(null); t.setSchema(SCHEMA); t.setName("IDX_CONTRACT_NAME"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(null, SCHEMA, "IDX_CONTRACT_NAME"));
        client.dropTable(null, SCHEMA, tableName);
    }

    /**
     * 外键父表（DBClient 模板）与索引对象回查。
     */
    @Test
    public void foreignKeyParentTables() {
        String parent = "CONTRACT_PARENT";
        String child = "CONTRACT_CHILD";
        client.createTable(table(parent, "ID", "NAME"));
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + SCHEMA + "." + child + " ("
                + "ID INTEGER PRIMARY KEY,"
                + "PARENT_ID INTEGER,"
                + "CONSTRAINT FK_CONTRACT_PARENT FOREIGN KEY (PARENT_ID) REFERENCES "
                + SCHEMA + "." + parent + " (ID))");

        List<String> parents = client.selectParentTables(null, SCHEMA, child);
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, child)).isEmpty());

        client.dropTable(null, SCHEMA, child);
        client.dropTable(null, SCHEMA, parent);
    }

    /**
     * 序列创建/查询/重命名/删除。
     */
    @Test
    public void sequenceLifecycle() throws Exception {
        H2Sequence sequence = new H2Sequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("SEQ_CONTRACT");
        sequence.setCurrentVal(BigInteger.valueOf(10));
        sequence.setIncrementBy(BigInteger.ONE);
        DBSequenceCreateParam<H2Sequence> createParam = new DBSequenceCreateParam<>(null, SCHEMA);
        createParam.setSequence(sequence);
        client.createSequence(createParam);

        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT")));
        assertTrue(client.sequenceSize(null, SCHEMA) >= 1);
        assertFalse(client.selectSequences(new DBSequenceSelectParam(null, SCHEMA, null)).isEmpty());

        client.renameSequence(null, SCHEMA, "SEQ_CONTRACT", "SEQ_CONTRACT_RENAMED");
        H2Sequence renamed = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT_RENAMED"));
        assertNotNull(renamed);

        client.dropSequence(renamed);
        assertTrue(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT_RENAMED")) == null);
    }

    /**
     * 批量插入四参入口。
     */
    @Test
    public void batchInsert() {
        String tableName = "CONTRACT_BATCH";
        client.createTable(table(tableName, "ID", "NAME"));
        int result = client.insertBatch(null, SCHEMA, List.of(
                "INSERT INTO " + SCHEMA + "." + tableName + " (ID, NAME) VALUES (1, 'a')",
                "INSERT INTO " + SCHEMA + "." + tableName + " (ID, NAME) VALUES (2, 'b')"), false);
        assertTrue("insertBatch result=" + result, result >= 2);
        String count = client.queryString(null, SCHEMA, "SELECT COUNT(*) FROM " + SCHEMA + "." + tableName);
        assertTrue(count, "2".equals(count));
        client.dropTable(null, SCHEMA, tableName);
    }

    private static DBTableCreateParam<H2Table> table(String tableName, String... columnNames) {
        H2Table table = new H2Table(tableName);
        table.setDbName(SCHEMA);
        List<H2Column> columns = new ArrayList<>();
        for (String columnName : columnNames) {
            H2Column column = new H2Column(columnName);
            if ("ID".equals(columnName)) {
                column.setType("INTEGER");
                column.setNullable(false);
                column.setPrimaryKey(true);
            } else {
                column.setType("VARCHAR");
                column.setSize(100);
            }
            columns.add(column);
        }
        DBTableCreateParam<H2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(columns));
        return param;
    }

    private static ShellH2Client openClient(Path file) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client shellClient = new ShellH2Client(connect);
        shellClient.start(5);
        return shellClient;
    }

    /**
     * 单个测试类运行时不经过应用启动流程，需手动初始化 JDBC Provider。
     */
    private static final class ShellJdbcDriverContextHolder {

        private static void initialize() {
            try {
                Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
            } catch (ClassNotFoundException ignored) {
            }
        }
    }
}
