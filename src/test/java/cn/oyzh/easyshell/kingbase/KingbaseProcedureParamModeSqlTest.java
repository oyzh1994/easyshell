package cn.oyzh.easyshell.kingbase;

import cn.oyzh.easyshell.kingbase.generator.procedure.KingbaseProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.procedure.KingbaseProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.object.KingbaseProcedure;
import cn.oyzh.easyshell.kingbase.object.KingbaseRoutineParam;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Kingbase 存储过程参数模式 DDL 测试。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class KingbaseProcedureParamModeSqlTest {

    @Test
    public void unsupportedOutParameterIsGeneratedAsInout() {
        KingbaseProcedure procedure = new KingbaseProcedure();
        procedure.setSchema("demo");
        procedure.setName("px1");
        procedure.setDefinition("");
        procedure.setParams(List.of(
                param("a", "INT", "IN"),
                param("b", "BIGINT", "OUT"),
                param("c", "VARCHAR", "INOUT")
        ));

        DBProcedureCreateParam<KingbaseProcedure> createParam =
                new DBProcedureCreateParam<>("demo", null);
        createParam.setProcedure(procedure);
        String createSql = DBProcedureCreateSqlGenerator.generateSqlSingle(
                createParam, KingbaseProcedureCreateSqlGenerator.class);

        assertTrue(createSql, createSql.contains("IN \"a\" INT"));
        assertTrue(createSql, createSql.contains("INOUT \"b\" BIGINT"));
        assertTrue(createSql, createSql.contains("INOUT \"c\" VARCHAR"));
        assertFalse(createSql, createSql.contains("\nOUT \"b\" BIGINT"));

        DBProcedureAlertParam<KingbaseProcedure> alertParam =
                new DBProcedureAlertParam<>("demo", null);
        alertParam.setProcedure(procedure);
        String alertSql = DBProcedureAlertSqlGenerator.generateSqlSingle(
                alertParam, KingbaseProcedureAlertSqlGenerator.class);

        assertTrue(alertSql, alertSql.contains("INOUT \"b\" BIGINT"));
        // INOUT 属于过程输入签名，删除重建时必须携带 BIGINT。
        assertTrue(alertSql, alertSql.contains("(INT, BIGINT, VARCHAR)"));
        assertFalse(alertSql, alertSql.contains("\nOUT \"b\" BIGINT"));
    }

    private static KingbaseRoutineParam param(String name, String type, String mode) {
        KingbaseRoutineParam param = new KingbaseRoutineParam();
        param.setName(name);
        param.setType(type);
        param.setMode(mode);
        param.setFunctionParam(false);
        return param;
    }
}
