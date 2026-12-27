package cn.oyzh.easyshell.db2;

import org.junit.Test;

import java.sql.SQLException;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 同名重载例程的 SPECIFICNAME 定位测试。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class Db2SpecificNameTest {

    @Test
    public void dropSpecificFunctionUsesSpecificName() {
        assertEquals("DROP SPECIFIC FUNCTION \"DEMO\".\"SQL261210092908720\"",
                ShellDb2Helper.buildDropSpecificRoutineSql("FUNCTION", "DEMO", "SQL261210092908720"));
    }

    @Test
    public void dropSpecificProcedureUsesSpecificName() {
        assertEquals("DROP SPECIFIC PROCEDURE \"DEMO\".\"SPEC1\"",
                ShellDb2Helper.buildDropSpecificRoutineSql("PROCEDURE", "DEMO", "SPEC1"));
    }

    @Test
    public void ensureSpecificClauseInjectsBeforeLanguageSql() {
        String ddl = """
                CREATE FUNCTION "DEMO"."func1" ("a" INTEGER)
                RETURNS SMALLINT
                LANGUAGE SQL
                BEGIN ATOMIC
                    RETURN 0; END""";
        String result = ShellDb2Helper.ensureSpecificClause(ddl, "SQL261210092908720");
        assertTrue(result.contains("RETURNS SMALLINT\nSPECIFIC \"SQL261210092908720\"\nLANGUAGE SQL"));
        // 只注入一处（头部区域只应出现一次 SPECIFIC 关键字）
        assertEquals(1, result.split("SPECIFIC", -1).length - 1);
    }

    @Test
    public void ensureSpecificClauseReplacesExistingClause() {
        String ddl = """
                CREATE OR REPLACE PROCEDURE "DEMO"."proc1" ("a" INTEGER)
                SPECIFIC "OLD_SPEC"
                LANGUAGE SQL
                BEGIN ATOMIC
                    CALL DBMS_OUTPUT.PUT_LINE('SPECIFIC'); END""";
        String result = ShellDb2Helper.ensureSpecificClause(ddl, "NEW_SPEC");
        assertTrue(result.contains("SPECIFIC \"NEW_SPEC\"\nLANGUAGE SQL"));
        assertTrue(!result.contains("OLD_SPEC"));
        // 函数体中的 SPECIFIC 字样不能被误伤
        assertTrue(result.contains("PUT_LINE('SPECIFIC')"));
    }

    @Test
    public void renameKeepsSpecificClause() {
        String ddl = """
                CREATE FUNCTION "DEMO"."func1" ("a" INTEGER)
                RETURNS SMALLINT
                SPECIFIC "SQL261210092908720"
                LANGUAGE SQL
                BEGIN ATOMIC
                    RETURN 0; END""";
        String renamed = ShellDb2Helper.renameRoutineDefinition(ddl, "FUNCTION", "func1", "func2");
        assertTrue(renamed.contains("CREATE FUNCTION \"DEMO\".\"func2\""));
        assertTrue(renamed.contains("SPECIFIC \"SQL261210092908720\""));
    }

    @Test
    public void systemRoutineNamesAreFiltered() {
        assertTrue("< 应识别为系统函数", ShellDb2Helper.isSystemRoutine("<"));
        assertTrue("VARCHAR 应识别为系统函数", ShellDb2Helper.isSystemRoutine("varchar"));
        assertTrue("EXPLAIN_* 应识别为系统函数", ShellDb2Helper.isSystemRoutine("EXPLAIN_GET_MSGS"));
        assertFalse("用户函数不应被误判", ShellDb2Helper.isSystemRoutine("FN_DOUBLE"));
        assertFalse("包含 explain 字样的用户函数不应被误判",
                ShellDb2Helper.isSystemRoutine("MY_EXPLAIN_HELPER"));
    }

    @Test
    public void ignorableDropErrorCoversAmbiguousRoutineName() {
        SQLException ambiguous = new SQLException("AMBIGUOUS ROUTINE NAME: SQLSTATE=42725", "42725", -476);
        assertTrue("DROP 遇到重载歧义应可忽略",
                ShellDb2Helper.isIgnorableDropError("DROP FUNCTION \"<\"", ambiguous));
        assertFalse("非 DROP 语句不应被忽略",
                ShellDb2Helper.isIgnorableDropError("CREATE FUNCTION \"<\"", ambiguous));
    }

    @Test
    public void ignorableDropErrorCoversDependentObject() {
        SQLException dependent = new SQLException("object in use: SQLSTATE=42917", "42917", -658);
        assertTrue("DROP 遇到对象被依赖应可忽略",
                ShellDb2Helper.isIgnorableDropError("DROP TYPE \"aa\"", dependent));
    }

    @Test
    public void dropDependencyErrorIsDetected() {
        SQLException dependent = new SQLException("object in use: SQLSTATE=42917", "42917", -658);
        assertTrue("传输删除遇到依赖应识别", ShellDb2Helper.isDropDependencyError(dependent));
        assertFalse("其他错误不应被当成依赖",
                ShellDb2Helper.isDropDependencyError(new SQLException("other", "42704", -204)));
    }

    @Test
    public void nonDropErrorIsNotIgnored() {
        SQLException dependent = new SQLException("object in use: SQLSTATE=42917", "42917", -658);
        assertFalse("CREATE 遇到对象被依赖不能当成 DROP 容错",
                ShellDb2Helper.isIgnorableDropError("CREATE TYPE \"aa\" AS INTEGER", dependent));
    }

    @Test
    public void removeSpecificClauseDropsHeaderOnly() {
        // 克隆需移除头部的 SPECIFIC（否则 -456 冲突），但函数体里的同名字符串不能被误伤
        String ddl = """
                CREATE FUNCTION "DEMO"."func1" ("a" INTEGER)
                RETURNS SMALLINT
                SPECIFIC "SQL261210092908720"
                LANGUAGE SQL
                BEGIN ATOMIC
                    CALL DBMS_OUTPUT.PUT_LINE('SPECIFIC'); RETURN 0; END""";
        String result = ShellDb2Helper.removeSpecificClause(ddl);
        assertTrue(!result.contains("SPECIFIC \"SQL261210092908720\""));
        assertTrue(result.contains("RETURNS SMALLINT"));
        assertTrue(result.contains("LANGUAGE SQL"));
        assertTrue(result.contains("PUT_LINE('SPECIFIC')"));
    }
}
