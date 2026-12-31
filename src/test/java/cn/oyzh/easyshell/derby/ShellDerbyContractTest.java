package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.derby.object.*;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.derby.ShellDerbyExecuteResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.param.*;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.sequence.DBSequence;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Derby 客户端契约集成测试（嵌入式文件模式，真实 Derby 引擎）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellDerbyContractTest {

    private static final String SCHEMA = "PROBE";

    private static Path tempDir;
    private static ShellDerbyClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        tempDir = Files.createTempDirectory("easyshell-derby-contract-");
        Path dir = tempDir.resolve("db");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-contract");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(dir.toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(10);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        client = new ShellDerbyClient(connect);
        client.start(10000);
        client.createSchema(new DerbySchema(SCHEMA));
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

    private static long count(String table) {
        return client.selectRowCount(SCHEMA + "." + table);
    }

    private static DerbyTable table(String name) {
        DerbyTable table = new DerbyTable(name);
        table.setSchema(SCHEMA);
        return table;
    }

    private static DBColumns<DerbyColumn> loadColumns(String tableName) {
        return new DBColumns<>(client.selectColumns(new DBColumnSelectParam(null, SCHEMA, tableName)));
    }

    private static DBColumnSelectParam columnParam(String tableName) {
        return new DBColumnSelectParam(null, SCHEMA, tableName);
    }

    // ===== 记录与查询 =====

    @Test
    public void recordCrudAndPaging() {
        String tableName = "T_REC";
        exec("CREATE TABLE " + SCHEMA + "." + tableName
                + " (ID INT PRIMARY KEY, NAME VARCHAR(50), SCORE INT DEFAULT 0)");
        DBColumns<DerbyColumn> columns = loadColumns(tableName);

        // 插入
        for (int i = 1; i <= 4; i++) {
            DBRecordData data = new DBRecordData();
            data.put(columns.column("ID"), i);
            data.put(columns.column("NAME"), i == 4 ? null : "n" + i);
            data.put(columns.column("SCORE"), i * 10);
            DBRecordInsertParam<DerbyRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCHEMA);
            insert.setTableName(tableName);
            insert.setRecord(data);
            assertEquals(1, client.insertRecord(insert));
        }
        assertEquals(4, count(tableName));

        // 查询全部
        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> select =
                new DBRecordSelectParam<>(null, SCHEMA, tableName);
        List<DerbyRecord> records = client.selectRecords(select);
        assertEquals(4, records.size());

        // 分页
        select.setStart(1L);
        select.setLimit(2L);
        List<DerbyRecord> page = client.selectRecords(select);
        assertEquals(2, page.size());
        assertEquals(2L, ((Number) page.get(0).toMap().get("ID")).longValue());
        assertEquals(3L, ((Number) page.get(1).toMap().get("ID")).longValue());
        assertEquals(4, client.selectRecordCount(select));

        // 按主键查询单条
        DBRecordSelectParam<DerbyColumn, DerbyRecordPrimaryKey> one =
                new DBRecordSelectParam<>(null, SCHEMA, tableName);
        DerbyRecordPrimaryKey pk = new DerbyRecordPrimaryKey();
        pk.setColumnName("ID");
        pk.setData(3);
        one.setPrimaryKey(pk);
        DerbyRecord record = client.selectRecord(one);
        assertNotNull(record);
        assertEquals("n3", record.toMap().get("NAME"));

        // 更新
        DBRecordUpdateParam<DerbyRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(tableName);
        DBRecordData updateData = new DBRecordData();
        updateData.put(columns.column("NAME"), "updated");
        update.setUpdateRecord(updateData);
        DerbyRecordPrimaryKey updatePk = new DerbyRecordPrimaryKey();
        updatePk.setColumnName("ID");
        updatePk.setData(3);
        update.setPrimaryKey(updatePk);
        assertEquals(1, client.updateRecord(update));
        assertEquals("updated", client.selectRecords(new DBRecordSelectParam<>(null, SCHEMA, tableName))
                .stream().filter(r -> Integer.valueOf(3).equals(((Number) r.toMap().get("ID")).intValue()))
                .findFirst().orElseThrow().toMap().get("NAME"));

        // 删除
        DBRecordDeleteParam<DerbyRecordPrimaryKey> delete = new DBRecordDeleteParam<>(null, SCHEMA);
        delete.setTableName(tableName);
        DerbyRecordPrimaryKey deletePk = new DerbyRecordPrimaryKey();
        deletePk.setColumnName("ID");
        deletePk.setData(4);
        delete.setPrimaryKey(deletePk);
        assertEquals(1, client.deleteRecord(delete));
        assertEquals(3, count(tableName));

        // 分页查询（Map 入口，带过滤）
        List<DerbyColumn> list = new ArrayList<>(columns);
        List<Map<String, Object>> maps = client.selectRecords(null, SCHEMA, tableName, list, 0, 10, "ID > 1");
        assertEquals(2, maps.size());
        assertEquals(1, client.selectRecords(null, SCHEMA, tableName, list, 1, 1).size());

        // 批量插入
        int batch = client.insertBatch(null, SCHEMA, List.of(
                "INSERT INTO " + SCHEMA + "." + tableName + " (ID, NAME) VALUES (10, 'ten')",
                "INSERT INTO " + SCHEMA + "." + tableName + " (ID, NAME) VALUES (11, 'eleven')"), false);
        assertTrue("batch=" + batch, batch >= 2);
        assertEquals(5, count(tableName));
    }

    @Test
    public void recordInsertWithUnresolvedDefaultExpressions() {
        String tableName = "T_REC_DEFAULT";
        exec("CREATE TABLE " + SCHEMA + "." + tableName + " ("
                + "ID INT PRIMARY KEY,"
                + "CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,"
                + "D DATE DEFAULT CURRENT_DATE,"
                + "TM TIME DEFAULT CURRENT_TIME)");
        DBColumns<DerbyColumn> columns = loadColumns(tableName);
        // 模拟记录页新增行：默认值会以数据库表达式文本填入单元格，插入时应交还给数据库 DEFAULT 求值
        DerbyRecord record = new DerbyRecord(columns);
        record.putValue(columns.column("ID"), 1);
        record.putValue(columns.column("CREATED_AT"), columns.column("CREATED_AT").getDefaultValue());
        record.putValue(columns.column("D"), columns.column("D").getDefaultValue());
        record.putValue(columns.column("TM"), columns.column("TM").getDefaultValue());
        DBRecordData data = record.getRecordData();
        assertFalse(data.columns().contains("CREATED_AT"));
        assertFalse(data.columns().contains("D"));
        assertFalse(data.columns().contains("TM"));
        DBRecordInsertParam<DerbyRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCHEMA);
        insert.setTableName(tableName);
        insert.setRecord(data);
        assertEquals(1, client.insertRecord(insert));
        DerbyRecord inserted = client.selectRecords(new DBRecordSelectParam<>(null, SCHEMA, tableName)).get(0);
        assertNotNull(inserted.toMap().get("CREATED_AT"));
        assertNotNull(inserted.toMap().get("D"));
        assertNotNull(inserted.toMap().get("TM"));
    }

    @Test
    public void recordTemporalStringBinding() {
        String tableName = "T_REC_TEMPORAL";
        exec("CREATE TABLE " + SCHEMA + "." + tableName
                + " (ID INT PRIMARY KEY, CREATED_AT TIMESTAMP, D DATE, TM TIME)");
        DBColumns<DerbyColumn> columns = loadColumns(tableName);
        DBRecordData data = new DBRecordData();
        data.put(columns.column("ID"), 1);
        data.put(columns.column("CREATED_AT"), "2026-12-31T22:23:00");
        data.put(columns.column("D"), "2026-12-31T00:00:00");
        data.put(columns.column("TM"), "22:23:00");
        DBRecordInsertParam<DerbyRecordPrimaryKey> insert = new DBRecordInsertParam<>(null, SCHEMA);
        insert.setTableName(tableName);
        insert.setRecord(data);
        assertEquals(1, client.insertRecord(insert));
        DerbyRecord record = client.selectRecords(new DBRecordSelectParam<>(null, SCHEMA, tableName)).get(0);
        assertTrue(String.valueOf(record.toMap().get("CREATED_AT")).startsWith("2026-12-31 22:23:00"));
        assertEquals("2026-12-31", String.valueOf(record.toMap().get("D")));
        assertTrue(String.valueOf(record.toMap().get("TM")).startsWith("22:23:00"));

        // 更新路径同样按时间类型绑定
        DBRecordUpdateParam<DerbyRecordPrimaryKey> update = new DBRecordUpdateParam<>(null, SCHEMA);
        update.setTableName(tableName);
        DBRecordData updateData = new DBRecordData();
        updateData.put(columns.column("CREATED_AT"), "2026-12-31 23:59:59");
        updateData.put(columns.column("D"), "2027-01-01");
        updateData.put(columns.column("TM"), "23:59");
        update.setUpdateRecord(updateData);
        DerbyRecordPrimaryKey pk = new DerbyRecordPrimaryKey();
        pk.setColumnName("ID");
        pk.setData(1);
        update.setPrimaryKey(pk);
        assertEquals(1, client.updateRecord(update));
        DerbyRecord updated = client.selectRecords(new DBRecordSelectParam<>(null, SCHEMA, tableName)).get(0);
        assertTrue(String.valueOf(updated.toMap().get("CREATED_AT")).startsWith("2026-12-31 23:59:59"));
        assertEquals("2027-01-01", String.valueOf(updated.toMap().get("D")));
        assertTrue(String.valueOf(updated.toMap().get("TM")).startsWith("23:59:00"));
    }

    @Test
    public void identityAndGeneratedColumns() {
        String tableName = "T_IDENT";
        exec("CREATE TABLE " + SCHEMA + "." + tableName + " ("
                + "ID INT GENERATED BY DEFAULT AS IDENTITY (START WITH 100 INCREMENT BY 5) PRIMARY KEY,"
                + "NAME VARCHAR(30),"
                + "UPPER_NAME VARCHAR(30) GENERATED ALWAYS AS (UPPER(NAME)))");
        DBColumns<DerbyColumn> columns = loadColumns(tableName);
        assertTrue(columns.column("ID").isAutoIncrement());
        assertEquals("VARCHAR", columns.column("UPPER_NAME").getType());
        assertEquals("UPPER(NAME)", columns.column("UPPER_NAME").getGeneratedExpression());
        exec("INSERT INTO " + SCHEMA + "." + tableName + " (NAME) VALUES ('alice')");
        exec("INSERT INTO " + SCHEMA + "." + tableName + " (NAME) VALUES ('bob')");
        assertEquals("ALICE", client.queryString(null, SCHEMA,
                "SELECT UPPER_NAME FROM " + SCHEMA + "." + tableName + " WHERE NAME = 'alice'"));
        DerbyRecord record = client.selectRecords(new DBRecordSelectParam<>(null, SCHEMA, tableName)).get(0);
        assertEquals(100, ((Number) record.toMap().get("ID")).intValue());
        assertEquals("ALICE", record.toMap().get("UPPER_NAME"));

        // 展示的建表语句应包含 identity 起始值与生成列表达式
        String ddl = client.showCreateTable(table(tableName));
        System.out.println("IDENT DDL:\n" + ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("IDENTITY"));
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("GENERATED ALWAYS AS"));
    }

    // ===== 多语句与事务 =====

    @Test
    public void transactionsAndRollback() {
        String tableName = "T_TX";
        exec("CREATE TABLE " + SCHEMA + "." + tableName + " (ID INT PRIMARY KEY, NAME VARCHAR(20))");
        DBQueryResults<ShellDerbyExecuteResult> ok = client.executeSql(null, SCHEMA,
                "INSERT INTO " + SCHEMA + "." + tableName + " VALUES (1, 'a');"
                        + "INSERT INTO " + SCHEMA + "." + tableName + " VALUES (2, 'b')");
        assertTrue(ok.getErrMsg(), ok.isSuccess());
        assertEquals(2, ok.getResults().size());
        assertEquals(2, count(tableName));

        // 多语句中途失败应回滚
        DBQueryResults<ShellDerbyExecuteResult> failed = client.executeSql(null, SCHEMA,
                "INSERT INTO " + SCHEMA + "." + tableName + " VALUES (3, 'c');"
                        + "INSERT INTO " + SCHEMA + "." + tableName + " VALUES (1, 'dup')");
        assertFalse(failed.isSuccess());
        assertNotNull(failed.getErrMsg());
        assertEquals(2, count(tableName));

        // 显式事务：BEGIN + ROLLBACK
        DBQueryResults<ShellDerbyExecuteResult> rolled = client.executeSql(null, SCHEMA,
                "BEGIN; INSERT INTO " + SCHEMA + "." + tableName + " VALUES (5, 'e'); ROLLBACK");
        assertTrue(rolled.getErrMsg(), rolled.isSuccess());
        assertEquals(2, count(tableName));

        // 显式事务：BEGIN + COMMIT
        DBQueryResults<ShellDerbyExecuteResult> committed = client.executeSql(null, SCHEMA,
                "BEGIN; INSERT INTO " + SCHEMA + "." + tableName + " VALUES (6, 'f'); COMMIT");
        assertTrue(committed.getErrMsg(), committed.isSuccess());
        assertEquals(3, count(tableName));

        // SAVEPOINT + ROLLBACK TO
        exec("BEGIN");
        exec("INSERT INTO " + SCHEMA + "." + tableName + " VALUES (7, 'g')");
        exec("SAVEPOINT SP1");
        exec("INSERT INTO " + SCHEMA + "." + tableName + " VALUES (8, 'h')");
        exec("ROLLBACK TO SAVEPOINT SP1");
        exec("COMMIT");
        assertEquals(4L, count(tableName));
        assertEquals("0", client.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM " + SCHEMA + "." + tableName + " WHERE ID = 8"));

        // 查询结果元数据
        DBQueryResults<ShellDerbyExecuteResult> query = client.executeSql(null, SCHEMA,
                "SELECT ID, NAME FROM " + SCHEMA + "." + tableName + " ORDER BY ID");
        assertTrue(query.isSuccess());
        ShellDerbyExecuteResult result = query.getResults().get(0);
        assertTrue(result.isSuccess());
        assertEquals(2, result.getColumns().size());
        assertEquals(4, result.getRecords().size());
    }

    // ===== 建表脚本回读 =====

    @Test
    public void showCreateRoundTrip() {
        String tableName = "T_RT";
        exec("CREATE TABLE " + SCHEMA + "." + tableName + " ("
                + "ID INT PRIMARY KEY,"
                + "CODE VARCHAR(20) UNIQUE,"
                + "AMOUNT DECIMAL(10,2) DEFAULT 0,"
                + "TEXT CLOB,"
                + "BIN BLOB,"
                + "CHECK_AMOUNT INT,"
                + "CONSTRAINT CHK_AMOUNT CHECK (AMOUNT >= 0))");

        String ddl = client.showCreateTable(table(tableName));
        System.out.println("ROUNDTRIP DDL:\n" + ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("CREATE TABLE"));
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("PRIMARY KEY"));
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("UNIQUE"));
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("CHECK"));
        assertFalse("系统自动生成的约束名不应输出: " + ddl, ddl.contains("SQL0"));

        List<DerbyColumn> before = client.selectColumns(columnParam(tableName));
        exec("DROP TABLE " + SCHEMA + "." + tableName);
        assertNull(client.selectTable(client.tableParam(null, SCHEMA, tableName)));
        exec(ddl);
        List<DerbyColumn> after = client.selectColumns(columnParam(tableName));
        assertEquals(before.size(), after.size());
        for (int i = 0; i < before.size(); i++) {
            assertEquals(before.get(i).getName(), after.get(i).getName());
            assertEquals(before.get(i).getType(), after.get(i).getType());
            assertEquals(before.get(i).getSize(), after.get(i).getSize());
            assertEquals(before.get(i).getDigits(), after.get(i).getDigits());
            assertEquals(before.get(i).isNullable(), after.get(i).isNullable());
        }
        assertEquals(1, client.selectChecks(new DBCheckSelectParam(null, SCHEMA, tableName)).size());
        List<String> pks = client.selectPrimaryKeys(client.selectTable(client.tableParam(null, SCHEMA, tableName)));
        assertEquals(List.of("ID"), pks);
    }

    // ===== 表修改 =====

    @Test
    public void tableAlertAddRenameColumn() {
        String tableName = "T_ALERT1";
        exec("CREATE TABLE " + SCHEMA + "." + tableName
                + " (ID INT PRIMARY KEY, NAME VARCHAR(30) DEFAULT 'x', AGE INT)");
        exec("INSERT INTO " + SCHEMA + "." + tableName + " VALUES (1, 'alice', 20)");
        exec("CREATE INDEX " + SCHEMA + ".IDX_ALERT1 ON " + SCHEMA + "." + tableName + " (NAME)");

        DBColumns<DerbyColumn> columns = loadColumns(tableName);
        DerbyColumn name = columns.column("NAME");
        name.setName("FULL_NAME");
        name.setSize(60);
        name.setDefaultValue("'y'");
        DerbyColumn extra = new DerbyColumn("EXTRA");
        extra.setType("VARCHAR");
        extra.setSize(20);
        extra.setNullable(true);
        extra.setCreated(true);
        columns.add(extra);

        DerbyTable source = table(tableName);
        source.setOriginalName(tableName);
        DBTableAlertParam<DerbyTable> param = new DBTableAlertParam<>(source);
        param.setTable(source);
        param.setTableName(tableName);
        param.setColumns(columns);
        param.setIndexes(null);
        param.setTriggers(null);
        client.alertTable(param);

        DBColumns<DerbyColumn> after = loadColumns(tableName);
        assertEquals(4, after.size());
        assertNotNull(after.column("FULL_NAME"));
        assertNull(after.column("NAME"));
        assertEquals(60, after.column("FULL_NAME").getSize().intValue());
        assertNotNull(after.column("EXTRA"));
        // 数据保留
        assertEquals("alice", client.queryString(null, SCHEMA,
                "SELECT FULL_NAME FROM " + SCHEMA + "." + tableName + " WHERE ID = 1"));
        // 索引定义已按新列名重建
        DBIndexSelectParam indexParam = new DBIndexSelectParam(null, SCHEMA, null);
        indexParam.setTableName(tableName);
        List<DerbyIndex> indexes = client.selectIndexes(indexParam);
        assertTrue(indexes.stream().anyMatch(index -> "IDX_ALERT1".equalsIgnoreCase(index.getName())));
        assertTrue(indexes.stream().anyMatch(index -> index.getDefinition() != null
                && index.getDefinition().toUpperCase(Locale.ROOT).contains("FULL_NAME")));
    }

    @Test
    public void tableAlertDropColumnAndNullableDefault() {
        String tableName = "T_ALERT2";
        exec("CREATE TABLE " + SCHEMA + "." + tableName
                + " (ID INT PRIMARY KEY, OBJ VARCHAR(20), NUM INT DEFAULT 5 NOT NULL)");
        DBColumns<DerbyColumn> columns = loadColumns(tableName);
        columns.column("OBJ").setDeleted(true);
        DerbyColumn num = columns.column("NUM");
        num.setNullable(true);
        num.setDefaultValue(null);

        DerbyTable source = table(tableName);
        source.setOriginalName(tableName);
        DBTableAlertParam<DerbyTable> param = new DBTableAlertParam<>(source);
        param.setTable(source);
        param.setTableName(tableName);
        param.setColumns(columns);
        client.alertTable(param);

        DBColumns<DerbyColumn> after = loadColumns(tableName);
        assertNull(after.column("OBJ"));
        assertTrue(after.column("NUM").isNullable());
        assertNull(after.column("NUM").getDefaultValue());
    }

    @Test
    public void tableAlertAddCheckAndRenameTable() {
        String tableName = "T_ALERT3";
        exec("CREATE TABLE " + SCHEMA + "." + tableName + " (ID INT PRIMARY KEY, AGE INT)");
        DBColumns<DerbyColumn> columns = loadColumns(tableName);
        DerbyCheck check = new DerbyCheck("CHK_AGE");
        check.setClause("AGE >= 0");
        check.setCreated(true);

        DerbyTable source = table(tableName);
        source.setOriginalName(tableName);
        DBTableAlertParam<DerbyTable> param = new DBTableAlertParam<>(source);
        param.setTable(source);
        param.setTableName("T_ALERT3_NEW");
        param.setColumns(columns);
        param.setChecks(DBChecks.of(List.of(check)));
        client.alertTable(param);

        assertNull(client.selectTable(client.tableParam(null, SCHEMA, tableName)));
        assertNotNull(client.selectTable(client.tableParam(null, SCHEMA, "T_ALERT3_NEW")));
        List<DerbyCheck> checks = client.selectChecks(new DBCheckSelectParam(null, SCHEMA, "T_ALERT3_NEW"));
        assertEquals(1, checks.size());
        assertEquals("CHK_AGE", checks.get(0).getName());
        assertTrue(checks.get(0).getClause().toUpperCase(Locale.ROOT).contains("AGE"));

        // 尝试插入违反约束的数据
        try {
            exec("INSERT INTO " + SCHEMA + ".T_ALERT3_NEW VALUES (1, -1)");
            fail("check constraint should reject negative age");
        } catch (Exception expected) {
            // expected
        }
        exec("INSERT INTO " + SCHEMA + ".T_ALERT3_NEW VALUES (1, 10)");
        assertEquals(1, count("T_ALERT3_NEW"));
    }

    // ===== 外键 / 检查约束 =====

    @Test
    public void foreignKeyAndCheckReadback() {
        exec("CREATE TABLE " + SCHEMA + ".T_PARENT (ID INT PRIMARY KEY, NAME VARCHAR(20))");
        exec("CREATE TABLE " + SCHEMA + ".T_CHILD ("
                + "ID INT PRIMARY KEY,"
                + "PARENT_ID INT,"
                + "QTY INT,"
                + "CONSTRAINT FK_CHILD_PARENT FOREIGN KEY (PARENT_ID) REFERENCES "
                + SCHEMA + ".T_PARENT (ID) ON DELETE CASCADE ON UPDATE RESTRICT,"
                + "CONSTRAINT CHK_QTY CHECK (QTY > 0))");

        List<DerbyForeignKey> fks = client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, "T_CHILD"));
        assertEquals(1, fks.size());
        DerbyForeignKey fk = fks.get(0);
        assertEquals("FK_CHILD_PARENT", fk.getName());
        assertEquals("T_PARENT", fk.getReferencedTable());
        assertEquals(List.of("PARENT_ID"), fk.getColumns());
        assertEquals(List.of("ID"), fk.getReferencedColumns());
        assertEquals("CASCADE", fk.getDeletePolicy());
        assertEquals("RESTRICT", fk.getUpdatePolicy());

        // 表级分类：外键父表与建表脚本回读
        String ddl = client.showCreateTable(table("T_CHILD"));
        System.out.println("CHILD DDL:\n" + ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("FOREIGN KEY"));
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("ON DELETE CASCADE"));
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("REFERENCES"));

        List<DerbyCheck> checks = client.selectChecks(new DBCheckSelectParam(null, SCHEMA, "T_CHILD"));
        assertEquals(1, checks.size());
        assertEquals("CHK_QTY", checks.get(0).getName());

        // 查询全部外键（表名为空）
        List<DerbyForeignKey> all = client.selectForeignKeys(new DBForeignKeySelectParam(null, SCHEMA, null));
        assertTrue(all.stream().anyMatch(item -> "FK_CHILD_PARENT".equalsIgnoreCase(item.getName())));

        // 级联删除
        exec("INSERT INTO " + SCHEMA + ".T_PARENT VALUES (1, 'p')");
        exec("INSERT INTO " + SCHEMA + ".T_CHILD VALUES (10, 1, 5)");
        exec("DELETE FROM " + SCHEMA + ".T_PARENT WHERE ID = 1");
        assertEquals(0, count("T_CHILD"));
    }

    @Test
    public void foreignKeyPoliciesRoundTrip() {
        exec("CREATE TABLE " + SCHEMA + ".T_FKP (ID INT PRIMARY KEY)");
        // Derby 要求同一张表到同一个父表的多条外键删除规则一致，按策略拆成独立子表验证
        Map<String, String> expected = new java.util.LinkedHashMap<>();
        expected.put("CASCADE", "CASCADE");
        expected.put("RESTRICT", "RESTRICT");
        expected.put("SET_NULL", "SET NULL");
        expected.put("NO_ACTION", null);
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            String suffix = entry.getKey();
            String policy = "SET_NULL".equals(suffix) ? "SET NULL"
                    : "NO_ACTION".equals(suffix) ? "NO ACTION" : suffix;
            String child = "T_FKC_" + suffix;
            exec("CREATE TABLE " + SCHEMA + "." + child + " ("
                    + "ID INT PRIMARY KEY, PID INT,"
                    + "CONSTRAINT FK_" + suffix + " FOREIGN KEY (PID) REFERENCES "
                    + SCHEMA + ".T_FKP (ID) ON DELETE " + policy + ")");
            List<DerbyForeignKey> fks = client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, SCHEMA, child));
            assertEquals(child, 1, fks.size());
            String actual = fks.get(0).getDeletePolicy();
            if (entry.getValue() == null) {
                assertTrue("NO ACTION should be null or NO ACTION but was " + actual,
                        actual == null || "NO ACTION".equals(actual));
            } else {
                assertEquals(child, entry.getValue(), actual);
            }
            // 同名约束定义可重建
            String ddl = client.showCreateTable(table(child));
            System.out.println("FKP DDL(" + suffix + "):\n" + ddl);
            exec("DROP TABLE " + SCHEMA + "." + child);
            exec(ddl);
            assertEquals(child, 1, client.selectForeignKeys(
                    new DBForeignKeySelectParam(null, SCHEMA, child)).size());
        }
    }

    // ===== 序列 =====

    @Test
    public void sequenceAlertCloneAndShowCreate() throws Exception {
        DerbySequence sequence = new DerbySequence("SEQ_C1");
        sequence.setSchema(SCHEMA);
        sequence.setCurrentVal(BigInteger.valueOf(5));
        sequence.setIncrementBy(BigInteger.ONE);
        sequence.setMinVal(BigInteger.ONE);
        sequence.setMaxVal(BigInteger.valueOf(100));
        DBSequenceCreateParam<DerbySequence> create = new DBSequenceCreateParam<>(null, SCHEMA);
        create.setSequence(sequence);
        client.createSequence(create);

        String ddl = client.showCreateSequence(sequence);
        assertNotNull(ddl);
        assertTrue(ddl.toUpperCase(Locale.ROOT).contains("CREATE SEQUENCE"));
        assertTrue(ddl.contains("START WITH 5"));

        // 修改序列：DROP + CREATE
        DerbySequence original = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_C1"));
        DerbySequence target = new DerbySequence("SEQ_C1");
        target.setSchema(SCHEMA);
        target.setCurrentVal(BigInteger.valueOf(20));
        target.setIncrementBy(BigInteger.valueOf(2));
        target.setMinVal(BigInteger.ONE);
        target.setMaxVal(BigInteger.valueOf(200));
        DBSequenceAlertParam<DerbySequence> alert = new DBSequenceAlertParam<>(null, SCHEMA);
        alert.setSequence(target);
        alert.setOriginalSequence(original);
        client.alertSequence(alert);
        DerbySequence after = client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_C1"));
        assertEquals(BigInteger.valueOf(20), after.getCurrentVal());
        assertEquals(BigInteger.valueOf(2), after.getIncrementBy());

        client.cloneSequence(new DBCloneParam(null, SCHEMA, "SEQ_C1", "SEQ_C1_COPY", false));
        assertNotNull(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_C1_COPY")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_C1_COPY")));
        client.dropSequence(client.selectSequence(new DBSequenceSelectParam(null, SCHEMA, "SEQ_C1")));
    }

    // ===== 例程 =====

    private static DerbyRoutine newFunction(String name, String externalName, String dataType) {
        DerbyRoutine routine = new DerbyRoutine();
        routine.setSchema(SCHEMA);
        routine.setName(name);
        routine.setType("FUNCTION");
        routine.setExternalName(externalName);
        routine.setExternalMethodMode(true);
        routine.setDataType(dataType);
        return routine;
    }

    private static DerbyRoutineParam param(String name, String type, String mode, int position) {
        DerbyRoutineParam p = new DerbyRoutineParam();
        p.setName(name);
        p.setMode(mode);
        p.setType(type);
        p.setPosition(position);
        return p;
    }

    @Test
    public void routineAlterCloneRenameAndProcedure() throws Exception {
        // 函数
        DerbyRoutine fn = newFunction("FN_C1", "java.lang.Math.abs", "INTEGER");
        fn.setParams(new ArrayList<>(List.of(param("A", "INTEGER", "IN", 0))));
        DBFunctionCreateParam<DerbyRoutine> fnCreate = new DBFunctionCreateParam<>(null, SCHEMA);
        fnCreate.setFunction(fn);
        client.createFunction(fnCreate);
        assertEquals(5, client.queryLong(null, SCHEMA, "VALUES " + SCHEMA + ".FN_C1(-5)"));

        // 函数克隆
        client.cloneFunction(new DBRenameParam(null, SCHEMA, "FN_C1", "FN_C1_COPY"));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_C1_COPY")));
        assertEquals(6, client.queryLong(null, SCHEMA, "VALUES " + SCHEMA + ".FN_C1_COPY(-6)"));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_C1_COPY")));

        // 函数改名
        client.renameFunction(new DBRenameParam(null, SCHEMA, "FN_C1", "FN_C1_RENAMED"));
        assertNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_C1")));
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_C1_RENAMED")));
        assertEquals(3, client.queryLong(null, SCHEMA, "VALUES " + SCHEMA + ".FN_C1_RENAMED(-3)"));

        // 函数修改（DROP + CREATE）
        DerbyRoutine loaded = client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_C1_RENAMED"));
        loaded.setExternalName("java.lang.Math.abs");
        DBFunctionAlertParam<DerbyRoutine> fnAlert = new DBFunctionAlertParam<>(null, SCHEMA);
        fnAlert.setFunction(loaded);
        client.alertFunction(fnAlert);
        assertNotNull(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_C1_RENAMED")));
        client.dropFunction(client.selectFunction(new DBFunctionSelectParam(null, SCHEMA, "FN_C1_RENAMED")));

        // 过程
        DerbyRoutine procedure = new DerbyRoutine();
        procedure.setSchema(SCHEMA);
        procedure.setName("PR_C1");
        procedure.setType("PROCEDURE");
        procedure.setExternalName("java.lang.System.gc");
        procedure.setExternalMethodMode(true);
        DBProcedureCreateParam<DerbyRoutine> prCreate = new DBProcedureCreateParam<>(null, SCHEMA);
        prCreate.setProcedure(procedure);
        client.createProcedure(prCreate);
        DerbyRoutine loadedProc = client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_C1"));
        assertNotNull(loadedProc);
        String procDdl = client.showCreateProcedure(loadedProc);
        System.out.println("PROC DDL=" + procDdl);
        assertTrue(procDdl.toUpperCase(Locale.ROOT).contains("CREATE PROCEDURE"));
        client.cloneProcedure(new DBRenameParam(null, SCHEMA, "PR_C1", "PR_C1_COPY"));
        assertNotNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_C1_COPY")));
        client.dropProcedure(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_C1_COPY")));
        client.dropProcedure(loadedProc);
        assertNull(client.selectProcedure(new DBProcedureSelectParam(null, SCHEMA, "PR_C1")));
    }

    // ===== 解释执行 =====

    @Test
    public void explainSql() {
        exec("CREATE TABLE " + SCHEMA + ".T_EXPLAIN (ID INT PRIMARY KEY, NAME VARCHAR(20))");
        exec("INSERT INTO " + SCHEMA + ".T_EXPLAIN VALUES (1, 'a')");
        DBQueryResults<ShellDerbyExecuteResult> results =
                client.explainSql(null, SCHEMA, "SELECT * FROM " + SCHEMA + ".T_EXPLAIN WHERE ID = 1");
        System.out.println("EXPLAIN success=" + results.isSuccess() + " err=" + results.getErrMsg());
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        assertFalse(results.getResults().isEmpty());
        ShellDerbyExecuteResult result = results.getResults().get(0);
        assertEquals(1, result.getCount());
        Object plan = result.getRecords().get(0).getValues().get("RUNTIMESTATISTICS");
        assertNotNull(plan);
        String planText = String.valueOf(plan);
        assertTrue(planText, planText.contains("Statement Text"));
        assertTrue(planText, planText.contains("T_EXPLAIN"));
    }
}
