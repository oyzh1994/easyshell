package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.generator.sequence.Db2SequenceCreateSqlGenerator;
import cn.oyzh.easyshell.db2.index.Db2Index;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.sequence.Db2CreateSequenceParam;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import org.junit.Test;

import java.math.BigInteger;
import java.sql.SQLException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * DB2 序列与触发器 DDL 语法测试
 * <p>
 * 校验生成的语句符合 DB2 LUW 语法，不包含 Oracle 专有写法。
 *
 * @since 2026-11-29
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

        Db2CreateSequenceParam param = new Db2CreateSequenceParam();
        param.setSequence(sequence);
        String sql = Db2SequenceCreateSqlGenerator.generateSqlSingle(param);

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
        assertEquals("DEMO", ShellDb2Helper.trimName("DEMO    "));
        assertEquals("INTEGER", ShellDb2Helper.trimName("INTEGER   "));
        assertNull(ShellDb2Helper.trimName(null));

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
        // 类型统一大写并去除补白
        assertEquals("VARCHAR", column.getType());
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
}
