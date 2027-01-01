package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.easyshell.cockroachdb.generator.function.CockroachDBFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.function.CockroachDBFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBFunction;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRoutineParam;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CockroachDB 函数安全类型解析与特征 DDL 测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBFunctionFeatureSqlTest {

    @Test
    public void securityTypePrefersCreateDefinitionOverCatalogFlag() {
        String definer = "CREATE FUNCTION demo.f()\n\tRETURNS INT8\n\tLANGUAGE plpgsql\n\tSECURITY DEFINER\n\tAS $$\n\tBEGIN\n\tRETURN 1;\n\tEND;\n$$";
        // pg_proc.prosecdef 在 CockroachDB 中恒为 false，SECURITY DEFINER 必须从创建定义解析
        assertEquals("DEFINER", ShellCockroachDBHelper.parseSecurityType(definer, false));

        String invoker = "CREATE FUNCTION demo.f()\n\tRETURNS INT8\n\tLANGUAGE plpgsql\n\tSECURITY INVOKER\n\tAS $$\n\tBEGIN\n\tRETURN 1;\n\tEND;\n$$";
        assertEquals("INVOKER", ShellCockroachDBHelper.parseSecurityType(invoker, true));

        // 函数体里的同名文本不能误判安全类型
        String bodyMentionsDefiner = "CREATE FUNCTION demo.f()\n\tLANGUAGE plpgsql\n\tSECURITY INVOKER\n\tAS $$\nBEGIN\nSECURITY DEFINER\nEND;\n$$";
        assertEquals("INVOKER", ShellCockroachDBHelper.parseSecurityType(bodyMentionsDefiner, false));

        // 无创建定义时才回退目录标志
        assertEquals("DEFINER", ShellCockroachDBHelper.parseSecurityType(null, true));
        assertEquals("INVOKER", ShellCockroachDBHelper.parseSecurityType("", false));
    }

    @Test
    public void generatedSqlSupportsOnlyCockroachDBClauses() {
        CockroachDBFunction function = function("DEFINER", "IMMUTABLE,STRICT");
        DBFunctionCreateParam<CockroachDBFunction> createParam = new DBFunctionCreateParam<>("demo", null);
        createParam.setFunction(function);
        String createSql = DBFunctionCreateSqlGenerator.generateSqlSingle(
                createParam, CockroachDBFunctionCreateSqlGenerator.class);
        assertTrue(createSql, createSql.contains("SECURITY DEFINER"));
        assertTrue(createSql, createSql.contains("\nIMMUTABLE"));
        assertTrue(createSql, createSql.contains("\nSTRICT"));
        assertFalse(createSql, createSql.contains("PARALLEL"));

        DBFunctionAlertParam<CockroachDBFunction> alertParam = new DBFunctionAlertParam<>("demo", null);
        alertParam.setFunction(function);
        String alertSql = DBFunctionAlertSqlGenerator.generateSqlSingle(
                alertParam, CockroachDBFunctionAlertSqlGenerator.class);
        assertTrue(alertSql, alertSql.contains("SECURITY DEFINER"));
        assertTrue(alertSql, alertSql.contains("\nIMMUTABLE"));
        assertTrue(alertSql, alertSql.contains("\nSTRICT"));
        assertFalse(alertSql, alertSql.contains("PARALLEL"));

        // 旧数据/外部传入的 PARALLEL_ENABLE、COST、ROWS 也不能再生成 CockroachDB 无法解析的子句
        CockroachDBFunction legacy = function("INVOKER", "PARALLEL_ENABLE,COST 100,ROWS 10,VOLATILE");
        DBFunctionCreateParam<CockroachDBFunction> legacyCreateParam = new DBFunctionCreateParam<>("demo", null);
        legacyCreateParam.setFunction(legacy);
        String legacyCreateSql = DBFunctionCreateSqlGenerator.generateSqlSingle(
                legacyCreateParam, CockroachDBFunctionCreateSqlGenerator.class);
        assertFalse(legacyCreateSql, legacyCreateSql.contains("PARALLEL"));
        assertFalse(legacyCreateSql, legacyCreateSql.contains("COST"));
        assertFalse(legacyCreateSql, legacyCreateSql.contains("ROWS"));
        assertTrue(legacyCreateSql, legacyCreateSql.contains("\nVOLATILE"));

        DBFunctionAlertParam<CockroachDBFunction> legacyAlertParam = new DBFunctionAlertParam<>("demo", null);
        legacyAlertParam.setFunction(legacy);
        String legacyAlertSql = DBFunctionAlertSqlGenerator.generateSqlSingle(
                legacyAlertParam, CockroachDBFunctionAlertSqlGenerator.class);
        assertFalse(legacyAlertSql, legacyAlertSql.contains("PARALLEL"));
        assertFalse(legacyAlertSql, legacyAlertSql.contains("COST"));
        assertFalse(legacyAlertSql, legacyAlertSql.contains("ROWS"));
        assertTrue(legacyAlertSql, legacyAlertSql.contains("\nVOLATILE"));
    }

    private static CockroachDBFunction function(String securityType, String characteristic) {
        CockroachDBFunction function = new CockroachDBFunction();
        function.setSchema("demo");
        function.setName("func1");
        function.setDefinition("BEGIN\nRETURN 1;\nEND;");
        function.setSecurityType(securityType);
        function.setCharacteristic(characteristic);
        CockroachDBRoutineParam returnParam = new CockroachDBRoutineParam();
        returnParam.setType("integer");
        function.setReturnParam(returnParam);
        return function;
    }
}
