package cn.oyzh.easyshell.polardb;

import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.polardb.generator.function.PolardbFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.polardb.object.PolardbFunction;
import cn.oyzh.easyshell.polardb.object.PolardbRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * PolarDB-X 函数返回值回读与保存生成回归测试。
 *
 * <p>PolarDB-X 的 {@code information_schema.PARAMETERS} 用序号 0、名称/模式均为 NULL
 * 的行表示返回值。旧实现直接跳过空名行，导致设计页返回类型不回显，保存时生成的
 * CREATE FUNCTION 缺少 RETURNS，服务端报 PXC-4500 ERR_PARSER。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class PolardbFunctionReturnParamTest {

    /**
     * PARAMETERS 返回值行应映射为可识别的返回参数并解析出类型。
     */
    @Test
    public void returnRowMappedAsReturnParam() {
        PolardbRoutineParam row = ShellPolardbClient.buildRoutineParam(
                null, null, "INT", "INT", "utf8", "utf8_general_ci");
        assertTrue("名称与模式均为空的行应判定为返回值参数", row.isReturnParam());
        assertEquals("INT", row.getType());
    }

    /**
     * DTD_IDENTIFIER 缺失时回退 DATA_TYPE，避免返回类型解析为空。
     */
    @Test
    public void dataTypeUsedWhenDtdMissing() {
        PolardbRoutineParam row = ShellPolardbClient.buildRoutineParam(
                null, null, null, "VARCHAR", "utf8", "utf8_general_ci");
        assertTrue(row.isReturnParam());
        assertEquals("VARCHAR", row.getType());
    }

    /**
     * 函数参数列表中的返回行应由 {@link cn.oyzh.fx.db.routine.DBFunction#setParams}
     * 拆到 returnParam，入参仍保留在 params 中。
     */
    @Test
    public void setParamsSplitsReturnRow() {
        PolardbRoutineParam ret = ShellPolardbClient.buildRoutineParam(
                null, null, "INT", "INT", null, null);
        PolardbRoutineParam a = ShellPolardbClient.buildRoutineParam(
                "a", "IN", "INT", "INT", null, null);
        PolardbRoutineParam b = ShellPolardbClient.buildRoutineParam(
                "b", "IN", "INT", "INT", null, null);

        PolardbFunction function = new PolardbFunction();
        function.setParams(List.of(ret, a, b));

        assertNotNull("返回值行应拆分为 returnParam", function.getReturnParam());
        assertEquals("INT", function.getReturnParam().getType());
        assertEquals("入参数量应为 2", 2, function.getParams().size());
        assertTrue(function.getParams().stream().anyMatch(p -> "a".equals(p.getName())));
        assertTrue(function.getParams().stream().anyMatch(p -> "b".equals(p.getName())));
    }

    /**
     * 回读到返回值后，修改函数生成的重建 SQL 必须包含 RETURNS 子句。
     */
    @Test
    public void alertSqlContainsReturnsWhenReturnLoaded() {
        PolardbFunction function = new PolardbFunction();
        function.setDbName("demo");
        function.setName("fn_add_clone_b0493");

        PolardbRoutineParam a = new PolardbRoutineParam();
        a.setName("a");
        a.setMode("IN");
        a.setType("INT");
        PolardbRoutineParam b = new PolardbRoutineParam();
        b.setName("b");
        b.setMode("IN");
        b.setType("INT");
        function.setParams(List.of(a, b));

        PolardbRoutineParam returnParam = new PolardbRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        function.setDefinition("RETURN a + b");

        DBFunctionAlertParam<PolardbFunction> param = new DBFunctionAlertParam<>("demo", null);
        param.setFunction(function);

        List<String> sqls = DBFunctionAlertSqlGenerator.generateSql(
                param, PolardbFunctionAlertSqlGenerator.class);
        assertEquals("修改函数应生成 DROP + CREATE 两条 SQL", 2, sqls.size());

        String create = sqls.get(1).replaceAll("\\s+", " ").toUpperCase();
        assertTrue("CREATE 语句必须包含 RETURNS INT: " + create,
                create.contains("RETURNS INT"));
        assertTrue("函数体应保留: " + create, create.contains("RETURN A + B"));
    }

    /**
     * MySQL 系方言保存前必须拦截空返回类型；其他允许 OUT/表返回的方言不拦截。
     */
    @Test
    public void validateRequiredReturnByDialect() {
        PolardbFunction missing = new PolardbFunction();
        missing.setName("fn_add_clone_b0493");
        assertNotNull("PolarDB-X 缺少返回类型应返回校验提示",
                ShellFunctionTarget.validateRequiredReturn(DBDialect.POLARDB, missing));
        assertNotNull(ShellFunctionTarget.validateRequiredReturn(DBDialect.MYSQL, missing));
        assertNotNull(ShellFunctionTarget.validateRequiredReturn(DBDialect.MARIADB, missing));

        PolardbFunction ok = new PolardbFunction();
        PolardbRoutineParam returnParam = new PolardbRoutineParam();
        returnParam.setType("INT");
        ok.setReturnParam(returnParam);
        assertNull("已设置返回类型时应通过",
                ShellFunctionTarget.validateRequiredReturn(DBDialect.POLARDB, ok));

        assertNull("PostgreSQL 允许 OUT/表函数，不应强制标量返回类型",
                ShellFunctionTarget.validateRequiredReturn(DBDialect.POSTGRESQL, missing));
    }
}
