package cn.oyzh.easyshell.db.routine;

import cn.oyzh.easyshell.greatsql.object.GreatsqlFunction;
import cn.oyzh.easyshell.greatsql.object.GreatsqlProcedure;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRoutineParam;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlFunction;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBFunctionDesignTabController;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBProcedureDesignTabController;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 统一函数/过程设计页的 FXML、方言映射与保存逻辑测试。
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ShellDBRoutineDesignUiTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 两套统一设计页均可加载
     */
    @Test
    public void unifiedDesignFxmlLoads() throws Throwable {
        FXMLResult function = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/db/routine/shellDBFunctionDesignTab.fxml"));
        assertNotNull(function.getNode());
        assertTrue(function.getController() instanceof ShellDBFunctionDesignTabController);
        FXMLResult procedure = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/db/routine/shellDBProcedureDesignTab.fxml"));
        assertNotNull(procedure.getNode());
        assertTrue(procedure.getController() instanceof ShellDBProcedureDesignTabController);
    }

    /**
     * 7 方言的 14 个高级面板均可动态加载
     */
    @Test
    public void advancedPanelsLoad() throws Throwable {
        for (DBDialect dialect : dialects()) {
            String functionPath = functionAdvancedPath(dialect);
            FXMLResult function = runOnFx(() -> FXMLLoaderExt.loadFromUrl(functionPath));
            assertNotNull(functionPath, function.getNode());
            assertTrue(functionPath, function.getController() instanceof ShellDBRoutineAdvanced);

            String procedurePath = procedureAdvancedPath(dialect);
            FXMLResult procedure = runOnFx(() -> FXMLLoaderExt.loadFromUrl(procedurePath));
            assertNotNull(procedurePath, procedure.getNode());
            assertTrue(procedurePath, procedure.getController() instanceof ShellDBRoutineAdvanced);
        }
    }

    /**
     * 高级面板路径按方言映射，未纳入的方言返回 null
     */
    @Test
    public void advancedFxmlMapping() throws Exception {
        String source = Files.readString(Paths.get("src/main/java/cn/oyzh/easyshell/trees/db/ShellDBTreeItem.java"));
        for (DBDialect dialect : dialects()) {
            assertTrue(dialect.name() + " 函数高级面板映射缺失: " + functionAdvancedPath(dialect),
                    source.contains("\"" + functionAdvancedPath(dialect) + "\""));
            assertTrue(dialect.name() + " 过程高级面板映射缺失: " + procedureAdvancedPath(dialect),
                    source.contains("\"" + procedureAdvancedPath(dialect) + "\""));
        }
        for (DBDialect dialect : List.of(DBDialect.H2, DBDialect.SQLITE)) {
            assertFalse("H2/SQLite 不应纳入函数/过程集中化",
                    source.contains("/tabs/" + dialect.name().toLowerCase() + "/function/"));
        }
    }

    /**
     * 参数表统一展示 mode 列，charset/collation 仅 MySQL/MariaDB 展示
     */
    @Test
    public void paramColumnsFollowDialect() throws Throwable {
        for (DBDialect dialect : dialects()) {
            assertNotNull(dialect.name(), target(dialect).newDefinitionEditor());
            boolean charset = dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB
                    || dialect == DBDialect.GREATSQL;
            assertEquals(dialect.name(), charset, target(dialect).showCharsetColumns());
        }
        FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/db/routine/shellDBFunctionDesignTab.fxml"));
        String source = Files.readString(Paths.get("src/main/resources/tabs/db/routine/shellDBFunctionDesignTab.fxml"));
        assertTrue("参数表应统一展示 mode 列", source.contains("fx:id=\"modeColumn\""));
        assertTrue("函数页应保留注释页签", source.contains("text=\"%base.comment\""));
        assertTrue("函数页应保留返回值区", source.contains("fx:id=\"returnType\""));
        assertNotNull(result.getNode());
    }

    /**
     * 新建函数/过程保留各方言默认定义模板
     */
    @Test
    public void defaultDefinitionsKeepDialectTemplates() {
        for (DBDialect dialect : dialects()) {
            String function = target(dialect).newFunctionDefinition();
            String procedure = target(dialect).newProcedureDefinition();
            assertTrue(dialect.name() + " 缺少默认函数体", function.contains("Routine body goes here..."));
            assertTrue(dialect.name() + " 缺少默认过程体", procedure.contains("Routine body goes here..."));
            assertTrue(dialect.name() + " 函数默认体缺少 RETURN", function.contains("RETURN 0;"));
            if (dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB
                    || dialect == DBDialect.GREATSQL) {
                assertTrue("MySQL 函数注释应为 #", function.contains("#Routine"));
                assertFalse("MySQL 过程默认体不应带 RETURN", procedure.contains("RETURN;"));
            } else {
                assertTrue(dialect.name() + " 注释应为 --", function.contains("-- Routine"));
                assertTrue(dialect.name() + " 过程默认体应带 RETURN;", procedure.contains("RETURN;"));
            }
        }
    }

    /**
     * 例程注释能力：只有 MySQL/MariaDB 的例程 DDL 写入并回读注释
     */
    @Test
    public void routineCommentCapabilityFollowsDialect() {
        assertTrue("MySQL 应支持例程注释", target(DBDialect.MYSQL).supportRoutineComment());
        assertTrue("MariaDB 应支持例程注释", target(DBDialect.MARIADB).supportRoutineComment());
        assertTrue("GreatSQL 应支持例程注释", target(DBDialect.GREATSQL).supportRoutineComment());
        for (DBDialect dialect : List.of(DBDialect.POSTGRESQL, DBDialect.ORACLE,
                DBDialect.SQLSERVER, DBDialect.DB2, DBDialect.DAMENG,
                DBDialect.H2, DBDialect.SQLITE)) {
            assertFalse(dialect.name() + " 不应声明支持例程注释",
                    target(dialect).supportRoutineComment());
        }
    }

    /**
     * 函数/过程设计页按方言移除或保留注释页签
     */
    @Test
    public void routineCommentTabVisibilityFollowsTarget() throws Throwable {
        ShellDBFunctionDesignTabController pgFunction = loadDesignOnFx(
                "/tabs/db/routine/shellDBFunctionDesignTab.fxml", DBDialect.POSTGRESQL);
        assertFalse("PG 不应展示函数注释页签", commentTabVisible(pgFunction));
        ShellDBFunctionDesignTabController mysqlFunction = loadDesignOnFx(
                "/tabs/db/routine/shellDBFunctionDesignTab.fxml", DBDialect.MYSQL);
        assertTrue("MySQL 应保留函数注释页签", commentTabVisible(mysqlFunction));

        ShellDBProcedureDesignTabController oracleProcedure = loadDesignOnFx(
                "/tabs/db/routine/shellDBProcedureDesignTab.fxml", DBDialect.ORACLE);
        assertFalse("Oracle 不应展示过程注释页签", commentTabVisible(oracleProcedure));
        ShellDBProcedureDesignTabController mariadbProcedure = loadDesignOnFx(
                "/tabs/db/routine/shellDBProcedureDesignTab.fxml", DBDialect.MARIADB);
        assertTrue("MariaDB 应保留过程注释页签", commentTabVisible(mariadbProcedure));
    }

    /**
     * 在 FX 线程加载设计页、写入目标方言并调用按方言调整页签的方法
     */
    private static <T> T loadDesignOnFx(String fxml, DBDialect dialect) throws Throwable {
        AtomicReference<Object> ref = new AtomicReference<>();
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl(fxml);
            Object controller = result.getController();
            setField(controller, "target", target(dialect));
            invokeNoArg(controller, "initCommentTab");
            ref.set(controller);
            return null;
        });
        // RichTabPane#removeTab 异步执行，切到下一个 FX 回调再断言
        runOnFx(() -> null);
        @SuppressWarnings("unchecked")
        T controller = (T) ref.get();
        return controller;
    }

    private static boolean commentTabVisible(Object controller) throws Throwable {
        AtomicReference<Boolean> visible = new AtomicReference<>();
        runOnFx(() -> {
            Field paneField = field(controller.getClass(), "tabPane");
            paneField.setAccessible(true);
            Field tabField = field(controller.getClass(), "commentTab");
            tabField.setAccessible(true);
            FXTabPane pane = (FXTabPane) paneField.get(controller);
            FixedTab tab = (FixedTab) tabField.get(controller);
            visible.set(pane.getTabs().contains(tab));
            return null;
        });
        return Boolean.TRUE.equals(visible.get());
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        for (Class<?> current = type; current != null && current != Object.class;
             current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                // 继续向上查找父类字段
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = field(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static void invokeNoArg(Object target, String name) throws Exception {
        for (Class<?> current = target.getClass(); current != null && current != Object.class;
             current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    method.setAccessible(true);
                    try {
                        method.invoke(target);
                    } catch (java.lang.reflect.InvocationTargetException ex) {
                        if (ex.getCause() instanceof Exception exception) {
                            throw exception;
                        }
                        if (ex.getCause() instanceof Error error) {
                            throw error;
                        }
                        throw ex;
                    }
                    return;
                }
            }
        }
        throw new NoSuchMethodException(name);
    }

    /**
     * H2 新建例程应恢复 Java 别名源码模板
     */
    @Test
    public void h2DefaultDefinitionsUseJavaAliasBody() {
        String function = target(DBDialect.H2).newFunctionDefinition();
        String procedure = target(DBDialect.H2).newProcedureDefinition();
        assertTrue(function, function.contains("int evaluate(int value)"));
        assertTrue(function, function.contains("return value;"));
        assertTrue(procedure, procedure.contains("void execute(String value)"));
        assertTrue(procedure, procedure.contains("System.out.println(value);"));
        assertNotNull("H2 必须提供定义编辑器，否则默认模板无法显示", target(DBDialect.H2).newDefinitionEditor());
    }

    /**
     * GreatSQL 函数/过程设计页的创建/修改 SQL 预览必须分派到 GreatSQL 专用生成器，
     * 且定义体不能因为编辑器缺失被拼成字面量 null。
     */
    @Test
    public void greatsqlRoutinePreviewDispatchesToGreatsqlGenerators() {
        ShellFunctionTarget<?> target = target(DBDialect.GREATSQL);
        String functionDefinition = "BEGIN\n    RETURN 1;\nEND";
        GreatsqlFunction function = new GreatsqlFunction();
        function.setDbName("db");
        function.setName("fn_preview");
        function.setDefinition(functionDefinition);
        GreatsqlRoutineParam returnParam = new GreatsqlRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);

        DBFunctionCreateParam<GreatsqlFunction> functionCreateParam = new DBFunctionCreateParam<>("db", null);
        functionCreateParam.setFunction(function);
        String functionCreateSql = target.createFunctionSql(functionCreateParam);
        assertTrue(functionCreateSql, functionCreateSql.contains("CREATE"));
        assertTrue(functionCreateSql, functionCreateSql.contains(functionDefinition));
        assertFalse(functionCreateSql, functionCreateSql.endsWith("\nnull"));

        DBFunctionAlertParam<GreatsqlFunction> functionAlertParam = new DBFunctionAlertParam<>("db", null);
        functionAlertParam.setFunction(function);
        String functionAlertSql = target.alertFunctionSql(functionAlertParam);
        assertTrue(functionAlertSql, functionAlertSql.contains("DROP FUNCTION IF EXISTS"));
        assertTrue(functionAlertSql, functionAlertSql.contains(functionDefinition));
        assertFalse(functionAlertSql, functionAlertSql.endsWith("\nnull"));

        ShellProcedureTarget<?> procedureTarget = target(DBDialect.GREATSQL);
        String procedureDefinition = "BEGIN\n    SELECT 1;\nEND";
        GreatsqlProcedure procedure = new GreatsqlProcedure();
        procedure.setDbName("db");
        procedure.setName("sp_preview");
        procedure.setDefinition(procedureDefinition);

        DBProcedureCreateParam<GreatsqlProcedure> procedureCreateParam = new DBProcedureCreateParam<>("db", null);
        procedureCreateParam.setProcedure(procedure);
        String procedureCreateSql = procedureTarget.createProcedureSql(procedureCreateParam);
        assertTrue(procedureCreateSql, procedureCreateSql.contains("CREATE"));
        assertTrue(procedureCreateSql, procedureCreateSql.contains(procedureDefinition));
        assertFalse(procedureCreateSql, procedureCreateSql.endsWith("\nnull"));

        DBProcedureAlertParam<GreatsqlProcedure> procedureAlertParam = new DBProcedureAlertParam<>("db", null);
        procedureAlertParam.setProcedure(procedure);
        String procedureAlertSql = procedureTarget.alertProcedureSql(procedureAlertParam);
        assertTrue(procedureAlertSql, procedureAlertSql.contains("DROP PROCEDURE IF EXISTS"));
        assertTrue(procedureAlertSql, procedureAlertSql.contains(procedureDefinition));
        assertFalse(procedureAlertSql, procedureAlertSql.endsWith("\nnull"));
    }

    /**
     * 参数表仅向支持参数对象的方言开放
     */
    @Test
    public void routineParamTableCapabilityFollowsDialect() {
        assertFalse("H2 参数写在 Java 签名中，不应显示参数表", target(DBDialect.H2).supportRoutineParams());
        assertFalse("SQLite 不支持例程参数表", target(DBDialect.SQLITE).supportRoutineParams());
        assertTrue("MySQL 应支持参数表", target(DBDialect.MYSQL).supportRoutineParams());
    }

    /**
     * PG 输出参数时默认模板的 RETURN 表达式要规范化；公共参数列表写回方言对象
     */
    @Test
    public void postgresqlParamsAndDefinitionArePreserved() {
        ShellFunctionTarget<?> target = target(DBDialect.POSTGRESQL);
        PostgresqlFunction function = new PostgresqlFunction();
        PostgresqlRoutineParam param = new PostgresqlRoutineParam();
        param.setName("p");
        param.setMode("OUT");
        function.setParams(List.of(param));
        assertEquals(1, function.getParams().size());

        String definition = """
                BEGIN
                    -- Routine body goes here...

                    RETURN 0;
                END;
                """;
        assertTrue(target.normalizeFunctionDefinition(function, definition).contains("RETURN;"));
        assertFalse(target.normalizeFunctionDefinition(function, definition).contains("RETURN 0;"));

        PostgresqlFunction original = new PostgresqlFunction();
        PostgresqlRoutineParam in = new PostgresqlRoutineParam();
        in.setName("in");
        in.setMode("IN");
        original.setParams(List.of(in));
        target.applyOriginalFunctionParams(function, original);
        assertNotNull(function.getOriginalParams());
        assertEquals(1, function.getOriginalParams().size());
    }

    /**
     * 函数/过程设计事件必须按方言隔离，避免多连接混开时互相影响
     */
    @Test
    public void designEventsAreDialectIsolated() throws Exception {
        for (String path : tabPanePaths()) {
            String source = Files.readString(Paths.get(path));
            assertMethodGuard(path, source, "void onFunctionDesign(");
            assertMethodGuard(path, source, "void onProcedureDesign(");
            assertTrue(path + " 应改用统一函数设计页", source.contains("ShellDBFunctionDesignTab"));
            assertTrue(path + " 应改用统一过程设计页", source.contains("ShellDBProcedureDesignTab"));
        }
    }

    /**
     * 旧方言函数/过程设计页 Java/FXML 必须归档到 legacy 并按原结构全文注释保留
     */
    @Test
    public void legacyDesignFilesRemainFullyCommented() throws Exception {
        for (String dialect : dialectNames()) {
            for (String type : List.of("function", "procedure")) {
                for (String suffix : List.of("DesignTab", "DesignTabController")) {
                    String path = "legacy/src/main/java/cn/oyzh/easyshell/tabs/" + dialect + "/" + type
                            + "/Shell" + className(dialect) + (type.equals("function") ? "Function" : "Procedure")
                            + suffix + ".java";
                    assertCommented(path, "//");
                }
                String fxml = "legacy/src/main/resources/tabs/" + dialect + "/" + type + "/shell"
                        + className(dialect) + (type.equals("function") ? "Function" : "Procedure")
                        + "DesignTab.fxml";
                assertCommented(fxml, "<!--");
            }
        }
        assertTrue("H2 旧函数页不应参与本次改造",
                Files.readString(Paths.get("legacy/src/main/java/cn/oyzh/easyshell/tabs/h2/function/ShellH2FunctionDesignTabController.java"))
                        .contains("class ShellH2FunctionDesignTabController"));
        assertTrue("SQLite 旧函数页不应参与本次改造",
                Files.readString(Paths.get("src/main/java/cn/oyzh/easyshell/tabs/sqlite/function/ShellSqliteFunctionDesignTabController.java"))
                        .contains("class ShellSqliteFunctionDesignTabController"));
    }

    /**
     * 方言高级面板写回的 characteristic token 必须保持生成器可识别的写法
     */
    @Test
    public void characteristicTokensMatchGenerators() throws Exception {
        for (String dialect : List.of("postgresql", "oracle", "db2", "dameng")) {
            String path = "src/main/java/cn/oyzh/easyshell/tabs/" + dialect + "/function/Shell"
                    + className(dialect) + "FunctionAdvancedController.java";
            String source = Files.readString(Paths.get(path));
            assertTrue(path + " 应使用 PARALLEL_ENABLE", source.contains("c.append(\",PARALLEL_ENABLE\")"));
            assertTrue(path + " 应使用 RESULT_CACHE", source.contains("c.append(\",RESULT_CACHE\")"));
        }
    }

    private static void assertMethodGuard(String path, String source, String signature) {
        int start = source.indexOf(signature);
        assertTrue(path + " 缺少 " + signature, start >= 0);
        int end = source.indexOf("\n    }", start);
        assertTrue(path + " 的 " + signature + " 结构异常", end > start);
        String method = source.substring(start, end);
        assertTrue(path + " 的 " + signature + " 未按方言隔离",
                method.contains("target.getDialect() != this.getDialect()"));
    }

    private static void assertCommented(String path, String prefix) throws Exception {
        assertTrue("方言旧文件缺失: " + path, Files.isRegularFile(Paths.get(path)));
        if ("<!--".equals(prefix)) {
            String text = Files.readString(Paths.get(path)).strip();
            assertTrue("文件未全文注释: " + path, text.startsWith("<!--"));
            assertTrue("注释外不得保留 XML 声明或根节点: " + path,
                    text.replaceAll("(?s)<!--.*?-->", "").isBlank());
            return;
        }
        for (String line : Files.readAllLines(Paths.get(path))) {
            if (line.isBlank()) {
                continue;
            }
            assertTrue("文件未全文注释: " + path + " -> " + line, line.stripLeading().startsWith(prefix));
        }
    }

    private static List<DBDialect> dialects() {
        return List.of(DBDialect.MYSQL, DBDialect.MARIADB, DBDialect.GREATSQL, DBDialect.POSTGRESQL,
                DBDialect.ORACLE, DBDialect.SQLSERVER, DBDialect.DB2, DBDialect.DAMENG);
    }

    private static List<String> dialectNames() {
        return List.of("mysql", "mariadb", "postgresql", "oracle", "sqlserver", "db2", "dameng");
    }

    private static String className(String dialect) {
        return switch (dialect) {
            case "mysql" -> "Mysql";
            case "mariadb" -> "Mariadb";
            case "greatsql" -> "Greatsql";
            case "postgresql" -> "Postgresql";
            case "oracle" -> "Oracle";
            case "sqlserver" -> "SqlServer";
            case "db2" -> "Db2";
            case "dameng" -> "Dameng";
            default -> throw new IllegalArgumentException(dialect);
        };
    }

    private static String functionAdvancedPath(DBDialect dialect) {
        return "/tabs/" + dialect.name().toLowerCase() + "/function/shell"
                + className(dialect.name().toLowerCase()) + "FunctionAdvanced.fxml";
    }

    private static String procedureAdvancedPath(DBDialect dialect) {
        return "/tabs/" + dialect.name().toLowerCase() + "/procedure/shell"
                + className(dialect.name().toLowerCase()) + "ProcedureAdvanced.fxml";
    }

    private static List<String> tabPanePaths() {
        return List.of(
                "src/main/java/cn/oyzh/easyshell/tabs/mysql/ShellMysqlTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/mariadb/ShellMariadbTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/postgresql/ShellPostgresqlTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/oracle/ShellOracleTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/sqlserver/ShellSqlServerTabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/db2/ShellDb2TabPane.java",
                "src/main/java/cn/oyzh/easyshell/tabs/dameng/ShellDamengTabPane.java"
        );
    }

    private static <T> T runOnFx(java.util.concurrent.Callable<T> task) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX task timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private static TestTarget target(DBDialect dialect) {
        return new TestTarget(dialect);
    }

    /**
     * 仅提供方言与契约最小实现的测试目标
     */
    private static class TestTarget implements ShellFunctionTarget, ShellProcedureTarget {

        private final DBDialect dialect;

        private TestTarget(DBDialect dialect) {
            this.dialect = dialect;
        }

        @Override
        public DBDialect getDialect() {
            return this.dialect;
        }

        @Override
        public ShellBaseClient client() {
            return null;
        }

        @Override
        public String dbName() {
            return "db";
        }

        @Override
        public String schema() {
            return "schema";
        }

        @Override
        public String connectName() {
            return "connect";
        }

        @Override
        public DBRoutineParam newRoutineParam(boolean functionParam) {
            if (this.dialect == DBDialect.POSTGRESQL) {
                return new PostgresqlRoutineParam();
            }
            return null;
        }

        @Override
        public void initRoutineParam(DBRoutineParam param, boolean functionParam) {
        }

        @Override
        public DBFunction newFunction() {
            return null;
        }

        @Override
        public ShellDBFunctionsTreeItem getFunctionTypeChild() {
            return null;
        }

        @Override
        public DBRoutineParam getReturnParam(DBFunction function) {
            return null;
        }

        @Override
        public void setReturnParam(DBFunction function, DBRoutineParam returnParam) {
        }

        @Override
        public DBProcedure newProcedure() {
            return null;
        }

        @Override
        public RichTreeItem<?> getProcedureTypeChild() {
            return null;
        }

    }
}
