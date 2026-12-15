package cn.oyzh.easyshell.oracle;

import cn.oyzh.easyshell.oracle.generator.function.OracleFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.function.OracleFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;

/**
 * Oracle 函数高级特征 SQL 生成测试。
 *
 * <p>用户日志：设计页勾选全部特征保存克隆函数，Oracle 报 PLS-00630 / PLS-00999。
 * Oracle 11g/23c 真库验证：PIPELINED 必须有集合返回类型；RESULT_CACHE 不能用于
 * 管道函数，也不能用于含 OUT/IN OUT 参数的子程序；AGGREGATE 不是普通函数特征。
 * 本测试锁定两个生成器对必然失败组合的离线兜底裁剪。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class OracleFunctionCharacteristicTest {

    /**
     * 标量返回 + PIPELINED：PIPELINED 必须裁掉，RESULT_CACHE 仍合法。
     */
    @Test
    public void scalarReturnDropsPipelinedButKeepsResultCache() {
        String create = createSql("PARALLEL_ENABLE,PIPELINED,DETERMINISTIC,RESULT_CACHE", "NUMBER", List.of());
        String alert = alertSql("PIPELINED,PARALLEL_ENABLE,RESULT_CACHE,DETERMINISTIC", "NUMBER", List.of());
        for (String sql : new String[]{create, alert}) {
            assertFalse("标量返回不得生成 PIPELINED:\n" + sql, sql.contains("PIPELINED"));
            assertTrue("标量函数 RESULT_CACHE 应保留:\n" + sql, sql.contains("RESULT_CACHE"));
            assertTrue(sql, sql.contains("PARALLEL_ENABLE") && sql.contains("DETERMINISTIC"));
        }
    }

    /**
     * OUT 参数 + RESULT_CACHE：RESULT_CACHE 必须裁掉。
     */
    @Test
    public void outParamDropsResultCache() {
        OracleRoutineParam out = param("P_OUT", "NUMBER", "OUT");
        String create = createSql("RESULT_CACHE,PARALLEL_ENABLE", "NUMBER", List.of(out));
        String alert = alertSql("PARALLEL_ENABLE,RESULT_CACHE", "NUMBER", List.of(out));
        for (String sql : new String[]{create, alert}) {
            assertFalse("OUT 参数不得生成 RESULT_CACHE:\n" + sql, sql.contains("RESULT_CACHE"));
            assertTrue(sql, sql.contains("PARALLEL_ENABLE"));
        }
    }

    /**
     * 集合返回 + PIPELINED + RESULT_CACHE：保留 PIPELINED，裁掉 RESULT_CACHE。
     */
    @Test
    public void collectionReturnKeepsPipelinedDropsResultCache() {
        String create = createSql("PIPELINED,PARALLEL_ENABLE,DETERMINISTIC,RESULT_CACHE",
                "SYS.ODCINUMBERLIST", List.of());
        String alert = alertSql("RESULT_CACHE,PIPELINED,PARALLEL_ENABLE",
                "SYS.ODCINUMBERLIST", List.of());
        for (String sql : new String[]{create, alert}) {
            assertTrue("集合返回应保留 PIPELINED:\n" + sql, sql.contains("\nPIPELINED"));
            assertFalse("管道函数不得生成 RESULT_CACHE:\n" + sql, sql.contains("RESULT_CACHE"));
        }
    }

    /**
     * AGGREGATE 不是普通函数特征，两个生成器都不输出。
     */
    @Test
    public void aggregateIsNeverEmitted() {
        String create = createSql("AGGREGATE,PARALLEL_ENABLE", "NUMBER", List.of());
        String alert = alertSql("PARALLEL_ENABLE,AGGREGATE", "NUMBER", List.of());
        for (String sql : new String[]{create, alert}) {
            assertFalse("AGGREGATE 不应生成:\n" + sql, sql.contains("AGGREGATE"));
            assertTrue(sql, sql.contains("PARALLEL_ENABLE"));
        }
    }

    /**
     * 设计页「新建函数」同名保存：create 生成器必须使用 CREATE OR REPLACE。
     * 裸 CREATE FUNCTION 在同名对象已存在时报 ORA-00955，用户无法沿用同名覆盖保存。
     */
    @Test
    public void createGeneratorUsesReplaceForExistingName() {
        String create = createSql("DETERMINISTIC", "NUMBER", List.of());
        assertTrue("新建函数必须用 CREATE OR REPLACE，避免同名保存报 ORA-00955:\n" + create,
                create.trim().startsWith("CREATE OR REPLACE FUNCTION "));
    }

    /**
     * 设计页选 BIGINT 作为返回值/参数：Oracle DDL 能执行但 PL/SQL 编译 INVALID
     * （PLS-00201），生成器必须映射为无精度 NUMBER（PL/SQL 签名不接受 NUMBER(19)）。
     */
    @Test
    public void bigintReturnAndParamMapToPlSqlType() {
        OracleRoutineParam bigintParam = param("P_BIG", "BIGINT", "IN");
        String create = createSql("DETERMINISTIC", "BIGINT", List.of(bigintParam));
        String alert = alertSql("DETERMINISTIC", "BIGINT", List.of(bigintParam));
        for (String sql : new String[]{create, alert}) {
            assertFalse("Oracle PL/SQL 不认 BIGINT，生成 SQL 不得残留:\n" + sql, sql.contains("BIGINT"));
            // PL/SQL 例程签名不接受 NUMBER(19) 这种受约束类型，只能是无精度 NUMBER。
            assertTrue("BIGINT 返回值应映射为 NUMBER:\n" + sql, sql.contains("RETURN NUMBER"));
            assertFalse("PL/SQL 例程签名不得带 NUMBER 精度:\n" + sql, sql.contains("NUMBER("));
            assertTrue("BIGINT 参数应映射为 NUMBER:\n" + sql, sql.contains("\"P_BIG\" IN  NUMBER"));
        }
    }

    /**
     * JSON 同样是 SQL 侧类型，Oracle 例程签名需改用 CLOB。
     */
    @Test
    public void jsonReturnMapsToClob() {
        String create = createSql("DETERMINISTIC", "JSON", List.of());
        String alert = alertSql("DETERMINISTIC", "JSON", List.of());
        for (String sql : new String[]{create, alert}) {
            assertFalse("Oracle PL/SQL 不认 JSON 返回类型:\n" + sql, sql.contains("RETURN JSON"));
            assertTrue("JSON 返回值应映射为 CLOB:\n" + sql, sql.contains("RETURN CLOB"));
        }
    }

    /**
     * 未知返回类型不擅自裁剪 PIPELINED，交给真库元数据归一化判定。
     */
    @Test
    public void unknownReturnTypeKeepsPipelinedForOfflinePreview() {
        String sql = createSql("PIPELINED,DETERMINISTIC", "QA_NUM_LIST", List.of());
        assertTrue(sql, sql.contains("\nPIPELINED"));
        assertTrue(sql, sql.contains("DETERMINISTIC"));
    }

    private static String createSql(String characteristic, String returnType, List<OracleRoutineParam> params) {
        DBFunctionCreateParam<OracleFunction> param = new DBFunctionCreateParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setFunction(function(characteristic, returnType, params));
        return DBFunctionCreateSqlGenerator.generateSqlSingle(param, OracleFunctionCreateSqlGenerator.class);
    }

    private static String alertSql(String characteristic, String returnType, List<OracleRoutineParam> params) {
        DBFunctionAlertParam<OracleFunction> param = new DBFunctionAlertParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setFunction(function(characteristic, returnType, params));
        return DBFunctionAlertSqlGenerator.generateSqlSingle(param, OracleFunctionAlertSqlGenerator.class);
    }

    private static OracleFunction function(String characteristic, String returnType, List<OracleRoutineParam> params) {
        OracleFunction function = new OracleFunction();
        function.setSchema("DEMO");
        function.setName("FN_FEATURE");
        function.setCharacteristic(characteristic);
        function.setParams(params);
        OracleRoutineParam ret = new OracleRoutineParam();
        ret.setType(returnType);
        function.setReturnParam(ret);
        function.setDefinition("BEGIN RETURN 1; END;");
        return function;
    }

    private static OracleRoutineParam param(String name, String type, String mode) {
        OracleRoutineParam param = new OracleRoutineParam();
        param.setName(name);
        param.setType(type);
        param.setMode(mode);
        return param;
    }
}
