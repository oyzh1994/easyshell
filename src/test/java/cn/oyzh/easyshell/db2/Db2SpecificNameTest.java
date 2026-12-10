package cn.oyzh.easyshell.db2;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * DB2 同名重载例程的 SPECIFICNAME 定位测试。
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
