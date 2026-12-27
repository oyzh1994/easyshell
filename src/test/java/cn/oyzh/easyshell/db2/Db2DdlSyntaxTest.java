package cn.oyzh.easyshell.db2;
import cn.oyzh.fx.db.index.DBIndexs;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.object.Db2Check;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db2.generator.procedure.Db2ProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.table.Db2TableCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.view.Db2ViewAlertSqlGenerator;
import cn.oyzh.easyshell.db2.generator.view.Db2ViewCreateSqlGenerator;
import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceCreateSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Index;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.util.db2.ShellDb2Util;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;

/**
 * DB2 序列与触发器 DDL 语法测试
 * <p>
 * 校验生成的语句符合 DB2 LUW 语法，不包含 Oracle 专有写法。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class Db2DdlSyntaxTest {

    /**
     * DB2 序列使用 NO CACHE / NO CYCLE / NO ORDER
     */
    @Test
    public void testCreateSequenceSyntax() {
        Db2Sequence sequence = new Db2Sequence("SEQ_ORDER");
        sequence.setSchema("DEMO");
        sequence.setIncrementBy(BigInteger.ONE);
        sequence.setCurrentVal(BigInteger.valueOf(1000));
        sequence.setCacheSize(BigInteger.ZERO);
        sequence.setCycle(false);
        sequence.setOrder(false);

        DBSequenceCreateParam<Db2Sequence> param = new DBSequenceCreateParam<>(null, null);
        param.setSequence(sequence);
        String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, Db2SequenceCreateSqlGenerator.class);

        assertTrue(sql, sql.startsWith("CREATE SEQUENCE \"DEMO\".\"SEQ_ORDER\""));
        assertTrue(sql, sql.contains("START WITH 1000"));
        assertTrue(sql, sql.contains("NO CACHE"));
        assertTrue(sql, sql.contains("NO CYCLE"));
        assertTrue(sql, sql.contains("NO ORDER"));
        // Oracle 写法不应出现
        assertFalse(sql, sql.contains("NOCACHE"));
        assertFalse(sql, sql.contains("NOCYCLE"));
        assertFalse(sql, sql.contains("NOORDER"));
    }

    /**
     * DB2 触发器必须声明 REFERENCING 别名，并使用 BEGIN ATOMIC 复合语句
     */
    @Test
    public void testTriggerDdlSyntax() {
        String ddl = ShellDb2Helper.buildTriggerDdl("DEMO", "TRG_EMP_INS", "AFTER INSERT", "EMP",
                "INSERT INTO DEMO.EMP_AUDIT (EMP_ID, ACTION) VALUES (:NEW.EMP_ID, 'INSERT');");

        assertTrue(ddl, ddl.startsWith("CREATE TRIGGER \"DEMO\".\"TRG_EMP_INS\""));
        assertTrue(ddl, ddl.contains("AFTER INSERT ON \"DEMO\".\"EMP\""));
        assertTrue(ddl, ddl.contains("REFERENCING NEW AS N"));
        assertTrue(ddl, ddl.contains("FOR EACH ROW"));
        assertTrue(ddl, ddl.contains("BEGIN ATOMIC"));
        assertTrue(ddl, ddl.contains("N.EMP_ID"));
        // Oracle 专有写法不应出现
        assertFalse(ddl, ddl.contains("CREATE OR REPLACE TRIGGER"));
        assertFalse(ddl, ddl.contains(":NEW."));
        assertFalse(ddl, ddl.contains("FROM DUAL"));
        assertFalse(ddl, ddl.contains("END;"));
    }

    /**
     * UPDATE 触发器需要同时声明 OLD/NEW 别名
     */
    @Test
    public void testUpdateTriggerReferencesBoth() {
        String ddl = ShellDb2Helper.buildTriggerDdl("DEMO", "TRG_EMP_UPD", "AFTER UPDATE", "EMP",
                "INSERT INTO DEMO.EMP_AUDIT (EMP_ID, ACTION) VALUES (:OLD.EMP_ID, 'UPDATE');");
        assertTrue(ddl, ddl.contains("REFERENCING OLD AS O NEW AS N"));
        assertTrue(ddl, ddl.contains("O.EMP_ID"));
    }

    /**
     * 空触发器定义也要生成可执行的主体
     */
    @Test
    public void testEmptyTriggerBody() {
        String body = ShellDb2Helper.normalizeDb2TriggerBody(null);
        assertTrue(body, body.startsWith("BEGIN ATOMIC"));
        assertTrue(body, body.endsWith("END"));
    }

    /**
     * 裸触发器语句即使没有输入分号，也必须在 END 前补齐内部终止符。
     */
    @Test
    public void testTriggerBodyTerminatesStatementBeforeEnd() {
        String ddl = ShellDb2Helper.buildTriggerDdl("DEMO", "TRG_INSERT_COPY",
                "BEFORE INSERT", "t2",
                "insert into \"t1\"(\"a\") values(\"a\")");

        assertTrue(ddl, ddl.toUpperCase(Locale.ROOT).contains("BEGIN INSERT"));
        assertFalse(ddl, ddl.contains("BEGIN ATOMIC"));
        assertTrue(ddl, ddl.contains("values(\"a\"); END"));
        assertFalse(ddl, ddl.contains("END;"));
    }

    /**
     * DB2 存储过程使用 LANGUAGE SQL，不含 AUTHID / PARALLEL_ENABLE
     */
    @Test
    public void testRoutineDdlSyntax() {
        String ddl = ShellDb2Helper.buildRoutineDdl("PROCEDURE", "DEMO", "P_RAISE_SALARY",
                "IN P_DEPT_ID INTEGER, IN P_RATE DECIMAL(5,2)", null,
                "PARALLEL_ENABLE", "AUTHID DEFINER",
                "UPDATE DEMO.EMP SET SALARY = SALARY * 1.1 WHERE DEPT_ID = P_DEPT_ID;");

        assertTrue(ddl, ddl.startsWith("CREATE PROCEDURE \"DEMO\".\"P_RAISE_SALARY\""));
        assertTrue(ddl, ddl.contains("LANGUAGE SQL"));
        assertTrue(ddl, ddl.contains("BEGIN ATOMIC"));
        assertFalse(ddl, ddl.contains("AUTHID"));
        assertFalse(ddl, ddl.contains("PARALLEL_ENABLE"));
        assertFalse(ddl, ddl.contains("\nAS\n"));
    }

    /**
     * 函数需要 RETURNS 子句
     */
    @Test
    public void testFunctionDdlSyntax() {
        String ddl = ShellDb2Helper.buildRoutineDdl("FUNCTION", "DEMO", "F_LEVEL",
                "P_SALARY DECIMAL(12,2)", "VARCHAR(16)", "DETERMINISTIC", null,
                "RETURN CASE WHEN P_SALARY > 20000 THEN 'H' ELSE 'L' END;");
        assertTrue(ddl, ddl.contains("RETURNS VARCHAR(16)"));
        assertTrue(ddl, ddl.contains("DETERMINISTIC"));
        assertTrue(ddl, ddl.contains("BEGIN ATOMIC"));
    }

    /**
     * DROP 语句不再使用 Oracle 匿名块
     */
    @Test
    public void testDropIfExistsSql() {
        String sql = ShellDb2Helper.buildDropIfExistsSql("TABLE", "EMP");
        assertTrue(sql, sql.startsWith("DROP TABLE \"EMP\""));
        assertFalse(sql, sql.contains("EXECUTE IMMEDIATE"));
        assertFalse(sql, sql.contains("SQLCODE"));

        // FORCE 选项在 DB2 中不存在，应被忽略
        String typeSql = ShellDb2Helper.buildDropIfExistsSql("TYPE", "T_ADDR", "FORCE");
        assertFalse(typeSql, typeSql.contains("FORCE"));
    }

    /**
     * 导出的 DROP TABLE 不能带 Oracle 的 CASCADE CONSTRAINTS（SQLCODE=-104）。
     */
    @Test
    public void testDropTableOmitsOracleCascadeConstraints() {
        String sql = ShellDb2Helper.buildDropIfExistsSql("TABLE", "t3", "CASCADE CONSTRAINTS");
        assertEquals("DROP TABLE \"t3\";", sql);
        assertFalse(sql, sql.contains("CASCADE"));

        // 多个空格的 Oracle 写法也要规范化后忽略
        assertEquals("DROP TABLE \"t3\";",
                ShellDb2Helper.buildDropIfExistsSql("TABLE", "t3", "CASCADE   CONSTRAINTS"));

        // 实测 DB2 11.5 的 DROP TABLE 也不接受单独的 CASCADE
        assertEquals("DROP TABLE \"t3\";",
                ShellDb2Helper.buildDropIfExistsSql("TABLE", "t3", "CASCADE"));
    }

    /**
     * IDENTITY 计数器重启必须使用 DB2 的 ALTER COLUMN ... RESTART WITH。
     */
    @Test
    public void testIdentityRestartUsesDb2Syntax() {
        String sql = ShellDb2Helper.buildIdentityRestartSql("t1", "id", BigDecimal.valueOf(1000));

        assertEquals("ALTER TABLE \"t1\" ALTER COLUMN \"id\" RESTART WITH 1000;", sql);
        assertFalse(sql, sql.contains("MODIFY"));
        assertFalse(sql, sql.contains("GENERATED"));
    }

    /**
     * 对象不存在异常应覆盖 -204 与 -219（SQLSTATE 42704）
     */
    @Test
    public void testObjectNotExistsErrorCodes() {
        // -204：对象名未定义
        assertTrue(ShellDb2Helper.isObjectNotExists(new SQLException("undefined name", "42704", -204)));
        // -219：对象未定义（解释表缺失时 EXPLAIN PLAN FOR 返回该错误）
        assertTrue(ShellDb2Helper.isObjectNotExists(new SQLException("undefined object", "42704", -219)));
        // -601：对象已存在
        assertTrue(ShellDb2Helper.isObjectNotExists(new SQLException("already exists", "42710", -601)));
        // 语法错误不属于对象不存在
        assertFalse(ShellDb2Helper.isObjectNotExists(
                new SQLException("syntax error", "42601", -104)));
    }

    /**
     * DB2 目录视图返回定长补白的名称与类型，实体属性需自动去除尾部空白
     */
    @Test
    public void testCatalogValueNormalization() {
        assertEquals("DEMO", StringUtil.trim("DEMO    "));
        assertEquals("INTEGER", StringUtil.trim("INTEGER   "));
        assertNull(StringUtil.trim(null));

        Db2Table table = new Db2Table();
        table.setName("EMP       ");
        table.setSchema("DEMO    ");
        assertEquals("EMP", table.getName());
        assertEquals("DEMO", table.getSchema());

        Db2Column column = new Db2Column();
        column.setName("EMP_NAME        ");
        column.setType("varchar     ");
        column.setTableName("EMP   ");
        assertEquals("EMP_NAME", column.getName());
        // 类型保留数据库给出的原始大小写，仅去除补白
        assertEquals("varchar", column.getType());
        assertEquals("EMP", column.getTableName());

        Db2Index index = new Db2Index();
        index.setName("IDX_EMP_NAME   ");
        index.setType("UNIQUE   ");
        assertEquals("IDX_EMP_NAME", index.getName());
        assertTrue(index.isUnique());

        Db2Schema schema = new Db2Schema();
        schema.setName("SYSIBM   ");
        assertEquals("SYSIBM", schema.getName());
    }

    /**
     * DB2 无法重建引用生成列的检查约束，克隆筛选只能跳过这类历史约束。
     */
    @Test
    public void testCloneSkipsChecksReferencingGeneratedColumns() {
        Db2Column base = new Db2Column("VARCHAR_VALUE");
        base.setType("VARCHAR");
        Db2Column generated = new Db2Column("VIRTUAL_TEXT");
        generated.setType("VARCHAR");
        generated.setGenerated(true);
        DBColumns<Db2Column> columns = new DBColumns<>(List.of(base, generated));

        Db2Check generatedCheck = new Db2Check("CK_GENERATED");
        generatedCheck.setClause(
                "\"VIRTUAL_TEXT\" = (VARCHAR_VALUE || '-virtual')");
        Db2Check baseCheck = new Db2Check("CK_BASE");
        baseCheck.setClause("LENGTH(\"VARCHAR_VALUE\") > 0");

        List<Db2Check> result = ShellDb2Client
                .filterCloneChecksReferencingGeneratedColumns(
                        "DEMO", "COMPLEX_TYPES",
                        List.of(generatedCheck, baseCheck), columns);

        assertEquals(1, result.size());
        assertEquals("CK_BASE", result.getFirst().getName());
    }

    /**
     * 生成列不得追加 NULL，表达式中的字段标识符需要按表定义引用。
     */
    @Test
    public void testGeneratedColumnDdl() {
        Db2Table table = new Db2Table();
        table.setSchema("DEMO");
        table.setName("t1");

        Db2Column id = new Db2Column("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("IDENTITY");
        id.setNullable(false);

        Db2Column a = new Db2Column("a");
        a.setType("VARCHAR");
        a.setSize(255);
        a.setNullable(true);
        Db2Column b = new Db2Column("b");
        b.setType("VARCHAR");
        b.setSize(255);
        b.setNullable(true);
        Db2Column ab = new Db2Column("ab");
        ab.setType("VARCHAR");
        ab.setSize(255);
        ab.setNullable(true);
        ab.setGenerated(true);
        ab.setGeneratedExpression("concat(a,b)");

        DBTableCreateParam<Db2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id, a, b, ab)));
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, Db2TableCreateSqlGenerator.class);

        assertTrue(sql, sql.contains("GENERATED ALWAYS AS (concat(\"a\",\"b\"))"));
        assertFalse(sql, sql.contains("concat(\"a\",\"b\")) NULL"));
        assertFalse(sql, sql.contains("concat(\"a\",\"b\")) NOT NULL"));
    }

    /**
     * DB2 视图只读由查询定义推导，不能生成 Oracle 专有的只读或安全性子句。
     */
    @Test
    public void testViewDdlOmitsUnsupportedProperties() {
        Db2View view = new Db2View();
        view.setSchema("DEMO");
        view.setName("V1");
        view.setSecurityType("DEFINER");
        view.setDefinition("SELECT * FROM \"DEMO\".\"T2\" WITH READ ONLY");

        DBViewCreateParam<Db2View> createParam = new DBViewCreateParam<>(view);
        createParam.setSchema("DEMO");
        createParam.setView(view);
        String createSql = DBViewCreateSqlGenerator.generateSqlSingle(createParam, Db2ViewCreateSqlGenerator.class);
        assertTrue(createSql, createSql.startsWith("CREATE VIEW \"DEMO\".\"V1\" AS"));
        assertFalse(createSql, createSql.contains("BEQUEATH"));
        assertFalse(createSql, createSql.contains("WITH READ ONLY"));

        DBViewAlertParam<Db2View> alertParam = new DBViewAlertParam<>(view);
        alertParam.setSchema("DEMO");
        alertParam.setView(view);
        String alertSql = DBViewAlertSqlGenerator.generateSqlSingle(alertParam, Db2ViewAlertSqlGenerator.class);
        assertTrue(alertSql, alertSql.startsWith("CREATE OR REPLACE  VIEW \"DEMO\".\"V1\" AS"));
        assertFalse(alertSql, alertSql.contains("BEQUEATH"));
        assertFalse(alertSql, alertSql.contains("WITH READ ONLY"));
    }

    /**
     * 旧版表设计器默认的 SEQUENCE_TRIGGER 也必须生成 DB2 原生 IDENTITY DDL。
     */
    @Test
    public void testAutoIncrementUsesIdentityForDesignerDefault() {
        Db2Table table = new Db2Table();
        table.setSchema("DEMO");
        table.setName("t1");

        Db2Column createId = new Db2Column("id");
        createId.setType("INTEGER");
        createId.setPrimaryKey(true);
        createId.setAutoIncrement(true);
        createId.setAutoIncrementType("SEQUENCE_TRIGGER");
        createId.setNullable(false);

        DBTableCreateParam<Db2Table> createParam = new DBTableCreateParam<>(table);
        createParam.setTable(table);
        createParam.setColumns(DBColumns.of(List.of(createId)));
        String createSql = DBTableCreateSqlGenerator.generateSqlSingle(createParam, Db2TableCreateSqlGenerator.class);
        assertTrue(createSql,
                createSql.contains("GENERATED BY DEFAULT AS IDENTITY"));

        Db2Column alterId = new Db2Column("id");
        alterId.setType("INTEGER");
        alterId.setPrimaryKey(true);
        alterId.setAutoIncrement(false);
        alterId.setAutoIncrementType("SEQUENCE_TRIGGER");
        alterId.setNullable(false);
        alterId.initStatus();
        alterId.setAutoIncrement(true);

        DBTableAlertParam<Db2Table> alterParam = new DBTableAlertParam<>(table);
        alterParam.setTable(table);
        alterParam.setColumns(DBColumns.of(List.of(alterId)));
        alterParam.setIdentitySupported(true);
        List<String> alterSql = DBTableAlertSqlGenerator.generateSql(alterParam, Db2TableAlertSqlGenerator.class);
        assertFalse(alterSql.isEmpty());
        assertTrue(alterSql.getFirst(),
                alterSql.getFirst().contains("SET GENERATED BY DEFAULT AS IDENTITY"));
    }

    /**
     * DB2 修改被索引列前必须先删除依赖索引，完成列变更后再重建。
     */
    @Test
    public void testIndexesAreRecreatedAroundColumnTypeChange() {
        Db2Table table = new Db2Table();
        table.setSchema("DEMO");
        table.setName("t2");

        Db2Column id = new Db2Column("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        id.initStatus();

        Db2Column name = new Db2Column("name");
        name.setType("INTEGER");
        name.setSize(4);
        name.setNullable(true);
        name.initStatus();
        name.setType("VARCHAR");
        name.setSize(4);

        Db2Index nameIndex = new Db2Index();
        nameIndex.setName("index_1f6bf");
        nameIndex.setColumns(List.of(new DBIndexColumn("name")));
        Db2Index uniqueIndex = new Db2Index();
        uniqueIndex.setName("index_7887e");
        uniqueIndex.setUnique(true);
        uniqueIndex.setColumns(List.of(
                new DBIndexColumn("id"),
                new DBIndexColumn("name")));

        DBTableAlertParam<Db2Table> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id, name)));
        param.setIndexes(DBIndexs.of(List.of(nameIndex, uniqueIndex)));
        param.setIdentitySupported(true);
        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, Db2TableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);
        int alterIndex = sql.indexOf("ALTER TABLE \"DEMO\".\"t2\" ALTER COLUMN");

        assertTrue(sql, sql.indexOf("DROP INDEX \"DEMO\".\"index_1f6bf\"") < alterIndex);
        assertTrue(sql, sql.indexOf("DROP INDEX \"DEMO\".\"index_7887e\"") < alterIndex);
        int reorgIndex = sql.indexOf("CALL SYSPROC.ADMIN_CMD('REORG TABLE \"DEMO\".\"t2\"')");
        assertTrue(sql, reorgIndex > alterIndex);
        assertTrue(sql, reorgIndex < sql.indexOf("CREATE INDEX \"DEMO\".\"index_1f6bf\""));
        assertTrue(sql, sql.contains("CREATE INDEX \"DEMO\".\"index_1f6bf\""));
        assertTrue(sql, sql.contains("CREATE UNIQUE INDEX \"DEMO\".\"index_7887e\""));
    }

    /**
     * DB2 删除列会把表置为 REORG PENDING，重建索引前必须先整理表。
     */
    @Test
    public void testDropColumnTriggersReorgBeforeIndexCreation() {
        Db2Table table = new Db2Table();
        table.setSchema("DEMO");
        table.setName("t1");

        Db2Column c = new Db2Column("c");
        c.setType("VARCHAR");
        c.setSize(20);
        c.initStatus();

        Db2Column d1 = new Db2Column("d1");
        d1.setType("VARCHAR");
        d1.setSize(20);
        d1.initStatus();
        d1.setDeleted(true);

        Db2Index uniqueIndex = new Db2Index();
        uniqueIndex.setName("index_23d93");
        uniqueIndex.setUnique(true);
        uniqueIndex.setColumns(List.of(new DBIndexColumn("c")));
        uniqueIndex.setCreated(true);

        DBTableAlertParam<Db2Table> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(c, d1)));
        param.setIndexes(DBIndexs.of(List.of(uniqueIndex)));
        param.setIdentitySupported(true);

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(param, Db2TableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);
        int dropColumnIndex = sql.indexOf("ALTER TABLE \"DEMO\".\"t1\" DROP COLUMN \"d1\"");
        int reorgIndex = sql.indexOf("CALL SYSPROC.ADMIN_CMD('REORG TABLE \"DEMO\".\"t1\"')");
        int createIndexIndex = sql.indexOf("CREATE UNIQUE INDEX \"DEMO\".\"index_23d93\"");

        assertTrue(sql, dropColumnIndex >= 0);
        assertTrue(sql, reorgIndex > dropColumnIndex);
        assertTrue(sql, createIndexIndex > reorgIndex);
    }

    /**
     * 跨模式传输时，DDL 中源模式前缀需完整去除，避免残留 DEMO.EXPLAIN_DIAGNOSTIC 导致 -204。
     */
    @Test
    public void testRemoveSchemaHandlesCatalogVariants() {
        String definition = "CREATE FUNCTION \"DEMO\".\"F\"() RETURNS INTEGER BEGIN ATOMIC "
                + "RETURN SELECT COUNT(*) FROM DEMO.EXPLAIN_DIAGNOSTIC; END";
        String expected = "CREATE FUNCTION \"F\"() RETURNS INTEGER BEGIN ATOMIC "
                + "RETURN SELECT COUNT(*) FROM EXPLAIN_DIAGNOSTIC; END";
        assertEquals(expected, ShellDb2Util.removeSchema(definition, "DEMO"));

        // 目录 CHAR 补白与点号两侧空格
        assertEquals("CREATE TABLE \"T\" (...)",
                ShellDb2Util.removeSchema("CREATE TABLE \"DEMO   \".\"T\" (...)", "DEMO"));
        assertEquals("CREATE TABLE T (...)",
                ShellDb2Util.removeSchema("CREATE TABLE demo . T (...)", "DEMO"));

        // 无引号模式名按 DB2 规则忽略大小写
        assertEquals("CREATE TABLE T (...)",
                ShellDb2Util.removeSchema("CREATE TABLE DEMO.T (...)", "demo"));
    }

    /**
     * removeSchema 不应误伤相似模式名或列名。
     */
    @Test
    public void testRemoveSchemaDoesNotTouchSimilarNames() {
        assertEquals("CREATE TABLE \"A\".\"T\" (...)",
                ShellDb2Util.removeSchema("CREATE TABLE \"A\".\"T\" (...)", "DEMO"));
        assertEquals("CREATE TABLE a1.T (...)",
                ShellDb2Util.removeSchema("CREATE TABLE a1.T (...)", "a"));
        assertEquals("SELECT a FROM T",
                ShellDb2Util.removeSchema("SELECT a FROM T", "a"));
    }

    /**
     * 目录中的 CREATE OR REPLACE 视图定义不能再次被包一层 CREATE VIEW。
     */
    @Test
    public void testNormalizeViewDefinitionDoesNotWrapCreateStatement() {
        String catalogText = "CREATE OR REPLACE  VIEW \"v1\" AS \nSELECT * FROM COMPLEX_TYPES;";
        String expected = "CREATE OR REPLACE  VIEW \"v1\" AS \nSELECT * FROM COMPLEX_TYPES";
        assertEquals(expected, ShellDb2Helper.normalizeViewDefinition("DEMO", "v1", catalogText));

        String lowerCaseText = "create or replace view v1 as select 1 from sysibm.sysdummy1";
        assertEquals(lowerCaseText,
                ShellDb2Helper.normalizeViewDefinition("DEMO", "v1", lowerCaseText));

        assertEquals("CREATE VIEW \"DEMO\".\"v1\" AS\nSELECT * FROM COMPLEX_TYPES",
                ShellDb2Helper.normalizeViewDefinition("DEMO", "v1", "SELECT * FROM COMPLEX_TYPES"));
    }

    /**
     * DISTINCT TYPE 的来源类型不能带 SYSIBM 模式前缀（SQLCODE=-104），
     * 克隆/重命名时读取目录生成的 DDL 必须可再次执行。
     */
    @Test
    public void testDistinctTypeDefinitionUsesUnqualifiedBuiltInType() {
        String ddl = ShellDb2Helper.buildDistinctTypeDefinition(
                "DEMO", "aa_clone_12675", "VARCHAR", 10, 0);

        assertEquals("CREATE TYPE \"DEMO\".\"aa_clone_12675\" AS VARCHAR(10)", ddl);
        assertFalse(ddl, ddl.contains("SYSIBM"));
    }

    /**
     * SYSCAT.DATATYPES.LENGTH 对 DECIMAL/NUMERIC 是精度，不能按字节数减 2。
     */
    @Test
    public void testDistinctTypeDefinitionKeepsDecimalPrecision() {
        assertEquals("CREATE TYPE \"DEMO\".\"amount\" AS DECIMAL(10,2)",
                ShellDb2Helper.buildDistinctTypeDefinition("DEMO", "amount", "DECIMAL", 10, 2));
        assertEquals("CREATE TYPE \"DEMO\".\"price\" AS NUMERIC(12,0)",
                ShellDb2Helper.buildDistinctTypeDefinition("DEMO", "price", "NUMERIC", 12, 0));
        assertEquals("CREATE TYPE \"DEMO\".\"counter\" AS INTEGER",
                ShellDb2Helper.buildDistinctTypeDefinition("DEMO", "counter", "INTEGER", 0, 0));
    }

    /**
     * SYSCAT.ROUTINES.TEXT 是完整 CREATE 语句，设计页只需其中的 BEGIN ATOMIC 例程体。
     */
    @Test
    public void testExtractRoutineBodyFromCatalogDdl() {
        String catalogDdl = """
                CREATE OR REPLACE PROCEDURE "DEMO"."PX1" (IN "a" INTEGER)
                LANGUAGE SQL
                BEGIN ATOMIC
                    RETURN;
                END
                """;
        String body = ShellDb2Helper.extractRoutineBody(catalogDdl);
        assertTrue(body, body.startsWith("BEGIN ATOMIC"));
        assertTrue(body, body.contains("RETURN;"));
        assertFalse(body, body.contains("CREATE"));
        assertFalse(body, body.contains("\"a\""));
    }

    /**
     * 修改存储过程时必须使用设计页当前参数，且 OR REPLACE 只能出现一次（SQLCODE=-104）。
     */
    @Test
    public void testProcedureAlertUsesEditedParamsAndSingleOrReplace() {
        String catalogDdl = """
                CREATE OR REPLACE PROCEDURE "DEMO"."px1" (IN "a" INTEGER)
                LANGUAGE SQL
                BEGIN ATOMIC
                    RETURN;
                END
                """;
        Db2Procedure procedure = new Db2Procedure();
        procedure.setSchema("DEMO");
        procedure.setName("px1");
        procedure.setDefinition(ShellDb2Helper.extractRoutineBody(catalogDdl));

        List<Db2RoutineParam> params = new ArrayList<>();
        params.add(routineParam("a", "IN"));
        params.add(routineParam("b", "OUT"));
        params.add(routineParam("c", "IN/OUT"));
        procedure.setParams(params);

        DBProcedureAlertParam<Db2Procedure> param = new DBProcedureAlertParam<>("DEMO", "DEMO");
        param.setProcedure(procedure);
        String sql = DBProcedureAlertSqlGenerator.generateSqlSingle(param, Db2ProcedureAlertSqlGenerator.class);

        assertTrue(sql, sql.startsWith("CREATE OR REPLACE PROCEDURE \"DEMO\".\"px1\""));
        assertEquals(1, sql.toUpperCase(Locale.ROOT).split("OR REPLACE", -1).length - 1);
        assertTrue(sql, sql.contains("IN \"a\" INTEGER"));
        assertTrue(sql, sql.contains("OUT \"b\" INTEGER"));
        assertTrue(sql, sql.contains("INOUT \"c\" INTEGER"));
    }

    /**
     * 用户把完整 CREATE OR REPLACE DDL 粘到定义编辑器时，不能再补一层 OR REPLACE。
     */
    @Test
    public void testProcedureAlertKeepsExistingOrReplace() {
        Db2Procedure procedure = new Db2Procedure();
        procedure.setSchema("DEMO");
        procedure.setName("px1");
        procedure.setDefinition("CREATE OR REPLACE PROCEDURE \"DEMO\".\"px1\" (IN \"a\" INTEGER)\n"
                + "LANGUAGE SQL\nBEGIN ATOMIC\nRETURN; END");
        DBProcedureAlertParam<Db2Procedure> param = new DBProcedureAlertParam<>("DEMO", "DEMO");
        param.setProcedure(procedure);

        String sql = DBProcedureAlertSqlGenerator.generateSqlSingle(param, Db2ProcedureAlertSqlGenerator.class);
        assertEquals(1, sql.toUpperCase(Locale.ROOT).split("OR REPLACE", -1).length - 1);
    }

    private Db2RoutineParam routineParam(String name, String mode) {
        Db2RoutineParam param = new Db2RoutineParam();
        param.setName(name);
        param.setMode(mode);
        param.setType("INTEGER");
        return param;
    }
}
