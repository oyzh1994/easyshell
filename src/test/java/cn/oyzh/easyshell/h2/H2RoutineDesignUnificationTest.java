package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.h2.generator.function.H2FunctionAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.function.H2FunctionCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.procedure.H2ProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.h2.generator.procedure.H2ProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.tabs.h2.routine.H2RoutineAdvancedSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.routine.DBRoutine;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;

/**
 * H2 函数/过程统一设计页的纯业务映射测试。
 * <p>
 * 不加载 JavaFX：只验证「来源=定义」「方式=高级选项」落到 H2Routine 后，
 * CREATE ALIAS 生成结果仍与旧独立设计页一致。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2RoutineDesignUnificationTest {

    @Test
    public void definitionIsSourceAndExternalMethodIsAlternative() {
        H2Routine routine = new H2Routine();
        routine.setName("source_fn");
        routine.setDefinition("int evaluate(int value) { return value; }");
        String sourceSql = H2RoutineSqlGenerator.create(routine);
        assertTrue(sourceSql.startsWith("CREATE ALIAS"));
        assertTrue(sourceSql.contains("source_fn"));
        assertTrue(sourceSql.contains(" AS 'int evaluate(int value)"));
        assertFalse(sourceSql.contains(" FOR "));

        H2Routine external = new H2Routine();
        external.setName("method_fn");
        external.setExternalName("java.lang.Math.abs");
        String methodSql = H2RoutineSqlGenerator.create(external);
        assertTrue(methodSql.startsWith("CREATE ALIAS"));
        assertTrue(methodSql.contains("method_fn"));
        assertTrue(methodSql.contains(" FOR 'java.lang.Math.abs'"));
        assertFalse(methodSql.contains(" AS "));
    }

    @Test
    public void advancedOptionSwitchesDefinitionSource() {
        H2Routine routine = new H2Routine();
        routine.setName("alias_fn");
        routine.setDefinition("int evaluate(int value) { return value; }");

        H2RoutineAdvancedSupport.apply(routine, false, "java.lang.Math.abs", true);
        assertNull(routine.getExternalName());
        assertFalse(routine.isExternalMethodMode());
        assertNull(H2RoutineAdvancedSupport.validate(routine));

        H2RoutineAdvancedSupport.apply(routine, true, "  ", true);
        assertNull(routine.getDefinition());
        assertNull(routine.getExternalName());
        assertTrue(routine.isExternalMethodMode());
        assertEquals(H2RoutineAdvancedSupport.METHOD_REQUIRED, H2RoutineAdvancedSupport.validate(routine));

        H2RoutineAdvancedSupport.apply(routine, true, " java.lang.Math.max ", false);
        assertNull(routine.getDefinition());
        assertEquals("java.lang.Math.max", routine.getExternalName());
        assertNull(H2RoutineAdvancedSupport.validate(routine));
        assertTrue(H2RoutineSqlGenerator.create(routine).contains(" FOR 'java.lang.Math.max'"));
        assertFalse(H2RoutineSqlGenerator.create(routine).contains("DETERMINISTIC"));

        H2RoutineAdvancedSupport.restore(routine);
        assertTrue(routine.isExternalMethodMode());
    }

    @Test
    public void missingSourceIsRejectedBeforeSave() {
        H2Routine routine = new H2Routine();
        routine.setName("empty_fn");
        assertEquals(H2RoutineAdvancedSupport.SOURCE_REQUIRED, H2RoutineAdvancedSupport.validate(routine));
        H2RoutineAdvancedSupport.apply(routine, true, "java.lang.Math.abs", true);
        assertNull(H2RoutineAdvancedSupport.validate(routine));
    }

    @Test
    public void procedureAliasKeepsSourceAndMode() {
        H2Routine procedure = new H2Routine();
        procedure.setName("alias_proc");
        procedure.setType("PROCEDURE");
        procedure.setDefinition("void execute(String value) { System.out.println(value); }");
        H2RoutineAdvancedSupport.apply(procedure, false, null, true);
        assertTrue(H2RoutineSqlGenerator.create(procedure).contains("DETERMINISTIC"));
        assertTrue(H2RoutineSqlGenerator.create(procedure).contains(" AS 'void execute"));

        H2Routine external = new H2Routine();
        external.setName("alias_proc2");
        external.setType("PROCEDURE");
        H2RoutineAdvancedSupport.apply(external, true, "java.lang.System.currentTimeMillis", false);
        assertTrue(H2RoutineSqlGenerator.create(external).contains(" FOR 'java.lang.System.currentTimeMillis'"));

        H2Routine copied = new H2Routine();
        copied.copy(external);
        assertTrue(copied.isExternalMethodMode());
        assertEquals("PROCEDURE", copied.getType());
    }

    @Test
    public void routineModelSatisfiesUnifiedDesignContract() {
        H2Routine routine = new H2Routine();
        assertTrue(routine instanceof DBRoutine);
        routine.setDefinition("int evaluate(int value) { return value; }");
        assertEquals("int evaluate(int value) { return value; }", routine.getDefinition());
    }

    @Test
    public void oldDesignTabSourcesStayFullyCommented() throws Exception {
        String[] oldSources = {
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/h2/function/ShellH2FunctionDesignTab.java",
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/h2/function/ShellH2FunctionDesignTabController.java"
        };
        for (String source : oldSources) {
            List<String> lines = Files.readAllLines(Paths.get(source));
            for (String line : lines) {
                if (line.isBlank() || line.stripLeading().startsWith("//")) {
                    continue;
                }
                fail(source + " 存在未注释代码，统一改造后旧页必须全文注释：" + line);
            }
        }
        String tabPane = Files.readString(Paths.get(
                "src/main/java/cn/oyzh/easyshell/tabs/h2/ShellH2TabPane.java"));
        assertFalse("TabPane 不得再引用旧 H2 设计页", tabPane.contains("ShellH2FunctionDesignTab"));
        assertFalse("TabPane 不得再调用已删除的旧定位方法", tabPane.contains("getRoutineDesignTab("));
    }

    @Test
    public void alertPreviewKeepsExternalMethodAndDeterministic() {
        H2Routine routine = new H2Routine();
        routine.setSchema("PUBLIC");
        routine.setName("alert_ext");
        H2RoutineAdvancedSupport.apply(routine, true, "java.lang.Math.abs", true);
        DBFunctionAlertParam<H2Routine> alertParam = new DBFunctionAlertParam<>(null, "PUBLIC");
        alertParam.setFunction(routine);
        String alert = DBFunctionAlertSqlGenerator.generateSqlSingle(alertParam, H2FunctionAlertSqlGenerator.class);
        assertTrue(alert, alert.startsWith("DROP ALIAS IF EXISTS \"PUBLIC\".\"alert_ext\";\n"));
        assertTrue(alert, alert.contains("CREATE ALIAS \"PUBLIC\".\"alert_ext\" DETERMINISTIC FOR 'java.lang.Math.abs';"));
        assertFalse(alert, alert.contains(" AS "));

        H2Routine source = new H2Routine();
        source.setName("alert_src");
        source.setDefinition("int evaluate(int value) { return value; }");
        DBFunctionAlertParam<H2Routine> sourceParam = new DBFunctionAlertParam<>(null, null);
        sourceParam.setFunction(source);
        String sourceAlert = DBFunctionAlertSqlGenerator.generateSqlSingle(sourceParam, H2FunctionAlertSqlGenerator.class);
        assertTrue(sourceAlert, sourceAlert.contains("\nCREATE ALIAS \"alert_src\" AS 'int evaluate"));
        assertTrue(sourceAlert, sourceAlert.endsWith(";"));
    }

    @Test
    public void h2RoutineGeneratorsFollowDialectStructure() throws Exception {
        assertTrue(DBFunctionCreateSqlGenerator.class.isAssignableFrom(H2FunctionCreateSqlGenerator.class));
        assertTrue(DBFunctionAlertSqlGenerator.class.isAssignableFrom(H2FunctionAlertSqlGenerator.class));
        assertTrue(DBProcedureCreateSqlGenerator.class.isAssignableFrom(H2ProcedureCreateSqlGenerator.class));
        assertTrue(DBProcedureAlertSqlGenerator.class.isAssignableFrom(H2ProcedureAlertSqlGenerator.class));
        assertEquals(DBDialect.H2, new H2FunctionCreateSqlGenerator().getDialect());

        H2Routine routine = new H2Routine();
        routine.setSchema("PUBLIC");
        routine.setName("structure_fn");
        routine.setDefinition("int evaluate(int v) { return v; }");
        DBFunctionCreateParam<H2Routine> fCreate = new DBFunctionCreateParam<>(null, "PUBLIC");
        fCreate.setFunction(routine);
        DBFunctionAlertParam<H2Routine> fAlert = new DBFunctionAlertParam<>(null, "PUBLIC");
        fAlert.setFunction(routine);
        String createSql = "CREATE ALIAS \"PUBLIC\".\"structure_fn\" AS 'int evaluate(int v) { return v; }';";
        assertEquals(createSql, DBFunctionCreateSqlGenerator.generateSqlSingle(fCreate, H2FunctionCreateSqlGenerator.class));
        assertEquals("DROP ALIAS IF EXISTS \"PUBLIC\".\"structure_fn\";\n" + createSql,
                DBFunctionAlertSqlGenerator.generateSqlSingle(fAlert, H2FunctionAlertSqlGenerator.class));
        assertEquals(2, DBFunctionAlertSqlGenerator.generateSql(fAlert, H2FunctionAlertSqlGenerator.class).size());

        H2Routine procedure = new H2Routine();
        procedure.setSchema("PUBLIC");
        procedure.setName("structure_proc");
        procedure.setDefinition("void run() { }");
        DBProcedureCreateParam<H2Routine> pCreate = new DBProcedureCreateParam<>(null, "PUBLIC");
        pCreate.setProcedure(procedure);
        DBProcedureAlertParam<H2Routine> pAlert = new DBProcedureAlertParam<>(null, "PUBLIC");
        pAlert.setProcedure(procedure);
        assertTrue(DBProcedureCreateSqlGenerator.generateSqlSingle(pCreate, H2ProcedureCreateSqlGenerator.class).startsWith("CREATE ALIAS"));
        String procedureAlertSql = DBProcedureAlertSqlGenerator.generateSqlSingle(pAlert, H2ProcedureAlertSqlGenerator.class);
        assertTrue(procedureAlertSql.startsWith("DROP ALIAS IF EXISTS \"PUBLIC\".\"structure_proc\";\n"));
        assertTrue(procedureAlertSql.endsWith(";"));
        assertEquals(2, DBProcedureAlertSqlGenerator.generateSql(pAlert, H2ProcedureAlertSqlGenerator.class).size());

        List<String> oldSource = Files.readAllLines(Paths.get(
                "legacy/src/main/java/cn/oyzh/easyshell/h2/generator/function/H2FunctionSqlGenerator.java"));
        for (String line : oldSource) {
            if (line.isBlank() || line.stripLeading().startsWith("//")) {
                continue;
            }
            fail("旧 H2FunctionSqlGenerator 必须整文件注释保留: " + line);
        }
    }

    @Test
    public void h2PreviewSqlUsesAliasGenerator() {
        H2Routine function = new H2Routine();
        function.setSchema("PUBLIC");
        function.setName("preview_fn");
        function.setDefinition("int evaluate(int value) { return value; }");
        DBFunctionCreateParam<H2Routine> createParam = new DBFunctionCreateParam<>(null, "PUBLIC");
        createParam.setFunction(function);
        DBFunctionAlertParam<H2Routine> alertParam = new DBFunctionAlertParam<>(null, "PUBLIC");
        alertParam.setFunction(function);
        ShellFunctionTarget<?> functionTarget = h2Target(ShellFunctionTarget.class);
        String createSql = functionTarget.createFunctionSql(createParam);
        assertTrue(createSql, createSql.startsWith("CREATE ALIAS"));
        assertTrue("新建预览应可直接执行，缺少结束分号: " + createSql, createSql.endsWith(";"));
        assertFalse("新建预览不应含 DROP: " + createSql, createSql.contains("DROP ALIAS"));
        String alertSql = functionTarget.alertFunctionSql(alertParam);
        assertTrue("修改预览必须与先删后建落库一致，缺少 DROP ALIAS: " + alertSql,
                alertSql.startsWith("DROP ALIAS IF EXISTS \"PUBLIC\".\"preview_fn\";\n"));
        assertTrue("修改预览缺少 CREATE ALIAS: " + alertSql, alertSql.contains("\nCREATE ALIAS"));
        assertTrue("修改预览应可直接执行，缺少结束分号: " + alertSql, alertSql.endsWith(";"));

        H2Routine procedure = new H2Routine();
        procedure.setSchema("PUBLIC");
        procedure.setName("preview_proc");
        procedure.setDefinition("void execute(String value) { System.out.println(value); }");
        DBProcedureCreateParam<H2Routine> procedureCreate = new DBProcedureCreateParam<>(null, "PUBLIC");
        procedureCreate.setProcedure(procedure);
        DBProcedureAlertParam<H2Routine> procedureAlert = new DBProcedureAlertParam<>(null, "PUBLIC");
        procedureAlert.setProcedure(procedure);
        ShellProcedureTarget<?> procedureTarget = h2Target(ShellProcedureTarget.class);
        String procedureCreateSql = procedureTarget.createProcedureSql(procedureCreate);
        assertTrue(procedureCreateSql, procedureCreateSql.startsWith("CREATE ALIAS"));
        assertTrue("新建过程预览应可直接执行，缺少结束分号: " + procedureCreateSql,
                procedureCreateSql.endsWith(";"));
        String procedureAlertSql = procedureTarget.alertProcedureSql(procedureAlert);
        assertTrue("修改过程预览缺少 DROP ALIAS: " + procedureAlertSql,
                procedureAlertSql.startsWith("DROP ALIAS IF EXISTS \"PUBLIC\".\"preview_proc\";\n"));
        assertTrue("修改过程预览缺少 CREATE ALIAS: " + procedureAlertSql,
                procedureAlertSql.contains("\nCREATE ALIAS"));
        assertTrue("修改过程预览应可直接执行，缺少结束分号: " + procedureAlertSql,
                procedureAlertSql.endsWith(";"));
    }

    /**
     * 只提供 H2 上下文，SQL 预览分派全部走接口默认方法。
     */
    @SuppressWarnings("unchecked")
    private static <T> T h2Target(Class<T> targetInterface) {
        InvocationHandler handler = (proxy, method, args) -> switch (method.getName()) {
            case "getDialect" -> DBDialect.H2;
            case "dbName" -> null;
            case "schema" -> "PUBLIC";
            case "connectName" -> "preview";
            default -> InvocationHandler.invokeDefault(
                    proxy, method, args == null ? new Object[0] : args);
        };
        return (T) Proxy.newProxyInstance(
                targetInterface.getClassLoader(), new Class<?>[]{targetInterface}, handler);
    }
}
