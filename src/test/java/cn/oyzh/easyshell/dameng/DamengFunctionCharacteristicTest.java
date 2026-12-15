package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.function.DamengFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.function.DamengFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;

/**
 * 达梦函数高级特征 SQL 生成测试。
 *
 * <p>用户日志：函数设计页勾选 5 个特征后保存，达梦在 {@code PARALLEL_ENABLE} 处报
 * “语法分析出错”。真库验证结论：</p>
 * <ul>
 *   <li>{@code PARALLEL_ENABLE}/{@code DETERMINISTIC}/{@code AUTHID}/{@code RESULT_CACHE}
 *       单独及组合均支持；</li>
 *   <li>{@code PIPELINED} 支持，但必须是特征列表中最后一个（紧邻 AS），
 *       否则后在面的关键字处解析失败；</li>
 *   <li>{@code AGGREGATE} 达梦普通标量函数不支持，须从设计页去除且不生成。</li>
 * </ul>
 * 本测试锁定生成器的特征输出顺序与 AGGREGATE 剔除。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengFunctionCharacteristicTest {

    /**
     * 全部合法特征 + AGGREGATE：AUTHID 之后依次 RESULT_CACHE、PIPELINED，AGGREGATE 不出现。
     */
    @Test
    public void alertGeneratorOrdersPipelinedLastAndDropsAggregate() {
        String sql = alertSql("PARALLEL_ENABLE,AGGREGATE,PIPELINED,DETERMINISTIC,RESULT_CACHE", "DEFINER");
        assertFeatureOrder(sql);
    }

    @Test
    public void createGeneratorOrdersPipelinedLastAndDropsAggregate() {
        String sql = createSql("RESULT_CACHE,AGGREGATE,DETERMINISTIC,PIPELINED,PARALLEL_ENABLE", "INVOKER");
        assertFeatureOrder(sql);
    }

    /**
     * 页面改造后 characteristic 由 4 个复选框拼成（无 AGGREGATE），顺序任意也应规范化输出。
     */
    @Test
    public void characteristicFromPanelIsNormalized() {
        String sql = alertSql("PARALLEL_ENABLE,PIPELINED,DETERMINISTIC,RESULT_CACHE", "DEFINER");
        assertFeatureOrder(sql);
    }

    /**
     * 设计页「新建函数」同名保存：create 生成器必须使用 CREATE OR REPLACE。
     * 裸 CREATE FUNCTION 在同名对象已存在时报「对象已存在」，与 alert 路径行为不一致。
     */
    @Test
    public void createGeneratorUsesReplaceForExistingName() {
        String create = createSql("DETERMINISTIC", "INVOKER");
        assertTrue("新建函数必须用 CREATE OR REPLACE，避免同名保存被拒:\n" + create,
                create.trim().startsWith("CREATE OR REPLACE FUNCTION "));
    }

    /**
     * PIPELINED 单独存在时仍应紧邻 AS 之前。
     */
    @Test
    public void pipelinedAlonePrecedesAs() {
        String sql = alertSql("PIPELINED", null);
        int pipelined = sql.indexOf("PIPELINED");
        int as = sql.lastIndexOf("\nAS");
        assertTrue(sql, pipelined >= 0 && as > pipelined);
    }

    /**
     * PIPELINED 只影响特征输出，不得裁剪函数参数，否则保存后回读会表现为参数丢失。
     */
    @Test
    public void pipelinedFunctionKeepsParamsInSql() {
        DamengFunction function = function("PARALLEL_ENABLE,PIPELINED,DETERMINISTIC,RESULT_CACHE", "DEFINER");
        DamengRoutineParam param = new DamengRoutineParam();
        param.setName("P_IN");
        param.setMode("IN");
        param.setType("INT");
        function.setParams(List.of(param));
        DBFunctionAlertParam<DamengFunction> alert = new DBFunctionAlertParam<>(null, "DEMO");
        alert.setSchema("DEMO");
        alert.setFunction(function);
        String sql = DBFunctionAlertSqlGenerator.generateSqlSingle(alert, DamengFunctionAlertSqlGenerator.class);
        assertTrue("PIPELINED 函数不得丢失参数:\n" + sql,
                sql.replaceAll("\\s+", " ").contains("\"P_IN\" IN INT"));
    }

    /**
     * 达梦 PIPELINED 函数返回值名称不一定是 V_RET，按 position=0 + OUT 识别。
     */
    @Test
    public void returnParamRecognitionDoesNotDependOnName() {
        DamengRoutineParam param = new DamengRoutineParam();
        param.setName("RETURN_VALUE");
        param.setMode("OUT");
        param.setPosition(0);
        assertTrue("position=0 且 OUT 应识别为返回值", param.isReturnParam());
        param.setPosition(1);
        assertFalse("普通参数不得识别为返回值", param.isReturnParam());
    }

    /**
     * 达梦 PIPELINED 函数不在 ALL_ARGUMENTS 登记参数，DDL 回退解析必须恢复参数与返回值。
     */
    @Test
    public void parsePipelinedDdlRestoresParamsAndReturn() {
        String ddl = """
                CREATE OR REPLACE FUNCTION "DEMO"."FN_PIPE" (
                "P_IN" IN  INT ,
                "P_NAME" IN VARCHAR2(20)
                )
                RETURN  INT
                PARALLEL_ENABLE
                PIPELINED
                AS
                BEGIN RETURN P_IN; END;
                """;
        List<DamengRoutineParam> params = ShellDamengClient.parseFunctionParamsFromDdl(ddl);
        assertEquals(3, params.size());
        assertEquals("P_IN", params.get(0).getName());
        assertEquals("IN", params.get(0).getMode());
        assertEquals("INT", params.get(0).getType());
        assertEquals("VARCHAR2(20)", params.get(1).getType());
        assertTrue(params.get(2).isReturnParam());
        assertEquals("INT", params.get(2).getType());
    }

    /**
     * 参数查询需兼容 PIPELINED 函数的字典表示，并按对象类型隔离同名包。
     */
    @Test
    public void routineParamQuerySupportsPipelinedMetadata() throws IOException {
        String source = Files.readString(Paths.get(
                "src/main/java/cn/oyzh/easyshell/dameng/ShellDamengClient.java"));
        assertTrue("参数查询需兼容 PIPELINED 的 PACKAGE_NAME",
                source.contains("(A.PACKAGE_NAME IS NULL OR A.PACKAGE_NAME = A.OBJECT_NAME)"));
        assertTrue("参数查询需按 OBJECT_TYPE 隔离同名对象",
                source.contains("A.OBJECT_ID IN"));
    }

    private static void assertFeatureOrder(String sql) {
        assertFalse("AGGREGATE 不应生成（达梦普通标量函数不支持）", sql.contains("AGGREGATE"));
        int parallel = sql.indexOf("PARALLEL_ENABLE");
        int deterministic = sql.indexOf("DETERMINISTIC");
        int authid = sql.indexOf("AUTHID");
        int resultCache = sql.indexOf("RESULT_CACHE");
        int pipelined = sql.indexOf("PIPELINED");
        int as = sql.lastIndexOf("\nAS");
        assertTrue(sql, parallel >= 0);
        assertTrue("PARALLEL_ENABLE 须在 DETERMINISTIC 之前", parallel < deterministic);
        assertTrue("DETERMINISTIC 须在 AUTHID 之前", deterministic < authid);
        assertTrue("AUTHID 须在 RESULT_CACHE 之前", authid < resultCache);
        assertTrue("RESULT_CACHE 须在 PIPELINED 之前", resultCache < pipelined);
        assertTrue("PIPELINED 必须紧邻 AS（最后一个特征）", as > pipelined);
        // PIPELINED 与 AS 之间不得有其它特征关键字
        String tail = sql.substring(pipelined + "PIPELINED".length(), as);
        assertFalse(tail, tail.contains("PARALLEL") || tail.contains("DETERMINISTIC")
                || tail.contains("AUTHID") || tail.contains("RESULT_CACHE"));
    }

    private static DamengFunction function(String characteristic, String securityType) {
        DamengFunction function = new DamengFunction();
        function.setSchema("DEMO");
        function.setName("FN_FEATURE");
        function.setCharacteristic(characteristic);
        function.setSecurityType(securityType);
        function.setDefinition("BEGIN RETURN 1; END;");
        return function;
    }

    private static String alertSql(String characteristic, String securityType) {
        DBFunctionAlertParam<DamengFunction> param = new DBFunctionAlertParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setFunction(function(characteristic, securityType));
        return DBFunctionAlertSqlGenerator.generateSqlSingle(param, DamengFunctionAlertSqlGenerator.class);
    }

    private static String createSql(String characteristic, String securityType) {
        DBFunctionCreateParam<DamengFunction> param = new DBFunctionCreateParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setFunction(function(characteristic, securityType));
        return DBFunctionCreateSqlGenerator.generateSqlSingle(param, DamengFunctionCreateSqlGenerator.class);
    }
}
