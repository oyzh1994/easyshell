package cn.oyzh.easyshell.oceanbase;

import cn.oyzh.easyshell.oceanbase.generator.function.OceanbaseFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.oceanbase.generator.function.OceanbaseFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseFunction;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * OceanBase 函数 DDL 生成测试。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class OceanbaseFunctionDdlTest {

    @Test
    public void alertUsesFunctionScopeAndDropBeforeCreate() {
        OceanbaseFunction function = sampleFunction("fn_clone");
        DBFunctionAlertParam<OceanbaseFunction> param = new DBFunctionAlertParam<>("", null);
        param.setFunction(function);

        List<String> sqlList = DBFunctionAlertSqlGenerator.generateSql(
                param, OceanbaseFunctionAlertSqlGenerator.class);

        assertEquals(2, sqlList.size());
        assertTrue(sqlList.get(0), sqlList.get(0).startsWith("DROP FUNCTION IF EXISTS `demo`.`fn_clone`"));
        assertTrue(sqlList.get(1), sqlList.get(1).startsWith("CREATE"));
        assertTrue(sqlList.get(1), sqlList.get(1).contains("FUNCTION `demo`.`fn_clone`"));
        String createSql = sqlList.get(1).replaceAll("\\s+", " ");
        assertTrue(createSql, createSql.contains("`a` INT"));
        assertTrue(createSql, createSql.contains("`c` BIGINT"));
        assertTrue(createSql, createSql.contains("`d` BIGINT"));
        assertFalse(createSql, createSql.contains("OUT"));
        assertFalse(createSql, createSql.contains("INOUT"));
        assertTrue(createSql, createSql.contains("RETURNS INT"));
        assertTrue(createSql, createSql.contains("RETURN a + 1"));
    }

    @Test
    public void createFallsBackToFunctionScope() {
        OceanbaseFunction function = sampleFunction("fn_new");
        DBFunctionCreateParam<OceanbaseFunction> param = new DBFunctionCreateParam<>(null, null);
        param.setFunction(function);

        String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(
                param, OceanbaseFunctionCreateSqlGenerator.class);

        assertTrue(sql, sql.contains("FUNCTION `demo`.`fn_new`"));
    }

    private static OceanbaseFunction sampleFunction(String name) {
        OceanbaseRoutineParam in = param("a", "INT", "IN");
        // 模拟旧版本界面或历史元数据残留的非法函数参数模式，生成 DDL 时必须剥离。
        OceanbaseRoutineParam out = param("c", "BIGINT", "OUT");
        OceanbaseRoutineParam inout = param("d", "BIGINT", "INOUT");

        OceanbaseRoutineParam returnParam = new OceanbaseRoutineParam();
        returnParam.setType("INT");

        OceanbaseFunction function = new OceanbaseFunction();
        function.setDbName("demo");
        function.setName(name);
        function.setParams(List.of(in, out, inout));
        function.setReturnParam(returnParam);
        function.setDefinition("RETURN a + 1");
        return function;
    }

    private static OceanbaseRoutineParam param(String name, String type, String mode) {
        OceanbaseRoutineParam param = new OceanbaseRoutineParam();
        param.setName(name);
        param.setType(type);
        param.setFunctionParam(true);
        param.setMode(mode);
        return param;
    }
}
