package cn.oyzh.easyshell.db.routine;

import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.fx.db.routine.ShellDBParamModeComboBox;
import cn.oyzh.easyshell.kingbase.object.KingbaseRoutineParam;
import cn.oyzh.easyshell.mariadb.generator.function.MariadbFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.generator.function.MariadbFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.mariadb.object.MariadbFunction;
import cn.oyzh.easyshell.mariadb.object.MariadbRoutineParam;
import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;

/**
 * 函数参数模式能力矩阵测试：
 * MySQL、SQL Server 函数仅支持 IN；MariaDB 10.8+、DB2 SQL 标量函数、Oracle、
 * PostgreSQL、达梦函数支持 OUT/INOUT，设计页模式下拉不得被锁成仅 IN。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class FunctionParamModeTest {

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void functionParamModesFollowDialectCapabilities() throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                // MySQL/OceanBase/SQL Server 函数参数始终 IN，且下拉禁用
                assertMode(new MysqlRoutineParam(), "OUT", "IN", List.of("IN"), true);
                assertMode(new OceanbaseRoutineParam(), "OUT", "IN", List.of("IN"), true);
                assertMode(new SqlServerRoutineParam(), "OUT", "IN", List.of("IN"), true);

                // MariaDB 10.8+ 函数参数支持 IN/OUT/INOUT
                assertMode(new MariadbRoutineParam(), "OUT", "OUT",
                        List.of("IN", "OUT", "INOUT"), false);

                // DB2 编译型 SQL 标量函数支持 IN/OUT/INOUT（界面选项为 IN/OUT）
                assertMode(new Db2RoutineParam(), "IN/OUT", "IN/OUT",
                        List.of("IN", "OUT", "IN/OUT"), false);

                // Oracle/达梦使用 IN/OUT 表达双向；PostgreSQL 使用 INOUT
                assertMode(new OracleRoutineParam(), "IN/OUT", "IN/OUT",
                        List.of("IN", "OUT", "IN/OUT"), false);
                assertMode(new DamengRoutineParam(), "IN/OUT", "IN/OUT",
                        List.of("IN", "OUT", "IN/OUT"), false);
                assertMode(new PostgresqlRoutineParam(), "INOUT", "INOUT",
                        List.of("IN", "OUT", "INOUT"), false);

                // PostgreSQL/Kingbase 存储过程不支持独立 OUT，界面仅提供 IN/INOUT，
                // 历史 OUT 状态按数据库提示兼容为 INOUT。
                assertProcedureMode(new PostgresqlRoutineParam(), "OUT", "INOUT",
                        List.of("IN", "INOUT"));
                assertProcedureMode(new KingbaseRoutineParam(), "OUT", "INOUT",
                        List.of("IN", "INOUT"));
            } catch (Throwable t) {
                failure.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FX 任务超时", latch.await(20, TimeUnit.SECONDS));
        if (failure.get() instanceof Error error) {
            throw error;
        }
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
    }

    private static void assertMode(ShellDBRoutineParamBase param, String initialMode,
                                   String expectedMode, List<String> expectedItems, boolean disabled) {
        param.setName("p");
        param.setType("INTEGER");
        param.setMode(initialMode);
        param.setFunctionParam(true);
        assertEquals("Function param mode", expectedMode, param.getMode());
        ShellDBParamModeComboBox control = param.getModeControl();
        assertEquals("Mode items", expectedItems, List.copyOf(control.getItems()));
        assertEquals("Mode disabled", disabled, control.isDisable());
    }

    private static void assertProcedureMode(ShellDBRoutineParamBase param, String initialMode,
                                            String expectedMode, List<String> expectedItems) {
        param.setName("p");
        param.setType("INTEGER");
        param.setMode(initialMode);
        param.setFunctionParam(false);
        assertEquals("Procedure param mode", expectedMode, param.getMode());
        ShellDBParamModeComboBox control = param.getModeControl();
        assertEquals("Procedure mode items", expectedItems, List.copyOf(control.getItems()));
        assertFalse("Procedure mode combo should stay editable", control.isDisable());
    }

    @Test
    public void mariadbFunctionGeneratorKeepsOutputModes() {
        MariadbRoutineParam in = mariadbParam("p_in", "INT", "IN");
        MariadbRoutineParam out = mariadbParam("p_out", "INT", "OUT");
        MariadbRoutineParam inout = mariadbParam("p_io", "INT", "INOUT");
        MariadbFunction function = new MariadbFunction();
        function.setDbName("qa");
        function.setName("f_mode");
        function.setCharacteristic("DETERMINISTIC");
        function.setDefinition("BEGIN SET p_out = p_in + p_io; RETURN p_out; END");
        function.setParams(List.of(in, out, inout));
        MariadbRoutineParam returnParam = new MariadbRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        DBFunctionCreateParam<MariadbFunction> param = new DBFunctionCreateParam<>("qa", null);
        param.setFunction(function);
        String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, MariadbFunctionCreateSqlGenerator.class);
        assertTrue(sql, sql.contains("`p_in` INT"));
        assertFalse(sql, sql.contains("IN `p_in` INT"));
        assertTrue(sql, sql.contains("OUT `p_out` INT"));
        assertTrue(sql, sql.contains("INOUT `p_io` INT"));

        DBFunctionAlertParam<MariadbFunction> alertParam = new DBFunctionAlertParam<>("qa", null);
        alertParam.setFunction(function);
        String alertSql = DBFunctionAlertSqlGenerator.generateSqlSingle(alertParam, MariadbFunctionAlertSqlGenerator.class);
        assertTrue(alertSql, alertSql.contains("OUT `p_out` INT"));
        assertTrue(alertSql, alertSql.contains("INOUT `p_io` INT"));
    }

    private static MariadbRoutineParam mariadbParam(String name, String type, String mode) {
        MariadbRoutineParam param = new MariadbRoutineParam();
        param.setName(name);
        param.setType(type);
        param.setMode(mode);
        param.setFunctionParam(true);
        return param;
    }
}
