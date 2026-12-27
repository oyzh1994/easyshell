package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.object.H2Check;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * H2 客户端契约集成测试。
 *
 * <p>H2 是单库、模式级方言：{@code database} 恒为空，模式名承载作用域。
 * 覆盖表/视图/索引/触发器/序列生命周期、外键父表模板、批量插入四参，
 * 以及本轮上提到 {@code DBClient} 的通用实现。</p>
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class H2ClientContractIntegrationTest {

    private static final String SCHEMA = "CONTRACT";

    private static Path tempDir;
    private static ShellH2Client client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        ShellJdbcDriverContextHolder.initialize();
        tempDir = Files.createTempDirectory("easyshell-h2-contract-");
        try {
            client = openClient(tempDir.resolve("contract-db"));
        } catch (Throwable ex) {
            // 缺少 H2 驱动包或 JavaFX 运行环境时跳过，避免把环境缺失算作断言失败
            Assume.assumeNoException("H2 client is not available", ex);
        }
        client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA " + SCHEMA);
    }

    /**
     * 清理测试环境
     *
     * @throws Throwable 异常
     */
    @AfterClass
    public static void tearDown() throws Throwable {
        try {
            if (client != null) {
                client.executeSqlSimple(null, client.schema(), "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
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

        assertNotNull(client.selectTable(client.tableParam(SCHEMA, null, tableName)));
        assertTrue(client.selectTablesSimple(null, SCHEMA).stream()
                .anyMatch(item -> tableName.equalsIgnoreCase(item.getName())));
        assertFalse(client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)).isEmpty());

        String ddl = client.showCreateTable(client.table(null, SCHEMA, tableName));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));

        client.renameTable(new DBRenameParam(null, SCHEMA, tableName, "CONTRACT_TABLE_RENAMED"));
        assertNotNull(client.selectTable(client.tableParam(SCHEMA, null, "CONTRACT_TABLE_RENAMED")));

        String cloneName = client.cloneTable(new DBCloneParam(null, SCHEMA, "CONTRACT_TABLE_RENAMED", "CONTRACT_TABLE_CLONE", false));
        assertNotNull(cloneName);
        assertNotNull(client.selectTable(client.tableParam(SCHEMA, null, cloneName)));

        assertTrue(client.tableSize(null, SCHEMA) >= 1);
        client.dropTable(client.table(null, SCHEMA, cloneName));
        client.dropTable(client.table(null, SCHEMA, "CONTRACT_TABLE_RENAMED"));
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
        assertTrue(client.existView(client.view(null, SCHEMA, "CONTRACT_VIEW")));
        assertFalse(client.viewColumns(new DBColumnSelectParam(null, SCHEMA, "CONTRACT_VIEW")).isEmpty());
        assertTrue(client.viewSize(null, SCHEMA) >= 1);
        String ddl = client.showCreateView(client.view(null, SCHEMA, "CONTRACT_VIEW"));
        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("VIEW"));

        client.dropView(client.selectView(new DBViewSelectParam(null, SCHEMA, "CONTRACT_VIEW")));
        assertFalse(client.existView(client.view(null, SCHEMA, "CONTRACT_VIEW")));
        client.dropTable(client.table(null, SCHEMA, tableName));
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
        assertTrue(client.existIndex(client.index(null, SCHEMA, "IDX_CONTRACT_NAME")));
        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, "IDX_CONTRACT_NAME");
        assertFalse(client.selectIndexes(indexParam).isEmpty());
        assertNotNull(client.selectIndexDefinition(client.index(null, SCHEMA, "IDX_CONTRACT_NAME")));

        H2Trigger trigger = new H2Trigger("TRG_CONTRACT");
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition("SELECT 1;");
        client.executeSqlSimple(null, SCHEMA, trigger.toCreateSql(tableName));
        assertTrue(client.existTrigger(client.trigger(null, SCHEMA, "TRG_CONTRACT")));
        assertFalse(client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, tableName)).isEmpty());
        String triggerDdl = client.showCreateTrigger(client.trigger(null, SCHEMA, "TRG_CONTRACT"));
        assertTrue(triggerDdl, triggerDdl.toUpperCase(Locale.ROOT).contains("TRIGGER"));
        { DBTrigger t = new DBTriggerBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName("TRG_CONTRACT"); t.setTableName(tableName); client.dropTrigger(t); }
        assertFalse(client.existTrigger(client.trigger(null, SCHEMA, "TRG_CONTRACT")));

        // H2 的 DROP INDEX 只接受模式限定的索引名，不能带 ON 表名
        { DBIndex t = new DBIndexBase(client.getDialect()); t.setDbName(null); t.setSchema(SCHEMA); t.setName("IDX_CONTRACT_NAME"); t.setTableName(tableName); client.dropIndex(t); }
        assertFalse(client.existIndex(client.index(null, SCHEMA, "IDX_CONTRACT_NAME")));
        client.dropTable(client.table(null, SCHEMA, tableName));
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

        List<String> parents = client.selectParentTables(client.table(null, SCHEMA, child));
        assertTrue(parents.toString(), parents.stream().anyMatch(item -> item.equalsIgnoreCase(parent)));
        assertFalse(client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, child)).isEmpty());

        client.dropTable(client.table(null, SCHEMA, child));
        client.dropTable(client.table(null, SCHEMA, parent));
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

        client.renameSequence(new DBRenameParam(null, SCHEMA, "SEQ_CONTRACT", "SEQ_CONTRACT_RENAMED"));
        H2Sequence renamed = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT_RENAMED"));
        assertNotNull(renamed);

        client.dropSequence(renamed);
        assertTrue(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_CONTRACT_RENAMED")) == null);
    }

    /**
     * 序列重启：{@code RESTART WITH} 的取值即下一次 nextval 返回值。
     */
    @Test
    public void restartSequenceResetsNextValue() throws Exception {
        H2Sequence sequence = new H2Sequence();
        sequence.setSchema(SCHEMA);
        sequence.setName("SEQ_RESTART");
        sequence.setCurrentVal(BigInteger.valueOf(5));
        sequence.setIncrementBy(BigInteger.TWO);
        DBSequenceCreateParam<H2Sequence> createParam = new DBSequenceCreateParam<>(null, SCHEMA);
        createParam.setSequence(sequence);
        client.createSequence(createParam);

        client.restartSequence(new DBSequenceRestartParam(null, SCHEMA, "SEQ_RESTART", BigInteger.valueOf(100)));
        H2Sequence restarted = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_RESTART"));
        assertNotNull(restarted);
        // BASE_VALUE 即下一次 nextval 返回值
        assertEquals(BigInteger.valueOf(100), restarted.getCurrentVal());

        // 名称或值缺失时静默跳过；序列不存在时由数据库报错（与其他方言一致）
        client.restartSequence(new DBSequenceRestartParam(null, SCHEMA, "SEQ_RESTART", null));
        assertThrows(ShellException.class,
                () -> client.restartSequence(new DBSequenceRestartParam(null, SCHEMA, "SEQ_RESTART_MISSING", BigInteger.ONE)));

        client.dropSequence(restarted);
    }

    /**
     * 函数（CREATE ALIAS）生命周期：创建后能反查建函数语句，删除后不可见。
     */
    @Test
    public void functionLifecycle() throws Exception {
        H2Routine function = new H2Routine();
        function.setSchema(SCHEMA);
        function.setName("FN_CONTRACT");
        function.setDefinition("int fnContract(int x) { return x + 1; }");
        DBFunctionCreateParam<H2Routine> createParam = new DBFunctionCreateParam<>(null, SCHEMA);
        createParam.setFunction(function);
        client.createFunction(createParam);

        H2Routine created = client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_CONTRACT"));
        assertNotNull(created);
        assertEquals("FUNCTION", created.getType());

        // H2 无原始 DDL，按 INFORMATION_SCHEMA.ROUTINES 重建 CREATE ALIAS
        String definition = client.showCreateFunction(created);
        assertNotNull(definition);
        assertTrue(definition, definition.toUpperCase(Locale.ROOT).contains("CREATE ALIAS"));
        assertTrue(definition, definition.contains("FN_CONTRACT"));
        assertTrue(definition, definition.contains("return x + 1"));

        // 不存在的函数返回 null，不抛异常
        H2Routine missing = new H2Routine();
        missing.setName("FN_CONTRACT_MISSING");
        assertTrue(client.showCreateFunction(missing) == null);

        client.dropFunction(created);
        assertTrue(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_CONTRACT")) == null);
        assertTrue(client.showCreateFunction(created) == null);
    }

    /**
     * 外键开关与会话级校验：H2 用 SET REFERENTIAL_INTEGRITY 表达；
     * 创建过程缺少例程对象时必须显式拒绝，不能静默成功。
     */
    @Test
    public void foreignKeySwitchAndProcedureRequiresRoutine() throws Exception {
        client.setForeignKeyChecks(null, false);
        client.setForeignKeyChecks(null, true);

        IllegalArgumentException missing = assertThrows(IllegalArgumentException.class,
                () -> client.createProcedure(new DBProcedureCreateParam<>(null, SCHEMA)));
        assertTrue(missing.getMessage(), missing.getMessage().contains("routine"));

        // H2 过程与函数统一走 CREATE ALIAS：合法 H2Routine 过程应能创建、回查、修改、改名并删除
        H2Routine procedure = new H2Routine();
        procedure.setSchema(SCHEMA);
        procedure.setName("P_CONTRACT");
        procedure.setType("PROCEDURE");
        procedure.setDefinition("void contract(String value) { System.out.println(value); }");
        DBProcedureCreateParam<H2Routine> createParam = new DBProcedureCreateParam<>(null, SCHEMA);
        createParam.setProcedure(procedure);
        client.createProcedure(createParam);
        assertNotNull(client.selectProcedure(client.procedureParam(null, SCHEMA, "P_CONTRACT")));

        procedure.setDefinition("void contract(String value) { System.out.print(value); }");
        DBProcedureAlertParam<H2Routine> alertParam = new DBProcedureAlertParam<>(null, SCHEMA);
        alertParam.setProcedure(procedure);
        client.alertProcedure(alertParam);
        assertTrue(client.selectProcedure(client.procedureParam(null, SCHEMA, "P_CONTRACT"))
                .getDefinition().contains("System.out.print"));

        client.renameProcedure(new DBRenameParam(null, SCHEMA, "P_CONTRACT", "P_CONTRACT_RENAMED"));
        assertTrue(client.selectProcedure(client.procedureParam(null, SCHEMA, "P_CONTRACT")) == null);
        assertNotNull(client.selectProcedure(client.procedureParam(null, SCHEMA, "P_CONTRACT_RENAMED")));
        client.dropProcedure(client.selectProcedure(client.procedureParam(null, SCHEMA, "P_CONTRACT_RENAMED")));
        assertTrue(client.selectProcedure(client.procedureParam(null, SCHEMA, "P_CONTRACT_RENAMED")) == null);
    }

    /**
     * 模式改名走统一入口 {@code alterSchema(DBSchema)}。
     */
    @Test
    public void alterSchemaRenamesThroughContractEntry() {
        client.createSchema(new H2Schema("CONTRACT_SCHEMA_SRC"));
        DBSchema schema = client.findSchema("CONTRACT_SCHEMA_SRC");
        assertNotNull(schema);
        schema.initStatus();
        schema.setName("CONTRACT_SCHEMA_DST");

        assertTrue(client.alterSchema(schema));
        assertNotNull(client.findSchema("CONTRACT_SCHEMA_DST"));
        assertTrue(client.findSchema("CONTRACT_SCHEMA_SRC") == null);

        client.dropSchema(null, "CONTRACT_SCHEMA_DST");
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
        client.dropTable(client.table(null, SCHEMA, tableName));
    }

    /**
     * 参数入口语义：非空字段必须参与收窄，空字段不得拼成固定谓词。
     * <p>
     * 每类对象准备两张表各一个同名结构对象，分别校验「只给名称」「只给表名」
     * 「名称 + 表名组合（命中/不命中）」「全部为空」四种入参。
     */
    @Test
    public void paramEntriesHonorNarrowing() throws Exception {
        String tableA = "CONTRACT_NARROW_A";
        String tableB = "CONTRACT_NARROW_B";
        client.createTable(table(tableA, "ID", "NAME"));
        client.createTable(table(tableB, "ID", "NAME"));
        client.executeSqlSimple(null, SCHEMA, "ALTER TABLE " + SCHEMA + "." + tableA
                + " ADD CONSTRAINT CHK_NARROW_A CHECK (ID > 0)");
        client.executeSqlSimple(null, SCHEMA, "ALTER TABLE " + SCHEMA + "." + tableB
                + " ADD CONSTRAINT CHK_NARROW_B CHECK (ID > 0)");
        client.executeIndexSql(null, SCHEMA, List.of(
                "CREATE INDEX IDX_NARROW_A ON " + SCHEMA + "." + tableA + " (NAME)",
                "CREATE INDEX IDX_NARROW_B ON " + SCHEMA + "." + tableB + " (NAME)"));
        client.executeSqlSimple(null, SCHEMA, trigger("TRG_NARROW_A", tableA).toCreateSql(tableA));
        client.executeSqlSimple(null, SCHEMA, trigger("TRG_NARROW_B", tableB).toCreateSql(tableB));
        client.createView(view("CONTRACT_NARROW_VIEW_A", tableA));
        client.createView(view("CONTRACT_NARROW_VIEW_B", tableB));

        // 表：只给表名 → 只查该表；不给表名 → 查作用域下全部
        DBTableSelectParam tableByName = new DBTableSelectParam(null, SCHEMA);
        tableByName.setTableName(tableA);
        List<H2Table> narrowedTables = client.selectTables(tableByName);
        assertEquals(narrowedTables.toString(), 1, narrowedTables.size());
        assertEquals(tableA, narrowedTables.get(0).getName());
        List<H2Table> allTables = client.selectTables(new DBTableSelectParam(null, SCHEMA));
        assertTrue(allTables.toString(), allTables.stream().anyMatch(item -> tableA.equalsIgnoreCase(item.getName())));
        assertTrue(allTables.toString(), allTables.stream().anyMatch(item -> tableB.equalsIgnoreCase(item.getName())));

        // 索引：只给表名 → 该表全部索引；只给名称 → 单条；两者组合 → AND；不匹配 → 空
        DBIndexSelectParam indexByTable = new DBIndexSelectParam(null, SCHEMA, null);
        indexByTable.setTableName(tableA);
        List<H2Index> tableIndexes = client.selectIndexes(indexByTable);
        assertTrue(tableIndexes.toString(), tableIndexes.stream().anyMatch(item -> "IDX_NARROW_A".equalsIgnoreCase(item.getName())));
        assertTrue(tableIndexes.toString(), tableIndexes.stream().noneMatch(item -> "IDX_NARROW_B".equalsIgnoreCase(item.getName())));
        List<H2Index> indexByName = client.selectIndexes(new DBIndexSelectParam(null, SCHEMA, "IDX_NARROW_B"));
        assertEquals(indexByName.toString(), 1, indexByName.size());
        assertEquals(tableB, indexByName.get(0).getTableName());
        DBIndexSelectParam indexCombo = new DBIndexSelectParam(null, SCHEMA, "IDX_NARROW_A");
        indexCombo.setTableName(tableA);
        assertEquals(1, client.selectIndexes(indexCombo).size());
        DBIndexSelectParam indexMismatch = new DBIndexSelectParam(null, SCHEMA, "IDX_NARROW_A");
        indexMismatch.setTableName(tableB);
        assertTrue(client.selectIndexes(indexMismatch).toString(), client.selectIndexes(indexMismatch).isEmpty());

        // 触发器：同上四种组合
        List<H2Trigger> tableTriggers = client.selectTriggers(DBTriggerSelectParam.of(null, SCHEMA, tableA));
        assertTrue(tableTriggers.toString(), tableTriggers.stream().anyMatch(item -> "TRG_NARROW_A".equalsIgnoreCase(item.getName())));
        assertTrue(tableTriggers.toString(), tableTriggers.stream().noneMatch(item -> "TRG_NARROW_B".equalsIgnoreCase(item.getName())));
        List<H2Trigger> triggerByName = client.selectTriggers(new DBTriggerSelectParam(null, SCHEMA, "TRG_NARROW_B"));
        assertEquals(triggerByName.toString(), 1, triggerByName.size());
        DBTriggerSelectParam triggerMismatch = new DBTriggerSelectParam(null, SCHEMA, "TRG_NARROW_A");
        triggerMismatch.setTableName(tableB);
        assertTrue(client.selectTriggers(triggerMismatch).toString(), client.selectTriggers(triggerMismatch).isEmpty());

        // 检查约束：只给表名 / 只给约束名 / 组合不匹配
        List<H2Check> tableChecks = client.selectChecks(new DBCheckSelectParam(null, SCHEMA, tableA));
        assertTrue(tableChecks.toString(), tableChecks.stream().anyMatch(item -> "CHK_NARROW_A".equalsIgnoreCase(item.getName())));
        assertTrue(tableChecks.toString(), tableChecks.stream().noneMatch(item -> "CHK_NARROW_B".equalsIgnoreCase(item.getName())));
        DBCheckSelectParam checkByName = new DBCheckSelectParam(null, SCHEMA, null);
        checkByName.setCheckName("CHK_NARROW_B");
        List<H2Check> checkResult = client.selectChecks(checkByName);
        assertEquals(checkResult.toString(), 1, checkResult.size());
        assertEquals(tableB, checkResult.get(0).getTableName());
        DBCheckSelectParam checkMismatch = new DBCheckSelectParam(null, SCHEMA, tableA);
        checkMismatch.setCheckName("CHK_NARROW_B");
        assertTrue(client.selectChecks(checkMismatch).toString(), client.selectChecks(checkMismatch).isEmpty());

        // 视图：只给名称 → 单条；不给名称 → 全部
        List<H2View> viewByName = client.selectViews(new DBViewSelectParam(null, SCHEMA, "CONTRACT_NARROW_VIEW_B"));
        assertEquals(viewByName.toString(), 1, viewByName.size());
        List<H2View> allViews = client.selectViews(new DBViewSelectParam(null, SCHEMA, null));
        assertTrue(allViews.toString(), allViews.stream().anyMatch(item -> "CONTRACT_NARROW_VIEW_A".equalsIgnoreCase(item.getName())));

        // 不存在则跳过：任何类型都不应抛异常
        client.dropTableIfExists(client.table(null, SCHEMA, "CONTRACT_NARROW_MISSING"));
        client.dropViewIfExists(client.view(null, SCHEMA, "CONTRACT_NARROW_MISSING"));
        client.dropIndexIfExists(client.index(null, SCHEMA, "IDX_NARROW_MISSING"));
        client.dropObjectIfExists(new DBObjectParam(null, SCHEMA, "CONTRACT_NARROW_MISSING", "TABLE", false));
        client.dropObjectIfExists(new DBObjectParam(null, SCHEMA, "CONTRACT_NARROW_MISSING", "TRIGGER", false));

        // 按对象类型分派删除：存在则删除
        client.dropObjectIfExists(new DBObjectParam(null, SCHEMA, "IDX_NARROW_A", "INDEX", false));
        assertFalse(client.existIndex(client.index(null, SCHEMA, "IDX_NARROW_A")));
        client.dropObjectIfExists(new DBObjectParam(null, SCHEMA, "CONTRACT_NARROW_VIEW_B", "VIEW", false));
        assertFalse(client.existView(client.view(null, SCHEMA, "CONTRACT_NARROW_VIEW_B")));
        client.dropObjectIfExists(new DBObjectParam(null, SCHEMA, "TRG_NARROW_B", "TRIGGER", false));
        assertFalse(client.existTrigger(client.trigger(null, SCHEMA, "TRG_NARROW_B")));

        // 视图依赖表，先删视图再删表
        client.dropViewIfExists(client.view(null, SCHEMA, "CONTRACT_NARROW_VIEW_A"));
        client.dropTable(client.table(null, SCHEMA, tableB));
        client.dropTable(client.table(null, SCHEMA, tableA));
    }

    /**
     * 修改带自动命名 UNIQUE 约束的表不应重复 ADD 约束。
     *
     * <p>复现线上堆栈：选项面板由 baseTableConstraints 回填的
     * {@code CONSTRAINT "CONSTRAINT_35" UNIQUE ...}，保存时被快照逻辑判为新增，
     * 生成器重复 ADD 抛 Constraint already exists。此处走真实 client.alertTable。</p>
     */
    @Test
    public void alterTableWithAutoNamedUniqueDoesNotDuplicateConstraint() {
        String tableName = "CONTRACT_UNIQUE_ALTER";
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                + " (ID INTEGER NOT NULL PRIMARY KEY, CODE VARCHAR(50) NOT NULL,"
                + " NAME VARCHAR(50), CONSTRAINT \"CONSTRAINT_35\" UNIQUE NULLS DISTINCT (CODE))");
        try {
            String createSql = client.showCreate(SCHEMA, tableName);
            String constraints = H2ColumnDefinitionParser.baseTableConstraints(createSql);
            assertTrue("回读应含自动命名的 UNIQUE 约束: " + createSql,
                    constraints != null && constraints.toUpperCase(Locale.ROOT).contains("CONSTRAINT_35"));

            // 模拟设计页：目标表携带选项面板原始文本，仅改一个字段长度
            H2Table target = new H2Table(tableName);
            target.setSchema(SCHEMA);
            target.setOriginalName(tableName);
            target.setConstraints(constraints);
            List<H2Column> columns = new ArrayList<>(client.<H2Column>selectColumns(
                    new DBColumnSelectParam(null, SCHEMA, tableName)));
            for (H2Column column : columns) {
                if ("NAME".equalsIgnoreCase(column.getName())) {
                    column.setSize(80);
                }
            }
            DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(target);
            param.setTable(target);
            param.setTableName(tableName);
            param.setColumns(DBColumns.of(columns));

            // 生成器不应再输出重复的 ADD CONSTRAINT
            String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
            assertFalse("未改动约束却生成 ADD CONSTRAINT: " + sql,
                    sql.toUpperCase(Locale.ROOT).contains("ADD CONSTRAINT"));
            // client 侧会重建原始快照，随后真实执行不得抛 Constraint already exists
            client.alertTable(param);

            String after = client.showCreate(SCHEMA, tableName);
            assertTrue("改表后 UNIQUE 约束应仍在: " + after,
                    after.toUpperCase(Locale.ROOT).contains("CONSTRAINT_35"));
        } finally {
            client.dropTable(client.table(null, SCHEMA, tableName));
        }
    }

    /**
     * 删除选项面板里的具名 UNIQUE 约束应生成 DROP CONSTRAINT（含带引号的自动命名）。
     */
    @Test
    public void removeAutoNamedUniqueGeneratesDropWithQuotedName() {
        String tableName = "CONTRACT_UNIQUE_DROP";
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + SCHEMA + "." + tableName
                + " (ID INTEGER NOT NULL PRIMARY KEY, CODE VARCHAR(50) NOT NULL,"
                + " CONSTRAINT \"CONSTRAINT_77\" UNIQUE NULLS DISTINCT (CODE))");
        try {
            String createSql = client.showCreate(SCHEMA, tableName);
            String original = H2ColumnDefinitionParser.baseTableConstraints(createSql);
            assertTrue("回读应含 UNIQUE 约束: " + createSql,
                    original != null && original.toUpperCase(Locale.ROOT).contains("CONSTRAINT_77"));

            H2Table source = new H2Table(tableName);
            source.setName(tableName);
            source.setOriginalName(tableName);
            source.setSchema(SCHEMA);
            source.originalData().put("constraints", original);
            // 目标清空约束文本 → 应 DROP 原约束
            DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(source);
            param.setTable(source);
            param.setTableName(tableName);
            param.setColumns(DBColumns.of(new ArrayList<>()));

            String sql = DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
            assertTrue("删除约束应生成 DROP CONSTRAINT: " + sql,
                    sql.toUpperCase(Locale.ROOT).contains("DROP CONSTRAINT \"CONSTRAINT_77\""));
        } finally {
            client.dropTable(client.table(null, SCHEMA, tableName));
        }
    }

    /**
     * 获取trigger
     *
     * @param triggerName trigger名称
     * @param tableName 表名称
     * @return 处理结果
     */
    private static H2Trigger trigger(String triggerName, String tableName) {
        H2Trigger trigger = new H2Trigger(triggerName);
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition("SELECT 1;");
        return trigger;
    }

    /**
     * 获取视图
     *
     * @param viewName 视图名称
     * @param tableName 表名称
     * @return 处理结果
     */
    private static DBViewCreateParam<H2View> view(String viewName, String tableName) {
        H2View view = new H2View(viewName);
        view.setDbName(SCHEMA);
        view.setDefinition("SELECT ID, NAME FROM " + SCHEMA + "." + tableName);
        return new DBViewCreateParam<>(view);
    }

    /**
     * 获取表
     *
     * @param tableName 表名称
     * @param columnNames 列Names
     * @return 处理结果
     */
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

    /**
     * 打开客户端
     *
     * @param file 文件
     * @return 处理结果
     * @throws Throwable 异常
     */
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

        /**
         * 初始化
         */
        private static void initialize() {
            try {
                Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
            } catch (ClassNotFoundException ignored) {
            }
        }
    }
}
