package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.derby.generator.routine.DerbyRoutineSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.derby.object.DerbyRoutineParam;
import cn.oyzh.easyshell.tabs.derby.routine.DerbyRoutineAdvancedSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Derby 例程统一设计页的纯业务映射测试（不加载 JavaFX）。
 *
 * <p>Derby 例程只能通过 {@code EXTERNAL NAME} 绑定 JVM classpath 上的 Java 方法，
 * 不支持把源码作为定义；设计页必须要求外部方法名，不能把 Java 源码当外部方法拼进 SQL。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyRoutineDesignTest {

    private static final String JAVA_SOURCE = """
            public static int evaluate(int value) {
                return value;
            }
            """;

    private static DerbyRoutine function() {
        DerbyRoutine routine = new DerbyRoutine();
        routine.setSchema("APP");
        routine.setName("func1");
        routine.setType("FUNCTION");
        routine.setDataType("INTEGER");
        List<DerbyRoutineParam> params = new ArrayList<>();
        DerbyRoutineParam param = new DerbyRoutineParam();
        param.setName("A");
        param.setMode("IN");
        param.setType("INTEGER");
        param.setPosition(1);
        params.add(param);
        routine.setParams(params);
        return routine;
    }

    @Test
    public void javaSourceIsNeverUsedAsExternalName() {
        DerbyRoutine routine = function();
        routine.setDefinition(JAVA_SOURCE);
        try {
            DerbyRoutineSqlGenerator.create(routine);
            fail("Java 源码不能作为 EXTERNAL NAME");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage(),
                    expected.getMessage().toLowerCase(Locale.ROOT).contains("external"));
        }
    }

    @Test
    public void advancedOptionRequiresExternalMethod() {
        DerbyRoutine routine = function();
        routine.setDefinition(JAVA_SOURCE);
        DerbyRoutineAdvancedSupport.apply(routine, "  ", true);
        assertNull(routine.getDefinition());
        assertNull(routine.getExternalName());
        assertTrue(routine.isExternalMethodMode());
        assertEquals(DerbyRoutineAdvancedSupport.METHOD_REQUIRED,
                DerbyRoutineAdvancedSupport.validate(routine));

        DerbyRoutineAdvancedSupport.apply(routine, " java.lang.Math.abs ", true);
        assertNull(routine.getDefinition());
        assertEquals("java.lang.Math.abs", routine.getExternalName());
        assertNull(DerbyRoutineAdvancedSupport.validate(routine));
        String sql = DerbyRoutineSqlGenerator.create(routine);
        assertTrue(sql, sql.contains("DETERMINISTIC"));
        assertTrue(sql, sql.contains("EXTERNAL NAME 'java.lang.Math.abs'"));
        assertFalse(sql, sql.contains("evaluate"));
    }

    @Test
    public void templateAndDefinitionTabAreRemovedForDerby() {
        ShellFunctionTarget<?> functionTarget = derbyTarget(ShellFunctionTarget.class);
        assertEquals("", functionTarget.newFunctionDefinition());
        assertFalse(functionTarget.supportRoutineDefinition());
        ShellProcedureTarget<?> procedureTarget = derbyTarget(ShellProcedureTarget.class);
        assertEquals("", procedureTarget.newProcedureDefinition());
        assertFalse(procedureTarget.supportRoutineDefinition());
    }

    @Test
    public void previewSqlUsesExternalName() {
        DerbyRoutine routine = function();
        DerbyRoutineAdvancedSupport.apply(routine, "cn.oyzh.easyshell.derby.DerbyRoutineFunctions.one", false);
        DBFunctionCreateParam<DerbyRoutine> createParam = new DBFunctionCreateParam<>(null, "APP");
        createParam.setFunction(routine);
        ShellFunctionTarget<?> functionTarget = derbyTarget(ShellFunctionTarget.class);
        String createSql = functionTarget.createFunctionSql(createParam);
        assertTrue(createSql, createSql.startsWith("CREATE FUNCTION \"APP\".\"func1\""));
        assertTrue(createSql, createSql.contains(" EXTERNAL NAME 'cn.oyzh.easyshell.derby.DerbyRoutineFunctions.one'"));
        assertTrue(createSql, createSql.endsWith(";"));

        DBFunctionAlertParam<DerbyRoutine> alertParam = new DBFunctionAlertParam<>(null, "APP");
        alertParam.setFunction(routine);
        String alertSql = functionTarget.alertFunctionSql(alertParam);
        assertTrue(alertSql, alertSql.startsWith("DROP FUNCTION \"APP\".\"func1\";\nCREATE FUNCTION"));
        assertTrue(alertSql, alertSql.endsWith(";"));

        DerbyRoutine procedure = new DerbyRoutine();
        procedure.setSchema("APP");
        procedure.setName("proc1");
        procedure.setType("PROCEDURE");
        DerbyRoutineAdvancedSupport.apply(procedure, "cn.oyzh.easyshell.derby.DerbyRoutineFunctions.noop", true);
        DBProcedureCreateParam<DerbyRoutine> procedureParam = new DBProcedureCreateParam<>(null, "APP");
        procedureParam.setProcedure(procedure);
        String procedureSql = derbyTarget(ShellProcedureTarget.class).createProcedureSql(procedureParam);
        assertTrue(procedureSql, procedureSql.startsWith("CREATE PROCEDURE \"APP\".\"proc1\""));
        assertTrue(procedureSql, procedureSql.contains("DETERMINISTIC"));
        assertTrue(procedureSql, procedureSql.contains(
                " EXTERNAL NAME 'cn.oyzh.easyshell.derby.DerbyRoutineFunctions.noop'"));
    }

    /**
     * 只提供 Derby 上下文，SQL 预览/能力判定全部走接口默认方法。
     */
    @SuppressWarnings("unchecked")
    private static <T> T derbyTarget(Class<T> targetInterface) {
        InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
            case "getDialect" -> DBDialect.DERBY;
            case "dbName" -> null;
            case "schema" -> "APP";
            case "connectName" -> "derby";
            default -> InvocationHandler.invokeDefault(
                    proxy, method, args == null ? new Object[0] : args);
        };
        return (T) Proxy.newProxyInstance(
                targetInterface.getClassLoader(), new Class<?>[]{targetInterface}, handler);
    }
}
