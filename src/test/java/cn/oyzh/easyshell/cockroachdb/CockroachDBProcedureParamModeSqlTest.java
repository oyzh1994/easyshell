package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.easyshell.cockroachdb.generator.procedure.CockroachDBProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.generator.procedure.CockroachDBProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBProcedure;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRoutineParam;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CockroachDB 存储过程参数模式 DDL 测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBProcedureParamModeSqlTest {

    @Test
    public void outParameterIsPreservedAndExcludedFromDropSignature() {
        CockroachDBProcedure procedure = new CockroachDBProcedure();
        procedure.setSchema("demo");
        procedure.setName("px1");
        procedure.setDefinition("");
        procedure.setParams(List.of(
                param("a", "INT", "IN"),
                param("b", "BIGINT", "OUT"),
                param("c", "VARCHAR", "INOUT")
        ));

        DBProcedureCreateParam<CockroachDBProcedure> createParam =
                new DBProcedureCreateParam<>("demo", null);
        createParam.setProcedure(procedure);
        String createSql = DBProcedureCreateSqlGenerator.generateSqlSingle(
                createParam, CockroachDBProcedureCreateSqlGenerator.class);

        // CockroachDB 存储过程支持独立 OUT 参数，不能退化成 INOUT
        assertTrue(createSql, createSql.contains("IN \"a\" INT"));
        assertTrue(createSql, createSql.contains("OUT \"b\" BIGINT"));
        assertTrue(createSql, createSql.contains("INOUT \"c\" VARCHAR"));
        assertFalse(createSql, createSql.contains("INOUT \"b\" BIGINT"));

        DBProcedureAlertParam<CockroachDBProcedure> alertParam =
                new DBProcedureAlertParam<>("demo", null);
        alertParam.setProcedure(procedure);
        String alertSql = DBProcedureAlertSqlGenerator.generateSqlSingle(
                alertParam, CockroachDBProcedureAlertSqlGenerator.class);

        assertTrue(alertSql, alertSql.contains("OUT \"b\" BIGINT"));
        // OUT 参数不参与 CockroachDB 过程身份签名，删除旧签名时只带输入/输出双向参数
        assertTrue(alertSql, alertSql.contains("DROP PROCEDURE IF EXISTS \"demo\".\"px1\"(INT, VARCHAR)"));
        assertFalse(alertSql, alertSql.contains("(INT, BIGINT, VARCHAR)"));
    }

    private static CockroachDBRoutineParam param(String name, String type, String mode) {
        CockroachDBRoutineParam param = new CockroachDBRoutineParam();
        param.setName(name);
        param.setType(type);
        param.setMode(mode);
        param.setFunctionParam(false);
        return param;
    }
}
