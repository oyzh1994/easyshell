package cn.oyzh.easyshell.sqlserver;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.controller.connect.sqlserver.ShellAddSqlServerConnectController;
import cn.oyzh.easyshell.controller.connect.sqlserver.ShellUpdateSqlServerConnectController;
import cn.oyzh.easyshell.data.sqlserver.file.ShellSqlServerDataImportHelper;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.db.routine.ShellDBParamModeComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.column.DBColumnKindComboBox;
import cn.oyzh.fx.db.ui.DBTriggerPolicyComboBox;
import cn.oyzh.fx.db.index.DBIndexMethodComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.generator.function.SqlServerFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.function.SqlServerFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.procedure.SqlServerProcedureAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.sequence.SqlServerSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.view.SqlServerViewAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.tabs.sqlserver.table.ShellSqlServerTableColumnExtraController;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.gui.text.field.BooleanTextFiled;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.DateTimeTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import javafx.application.Platform;
import javafx.scene.Node;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordProperty;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;

/**
 * SQL Server表设计UI装载测试。
 *
 * @author oyzh
 * @since 2026-11-22
 */
public class SqlServerDesignUiTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        // 连接建立依赖 JDBC provider manager，必须先完成驱动上下文初始化
        ShellJdbcDriverContext.initialize();
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 执行loadsGenerated列DesignControls处理
     *
     * @throws Exception 异常
     */
    @Test
    public void loadsGeneratedColumnDesignControls() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(
                        "/tabs/sqlserver/table/shellSqlServerTableColumnExtra.fxml");
                assertNotNull(result.getNode());
                ShellSqlServerTableColumnExtraController controller =
                        (ShellSqlServerTableColumnExtraController) result.getController();
                assertTrue(getField(controller, "columnKind") instanceof DBColumnKindComboBox);
                DBColumnKindComboBox kind = (DBColumnKindComboBox)
                        getField(controller, "columnKind");
                assertTrue(kind.getItems().contains(SqlServerColumn.KIND_NORMAL));
                assertTrue(kind.getItems().contains(SqlServerColumn.KIND_GENERATED));
                assertTrue(getField(controller, "generatedExpression") instanceof ClearableTextField);
                assertTrue(getField(controller, "generatedStorage") instanceof FXComboBox<?>);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 执行loads表DesignTab处理
     * <p>旧方言表设计页已停用并原路径全文注释保留，SQL Server 表设计走统一公共页。</p>
     *
     * @throws Exception 异常
     */
    @Test
    public void loadsTableDesignTab() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                // 旧 FXML 已整文件注释保留，不能再加载；统一表设计页才能正常装载
                // FXMLResult result = FXMLLoaderExt.loadFromUrl(
                //         "/tabs/sqlserver/table/shellSqlServerTableDesignTab.fxml");
                FXMLResult result = FXMLLoaderExt.loadFromUrl(
                        "/tabs/db/table/shellDBTableDesignTab.fxml");
                assertNotNull(result.getNode());
                assertNotNull(result.getController());
                assertTrue(result.getController() instanceof cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 执行usesOnlySQL服务端IdentityForAutoIncrement处理
     *
     * @throws Exception 异常
     */
    @Test
    public void usesOnlySqlServerIdentityForAutoIncrement() throws Exception {
        ShellSqlServerColumnUtil.init();
        String fxml = Files.readString(Path.of(
                "src/main/resources/tabs/sqlserver/table/shellSqlServerTableColumnExtra.fxml"));
        assertFalse(fxml.contains("AoutoIncrementTypeComboBox"));
        assertFalse(fxml.contains("GENERATED BY DEFAULT"));
        assertFalse(fxml.contains("GENERATED ALWAYS"));
        assertFalse(fxml.contains("BIGSERIAL"));
        assertFalse(fxml.contains("SMALLSERIAL"));
        assertTrue(fxml.contains("IDENTITY"));

        SqlServerTable table = new SqlServerTable();
        table.setSchema("EASYSHELL_SRC");
        table.setName("IDENTITY_TEST");
        SqlServerColumn id = column("id", "int", 1, true);
        id.setNullable(false);
        id.setAutoIncrement(true);
        id.setAutoIncrementType("IDENTITY");
        DBTableCreateParam<SqlServerTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(id)));
        String sql = DBTableCreateSqlGenerator.generateSqlSingle(param, SqlServerTableCreateSqlGenerator.class);
        assertTrue(sql.contains("IDENTITY(1,1)"));
        assertFalse(sql.contains("SERIAL"));
        assertFalse(sql.contains("GENERATED BY DEFAULT"));
        assertFalse(sql.contains("GENERATED ALWAYS"));
        assertFalse(sql.contains("OVERRIDING SYSTEM VALUE"));
    }

    /**
     * 执行keepsOneTrailingSemicolonOnCreatedChangedTriggers处理
     */
    @Test
    public void keepsOneTrailingSemicolonOnCreatedAndChangedTriggers() {
        String body = ShellSqlServerHelper.normalizeTriggerBody(
                "BEGIN INSERT INTO [LOG] ([VALUE]) VALUES ('a'); END;;",
                "AFTER INSERT");
        assertEquals("BEGIN INSERT INTO [LOG] ([VALUE]) VALUES ('a'); END;", body);

        SqlServerTable table = new SqlServerTable();
        table.setSchema("dbo");
        table.setName("TRIGGER_TEST");
        SqlServerTrigger trigger = new SqlServerTrigger();
        trigger.setName("TRG_TRIGGER_TEST");
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("BEGIN INSERT INTO [LOG] ([VALUE]) VALUES ('a'); END;");
        trigger.commitCurrentData();

        DBTableCreateParam<SqlServerTable> createParam = new DBTableCreateParam<>(table);
        createParam.setTable(table);
        createParam.setColumns(DBColumns.of(List.of()));
        createParam.setTriggers(DBTriggers.of(List.of(trigger)));
        String createSql = DBTableCreateSqlGenerator.generateSqlSingle(createParam, SqlServerTableCreateSqlGenerator.class);
        assertTrue(createSql.contains("END;"));
        assertFalse(createSql.contains("END;;"));

        trigger.setDefinition("BEGIN INSERT INTO [LOG] ([VALUE]) VALUES ('a'); END;;");
        trigger.setChanged(true);
        DBTableAlertParam<SqlServerTable> alertParam = new DBTableAlertParam<>(table);
        alertParam.setTable(table);
        alertParam.setTriggers(DBTriggers.of(List.of(trigger)));
        String alertSql = DBTableAlertSqlGenerator.generateSqlSingle(alertParam, SqlServerTableAlertSqlGenerator.class);
        assertTrue(alertSql.contains("END;"));
        assertFalse(alertSql.contains("END;;"));
    }

    /**
     * 执行removes视图头信息BeforeRegeneratingDefinition处理
     */
    @Test
    public void removesViewHeaderBeforeRegeneratingDefinition() {
        assertEquals("SELECT * FROM t_log",
                ShellSqlServerHelper.normalizeViewDefinition(
                        "CREATE VIEW [demo2].[v1] AS\nSELECT * FROM t_log;"));
        assertEquals("SELECT * FROM t_log",
                ShellSqlServerHelper.normalizeViewDefinition(
                        "CREATE OR ALTER VIEW [demo2].[v1] AS SELECT * FROM t_log"));
        assertEquals("SELECT * FROM t_log",
                ShellSqlServerHelper.normalizeViewDefinition(
                        "ALTER VIEW [demo2].[v1] AS SELECT * FROM t_log"));

        SqlServerView view = new SqlServerView();
        view.setName("v1");
        view.setSchema("demo2");
        view.setDefinition("CREATE VIEW [demo2].[v1] AS SELECT * FROM t_log;");
        DBViewAlertParam<SqlServerView> param = new DBViewAlertParam<>(view);
        param.setSchema("demo2");
        param.setView(view);
        String sql = DBViewAlertSqlGenerator.generateSqlSingle(param, SqlServerViewAlertSqlGenerator.class);
        assertEquals(1, sql.toUpperCase(Locale.ROOT).split("CREATE OR ALTER VIEW", -1).length - 1);
        assertFalse(sql.substring(sql.toUpperCase(Locale.ROOT).indexOf(" AS ") + 4)
                .stripLeading().toUpperCase(Locale.ROOT).startsWith("CREATE"));
    }

    /**
     * 执行functionParametersAreAlways输入Only处理
     */
    @Test
    public void functionParametersAreAlwaysInputOnly() {
        SqlServerRoutineParam first = new SqlServerRoutineParam();
        first.setName("first");
        first.setType("INT");
        first.setMode("IN");
        SqlServerRoutineParam second = new SqlServerRoutineParam();
        second.setName("second");
        second.setType("INT");
        second.setMode("OUT");
        SqlServerRoutineParam third = new SqlServerRoutineParam();
        third.setName("third");
        third.setType("INT");
        third.setMode("INOUT");
        second.setFunctionParam(true);
        third.setFunctionParam(true);
        assertEquals("IN", second.getMode());
        assertEquals("IN", third.getMode());

        SqlServerFunction function = new SqlServerFunction();
        function.setName("func1");
        function.setSchema("dbo");
        function.setParams(List.of(first, second, third));
        SqlServerRoutineParam returnParam = new SqlServerRoutineParam();
        returnParam.setType("INT");
        function.setReturnParam(returnParam);
        function.setDefinition("RETURN @first + @second + @third;");
        DBFunctionCreateParam<SqlServerFunction> param = new DBFunctionCreateParam<>(null, "dbo");
        param.setSchema("dbo");
        param.setFunction(function);
        String sql = DBFunctionCreateSqlGenerator.generateSqlSingle(param, SqlServerFunctionCreateSqlGenerator.class);
        assertFalse(sql.toUpperCase(Locale.ROOT).contains(" OUTPUT"));
        assertTrue(sql.contains("RETURNS INT"));
        assertFalse(sql.toUpperCase(Locale.ROOT).contains("RETURNS RECORD"));

        function.setDefinition("""
                CREATE FUNCTION [dbo].[func1] (@first INT, @second INT, @third INT)
                RETURNS INT
                WITH EXECUTE AS CALLER
                AS
                BEGIN
                    RETURN @first + @second + @third;
                END;
                """);
        DBFunctionAlertParam<SqlServerFunction> alertParam = new DBFunctionAlertParam<>(null, "dbo");
        alertParam.setSchema("dbo");
        alertParam.setFunction(function);
        String alertSql = DBFunctionAlertSqlGenerator.generateSqlSingle(alertParam, SqlServerFunctionAlertSqlGenerator.class);
        assertEquals(1, alertSql.toUpperCase(Locale.ROOT).split("CREATE OR ALTER FUNCTION", -1).length - 1);
        assertFalse(alertSql.toUpperCase(Locale.ROOT).contains("CREATE   FUNCTION"));
        assertFalse(alertSql.toUpperCase(Locale.ROOT).contains("AS\nBEGIN\nBEGIN"));

        ShellDBParamModeComboBox functionModes = new ShellDBParamModeComboBox(DBDialect.SQLSERVER, true);
        assertTrue(functionModes.getItems().contains("IN"));
        assertFalse(functionModes.getItems().contains("OUT"));
        assertFalse(functionModes.getItems().contains("INOUT"));
        ShellDBParamModeComboBox procedureModes = new ShellDBParamModeComboBox(DBDialect.SQLSERVER, false);
        assertTrue(procedureModes.getItems().contains("IN"));
        assertTrue(procedureModes.getItems().contains("OUT"));
        assertFalse(procedureModes.getItems().contains("INOUT"));
    }

    /**
     * 执行procedure编辑Keeps创建OrAlterPreserves输出Parameters处理
     */
    @Test
    public void procedureEditKeepsCreateOrAlterAndPreservesOutputParameters() {
        SqlServerRoutineParam first = new SqlServerRoutineParam();
        first.setName("a");
        first.setType("INT");
        first.setMode("IN");
        SqlServerRoutineParam second = new SqlServerRoutineParam();
        second.setName("b");
        second.setType("INT");
        second.setMode("OUT");
        SqlServerRoutineParam third = new SqlServerRoutineParam();
        third.setName("c");
        third.setType("INT");
        third.setMode("OUT");
        SqlServerProcedure procedure = new SqlServerProcedure();
        procedure.setName("px1");
        procedure.setSchema("demo2");
        procedure.setSecurityType("SELF");
        procedure.setParams(List.of(first, second, third));
        procedure.setDefinition("""
                CREATE PROCEDURE [demo2].[px1]
                 @a INT,@b INT OUTPUT,@c INT OUTPUT
                WITH EXECUTE AS SELF
                AS
                BEGIN
                BEGIN
                    RETURN;
                END;
                END;
                """);
        DBProcedureAlertParam<SqlServerProcedure> param = new DBProcedureAlertParam<>(null, "demo2");
        param.setSchema("demo2");
        param.setProcedure(procedure);
        String sql = DBProcedureAlertSqlGenerator.generateSqlSingle(param, SqlServerProcedureAlertSqlGenerator.class);
        assertEquals(1, sql.toUpperCase(Locale.ROOT).split("CREATE OR ALTER PROCEDURE", -1).length - 1);
        assertFalse(sql.toUpperCase(Locale.ROOT).contains("CREATE   PROCEDURE"));
        assertTrue(sql.toUpperCase(Locale.ROOT).contains("WITH EXECUTE AS SELF"));
        assertEquals(2, sql.toUpperCase(Locale.ROOT).split(" OUTPUT", -1).length - 1);
        assertEquals(1, sql.toUpperCase(Locale.ROOT).split("\\bBEGIN\\b", -1).length - 1);
        assertEquals(1, sql.toUpperCase(Locale.ROOT).split("\\bEND\\b", -1).length - 1);
    }

    /**
     * 创建SequenceUsesPositiveDefaults
     */
    @Test
    public void newSequenceUsesPositiveDefaults() {
        String target;
        try {
            target = Files.readString(Path.of(
                    "src/main/java/cn/oyzh/easyshell/trees/sqlserver/schema/ShellSqlServerSchemaTreeItem.java"));
        } catch (Exception ex) {
            throw new AssertionError(ex);
        }
        assertTrue(target.contains("public boolean supportsSequenceOrder()"));
        assertTrue(target.contains("public void applySequenceDefaults(DBSequence sequence)"));
        assertTrue(target.contains("sequence.setMinVal(BigInteger.ONE)"));
        assertTrue(target.contains("sequence.setCurrentVal(BigInteger.ONE)"));
        assertTrue(target.contains("sequence.setIncrementBy(BigInteger.ONE)"));
        SqlServerSequence sequence = new SqlServerSequence();
        sequence.setName("SEQ_DEFAULT");
        sequence.setSchema("dbo");
        DBSequenceCreateParam<SqlServerSequence> param = new DBSequenceCreateParam<>(null, "dbo");
        param.setSchema("dbo");
        param.setSequence(sequence);
        String sql = DBSequenceCreateSqlGenerator.generateSqlSingle(param, SqlServerSequenceCreateSqlGenerator.class);
        assertTrue(sql.contains("INCREMENT BY 1"));
        assertTrue(sql.contains("MINVALUE 1"));
        assertTrue(sql.contains("START WITH 1"));
        assertFalse(sql.contains("NO MINVALUE"));
    }

    /**
     * 执行exposesOnlySQLServer2022TypesParsesSequenceDefaults处理
     *
     * @throws Exception 异常
     */
    @Test
    public void exposesOnlySqlServer2022TypesAndParsesSequenceDefaults() throws Exception {
        ShellSqlServerColumnUtil.init();
        List<String> types = DBColumnFieldManager.fieldNames(DBDialect.SQLSERVER);
        assertEquals(List.of(
                "INT", "BIGINT", "NVARCHAR", "VARCHAR", "DECIMAL", "BIT",
                "DATETIME2", "DATE", "DATETIME", "UNIQUEIDENTIFIER"
        ), types.subList(0, 10));
        assertTrue(types.contains("INT"));
        assertTrue(types.contains("NVARCHAR"));
        assertTrue(types.contains("VARBINARY"));
        assertTrue(types.contains("DATETIMEOFFSET"));
        assertFalse(types.contains("JSONB"));
        assertFalse(types.contains("BYTEA"));
        assertFalse(types.contains("SERIAL"));
        assertFalse(types.contains("BOOLEAN"));
        assertFalse(types.contains("INET"));
        assertFalse(types.contains("POINT"));

        SqlServerColumn sequenceColumn = column("ID", "int", 1, false);
        sequenceColumn.setDefaultValue("(NEXT VALUE FOR [dbo].[SEQ_ORDER])");
        assertTrue(sequenceColumn.isDefaultValueSequence());
        assertEquals("[dbo].[SEQ_ORDER]", sequenceColumn.getSequenceName());
        assertEquals("(NEXT VALUE FOR [dbo].[SEQ_ORDER])", sequenceColumn.getDefaultValueFix());

        SqlServerColumn textColumn = column("TEXT_VALUE", "nvarchar(100)", 2, false);
        DBDataImportConfig config = new DBDataImportConfig();
        config.setDateFormat("yyyy-MM-dd HH:mm:ss");
        assertEquals("", ShellSqlServerDataImportHelper.parameterized(textColumn, "", config));

        String viewFxml = Files.readString(Path.of(
                "src/main/resources/tabs/db/view/shellDBViewDesignTab.fxml"));
        assertTrue(viewFxml.contains("fx:id=\"comment\""));
        assertFalse(viewFxml.contains("SecurityTypeComboBox"));
        assertFalse(viewFxml.contains("AlgorithmComboBox"));

        DBIndexMethodComboBox indexMethod = new DBIndexMethodComboBox(DBDialect.SQLSERVER);
        assertTrue(indexMethod.getItems().contains("CLUSTERED"));
        assertTrue(indexMethod.getItems().contains("NONCLUSTERED"));
        assertFalse(indexMethod.getItems().contains("BTREE"));
        assertFalse(indexMethod.getItems().contains("HASH"));
        assertFalse(indexMethod.getItems().contains("GIN"));

        DBForeignKeyDeletePolicyComboBox foreignKeyPolicy =
                new DBForeignKeyDeletePolicyComboBox(DBDialect.SQLSERVER);
        assertFalse(foreignKeyPolicy.getItems().contains("RESTRICT"));
        assertTrue(foreignKeyPolicy.getItems().contains("SET NULL"));

        DBTriggerPolicyComboBox triggerPolicy =
                new DBTriggerPolicyComboBox(DBDialect.SQLSERVER);
        assertFalse(triggerPolicy.getItems().contains("BEFORE INSERT"));
        assertTrue(triggerPolicy.getItems().contains("INSTEAD OF INSERT"));
    }

    /**
     * 执行loadsAllSQL服务端FxmlPages处理
     *
     * @throws Exception 异常
     */
    @Test
    public void loadsAllSqlServerFxmlPages() throws Exception {
        List<String> resources;
        try (var paths = Files.walk(Path.of("src/main/resources"))) {
            resources = paths.filter(path -> path.toString().endsWith(".fxml"))
                    // 已停用并整体注释的页面不参与加载
                    .filter(path -> !isCommentedOutFxml(path))
                    .map(path -> path.toString().replace('\\', '/'))
                    .filter(path -> path.contains("/sqlserver/"))
                    .map(path -> "/" + Path.of("src/main/resources").relativize(Path.of(path)))
                    .map(path -> path.replace('\\', '/'))
                    .sorted()
                    .toList();
        }
        assertTrue(!resources.isEmpty());
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                for (String resource : resources) {
                    FXMLResult result = FXMLLoaderExt.loadFromUrl(resource);
                    assertNotNull(resource, result.getNode());
                    assertNotNull(resource, result.getController());
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 判断页面是否已停用并整体注释
     *
     * @param file 页面文件
     * @return 是否整体注释
     */
    private static boolean isCommentedOutFxml(Path file) {
        try {
            String content = Files.readString(file);
            // 去掉XML声明后，第一个有效内容为注释即视为整体注释
            String body = content.replaceFirst("(?s)^\\s*<\\?xml.*?\\?>", "").stripLeading();
            return body.startsWith("<!--");
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 执行usesSQL服务端DefaultsIn添加更新连接Forms处理
     *
     * @throws Exception 异常
     */
    @Test
    public void usesSqlServerDefaultsInAddAndUpdateConnectionForms() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                assertConnectionDefaults(FXMLLoaderExt.loadFromUrl(
                                "/fxml/connect/sqlserver/shellAddSqlServerConnect.fxml"),
                        ShellAddSqlServerConnectController.class);
                assertConnectionDefaults(FXMLLoaderExt.loadFromUrl(
                                "/fxml/connect/sqlserver/shellUpdateSqlServerConnect.fxml"),
                        ShellUpdateSqlServerConnectController.class);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 将keepsEdited记录值列表Mapped转换为TheirColumns
     *
     * @throws Exception 异常
     */
    @Test
    public void keepsEditedRecordValuesMappedToTheirColumns() throws Exception {
        ShellSqlServerColumnUtil.init();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                DBColumns<SqlServerColumn> columns = new DBColumns<>(List.of(
                        column("ID", "bigint(8)", 1, true),
                        column("C_INT", "int", 2, false),
                        column("C_DECIMAL", "decimal(20,6)", 3, false),
                        column("C_BIT", "bit", 4, false),
                        column("C_NVARCHAR", "nvarchar(200)", 5, false),
                        column("C_VARBINARY", "varbinary(MAX)", 6, false),
                        column("C_DATETIME2", "datetime2(7)", 7, false),
                        column("C_DATETIMEOFFSET", "datetimeoffset(7)", 8, false),
                        column("C_UUID", "uniqueidentifier", 9, false),
                        column("C_XML", "xml", 10, false)
                ));
                assertTrue(columns.column("C_VARBINARY").supportBinary());
                assertTrue(!columns.column("C_VARBINARY").supportString());
                assertTrue(columns.column("C_DATETIME2").supportTimestamp());
                assertTrue(columns.column("C_DATETIMEOFFSET").supportTimestamp());
                assertTrue(columns.column("C_XML").supportText());
                assertTrue(columns.column("C_BIT").supportBoolean());
                assertTrue(!columns.column("C_BIT").supportBit());
                assertEquals(Types.VARBINARY,
                        ShellSqlServerClient.nullSqlType(columns.column("C_VARBINARY")));
                assertEquals(Types.TIMESTAMP_WITH_TIMEZONE,
                        ShellSqlServerClient.nullSqlType(columns.column("C_DATETIMEOFFSET")));
                assertEquals(Types.TIMESTAMP,
                        ShellSqlServerClient.nullSqlType(columns.column("C_DATETIME2")));
                SqlServerRecord record = new SqlServerRecord(columns);
                for (SqlServerColumn column : columns) {
                    record.putValue(column, null);
                }
                assertTrue(getNode(record, "C_VARBINARY") instanceof BinaryTextFiled);
                assertTrue(getNode(record, "C_DATETIME2") instanceof DateTimeTextField);
                assertTrue(getNode(record, "C_DATETIMEOFFSET") instanceof DateTimeTextField);
                assertTrue(getNode(record, "C_BIT") instanceof BooleanTextFiled);
                setNodeValue(record, "C_INT", 7);
                setNodeValue(record, "C_DECIMAL", new BigDecimal("12.500000"));
                setNodeValue(record, "C_BIT", true);
                setNodeValue(record, "C_NVARCHAR", "中文 O'Reilly");
                setNodeValue(record, "C_VARBINARY", new byte[]{0, 1, 2, (byte) 255});
                setNodeValue(record, "C_DATETIME2", LocalDateTime.of(2026, 11, 22, 10, 20, 30));
                setNodeValue(record, "C_DATETIMEOFFSET", "2026-11-22T10:20:30+08:00");
                setNodeValue(record, "C_UUID", "12345678-1234-5678-1234-567812345678");
                setNodeValue(record, "C_XML", "<root><value>中文</value></root>");

                DBRecordData data = record.getRecordData();
                assertTrue(data.value("C_VARBINARY") instanceof byte[]);
                assertTrue(data.value("C_DATETIME2") instanceof java.util.Date);
                assertTrue(data.value("C_DATETIMEOFFSET") instanceof CharSequence
                        || data.value("C_DATETIMEOFFSET") instanceof java.util.Date);
                assertEquals(true, data.value("C_BIT"));
                assertEquals("中文 O'Reilly", data.value("C_NVARCHAR"));
                assertEquals(7, ((Number) data.value("C_INT")).intValue());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 执行displaysSQL服务端BitAsBoolean处理
     *
     * @throws Exception 异常
     */
    @Test
    public void displaysSqlServerBitAsBoolean() throws Exception {
        ShellSqlServerColumnUtil.init();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                SqlServerColumn bitColumn = column("C_BIT", "bit", 1, false);
                SqlServerRecord record = new SqlServerRecord(DBColumns.of(List.of(bitColumn)));
                record.putValue(bitColumn, true);
                BooleanTextFiled node = (BooleanTextFiled) getNode(record, "C_BIT");
                assertEquals("true", node.getText());
                assertEquals(Boolean.TRUE, node.getValue());

                record.putValue(bitColumn, false);
                assertEquals("false", node.getText());
                assertEquals(Boolean.FALSE, node.getValue());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 执行openingExisting表DesignDoesNotMarkTabChanged处理
     *
     * @throws Exception 异常
     */
    @Test
    public void openingExistingTableDesignDoesNotMarkTabChanged() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<ShellSqlServerClient> clientRef = new AtomicReference<>();
        AtomicReference<TestableTableDesignTab> tabRef = new AtomicReference<>();
        AtomicReference<Thread> loaderRef = new AtomicReference<>();
        CountDownLatch started = new CountDownLatch(1);
        Platform.runLater(() -> {
            ShellSqlServerClient client = null;
            try {
                ShellConnect connect = new ShellConnect();
                connect.setType(ShellPrototype.SQLSERVER);
                connect.setHost("127.0.0.1:14333");
                connect.setDatabase("EASYSHELL_SQLSERVER");
                connect.setUser("sa");
                connect.setPassword("easyshell@2026");
                connect.setSSLMode(false);
                connect.setConnectTimeOut(10);
                client = new ShellSqlServerClient(connect);
                client.start(10000);
                clientRef.set(client);

                TestableTableDesignTab tab = new TestableTableDesignTab();
                tab.loadContentForTest();
                tabRef.set(tab);

                ShellSqlServerTreeView treeView = new ShellSqlServerTreeView();
                treeView.setClient(client);
                ShellSqlServerSchemaTreeItem schemaItem = new ShellSqlServerSchemaTreeItem(
                        client.schema(null, "EASYSHELL_SRC"), treeView);
                treeView.root().addChild(schemaItem);
                SqlServerTable table = client.selectTableSimple(client.tableParam(null, "EASYSHELL_SRC", "COMPLEX_TYPES", false));

                ShellDBTableDesignTabController controller = tab.controllerForTest();
                setField(controller, "target", schemaItem);
                setField(controller, "table", table);
                setField(controller, "newData", false);
                setField(controller, "tableName", table.getName());
                setField(controller, "originalName", table.getName());
                loaderRef.set(new Thread(() -> {
                    try {
                        var method = ShellDBTableDesignTabController.class
                                .getDeclaredMethod("doInit");
                        method.setAccessible(true);
                        method.invoke(controller);
                    } catch (Throwable ex) {
                        error.set(ex);
                    }
                }, "sqlserver-table-design-init-test"));
                loaderRef.get().start();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                started.countDown();
            }
        });
        assertTrue(started.await(10, TimeUnit.SECONDS));
        Thread loader = loaderRef.get();
        if (loader != null) {
            loader.join(20_000);
            assertFalse(loader.isAlive());
        }
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }

        Thread.sleep(500);
        AtomicReference<Boolean> unsaved = new AtomicReference<>();
        AtomicReference<Integer> columnCount = new AtomicReference<>();
        CountDownLatch checked = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                TestableTableDesignTab tab = tabRef.get();
                ShellDBTableDesignTabController controller = tab.controllerForTest();
                unsaved.set(tab.isUnsaved());
                DBStatusTableView<?> columns = (DBStatusTableView<?>) getField(controller, "columnTable");
                columnCount.set(columns.getItems().size());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                checked.countDown();
            }
        });
        assertTrue(checked.await(10, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
        assertFalse(unsaved.get());
        assertTrue(columnCount.get() > 0);

        ShellSqlServerClient client = clientRef.get();
        if (client != null) {
            client.close();
        }
    }

    /**
     * 执行insertsBinary日期时间值列表FromUi记录处理
     *
     * @throws Exception 异常
     */
    @Test
    public void insertsBinaryAndDateTimeValuesFromUiRecord() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            ShellSqlServerClient client = null;
            String table = "COMPLEX_TYPES_UI_SMOKE";
            try {
                ShellSqlServerColumnUtil.init();
                ShellConnect connect = new ShellConnect();
                connect.setType(ShellPrototype.SQLSERVER);
                connect.setHost("127.0.0.1:14333");
                connect.setDatabase("EASYSHELL_SQLSERVER");
                connect.setUser("sa");
                connect.setPassword("easyshell@2026");
                connect.setSSLMode(false);
                connect.setConnectTimeOut(10);
                client = new ShellSqlServerClient(connect);
                client.start(10000);
                client.executeSqlSimple(null, "EASYSHELL_SRC", "DROP TABLE IF EXISTS [EASYSHELL_SRC].["
                        + table + "]");
                client.executeSqlSimple(null, "EASYSHELL_SRC", """
                        CREATE TABLE [EASYSHELL_SRC].[COMPLEX_TYPES_UI_SMOKE] (
                            [ID] BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
                            [C_INT] INT NULL,
                            [C_DECIMAL] DECIMAL(20,6) NULL,
                            [C_BIT] BIT NULL,
                            [C_NVARCHAR] NVARCHAR(200) NULL,
                            [C_VARBINARY] VARBINARY(MAX) NULL,
                            [C_DATETIMEOFFSET] DATETIMEOFFSET(7) NULL,
                            [C_DATETIME2] DATETIME2(7) NULL,
                            [C_UUID] UNIQUEIDENTIFIER NULL,
                            [C_XML] XML NULL
                        )
                        """);
                DBColumns<SqlServerColumn> columns = new DBColumns<>(client.selectColumns(
                        new DBColumnSelectParam(null, "EASYSHELL_SRC", table)));
                SqlServerRecord record = new SqlServerRecord(columns);
                for (SqlServerColumn column : columns) {
                    record.putValue(column, null);
                }
                setNodeValue(record, "C_INT", 7);
                setNodeValue(record, "C_DECIMAL", new BigDecimal("12.500000"));
                setNodeValue(record, "C_BIT", true);
                setNodeValue(record, "C_NVARCHAR", "中文 O'Reilly");
                setNodeValue(record, "C_VARBINARY", new byte[]{0, 1, 2, (byte) 255});
                setNodeValue(record, "C_DATETIME2", LocalDateTime.of(2026, 11, 22, 10, 20, 30));
                setNodeValue(record, "C_UUID", "12345678-1234-5678-1234-567812345678");
                setNodeValue(record, "C_XML", "<root><value>中文</value></root>");

                DBRecordData data = record.getRecordData();
                assertEquals(7, ((Number) data.value("C_INT")).intValue());
                assertEquals("中文 O'Reilly", data.value("C_NVARCHAR"));
                assertEquals(true, data.value("C_BIT"));
                assertTrue(data.value("C_VARBINARY") instanceof byte[]);
                assertEquals(null, data.value("C_DATETIMEOFFSET"));
                assertTrue(data.value("C_DATETIME2") instanceof java.util.Date);

                SqlServerRecordPrimaryKey primaryKey = new SqlServerRecordPrimaryKey();
                primaryKey.init(columns.column("ID"), record);
                DBRecordInsertParam<SqlServerRecordPrimaryKey> param = new DBRecordInsertParam<>(null, "EASYSHELL_SRC");
                param.setSchema("EASYSHELL_SRC");
                param.setTableName(table);
                param.setRecord(data);
                param.setPrimaryKey(primaryKey);
                assertEquals(1, client.insertRecord(param));

                DBRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> selectParam = new DBRecordSelectParam<>(null, "EASYSHELL_SRC");
                selectParam.setSchema("EASYSHELL_SRC");
                selectParam.setTableName(table);
                SqlServerRecord selected = client.selectRecords(selectParam).getFirst();
                assertTrue(selected.getValue("C_VARBINARY") instanceof byte[]);
                assertEquals(true, selected.getValue("C_BIT"));
                assertEquals(null, selected.getValue("C_DATETIMEOFFSET"));
                assertNotNull(selected.getValue("C_DATETIME2"));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                if (client != null) {
                    try {
                        client.executeSqlSimple(null, "EASYSHELL_SRC", "DROP TABLE IF EXISTS [EASYSHELL_SRC].["
                                + table + "]");
                    } catch (Throwable ignored) {
                    }
                    client.close();
                }
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @param position 位置
     * @param autoIncrement autoIncrement
     * @return 处理结果
     */
    private static SqlServerColumn column(String name, String type, int position, boolean autoIncrement) {
        SqlServerColumn column = new SqlServerColumn(name);
        column.setType(type);
        column.setPosition(position);
        column.setAutoIncrement(autoIncrement);
        column.setPrimaryKey(autoIncrement);
        column.setTableName("COMPLEX_TYPES");
        column.setSchema("EASYSHELL_SRC");
        return column;
    }

    /**
     * 设置节点值
     *
     * @param record 记录
     * @param columnName 列名称
     * @param value 值
     */
    private static void setNodeValue(SqlServerRecord record, String columnName, Object value) {
        SqlServerColumn column = record.getColumns().column(columnName);
        Node node = getNode(record, columnName);
        assertTrue(columnName + " node", node instanceof FXTextField);
        ((FXTextField) node).setValue(value);
        record.putValue(column, value);
        ((DBRecordProperty) record.getProperty(columnName)).setChanged(true);
    }

    /**
     * 获取节点
     *
     * @param record 记录
     * @param columnName 列名称
     * @return 获取到的节点
     */
    private static Node getNode(SqlServerRecord record, String columnName) {
        return (Node) ((SqlServerRecordProperty)
                record.getProperty(columnName)).getValue();
    }

    /**
     * 断言连接Defaults
     *
     * @param result 结果
     * @param controllerType controller类型
     * @throws Exception 异常
     */
    private static void assertConnectionDefaults(FXMLResult result, Class<?> controllerType)
            throws Exception {
        assertTrue(controllerType.isInstance(result.getController()));
        Object controller = result.getController();
        assertEquals(1433, ((PortTextField) getField(controller, "hostPort")).getValue().intValue());
        assertEquals("master",
                ((ClearableTextField) getField(controller, "database")).getTextTrim());
        assertEquals("sa", ((ClearableTextField) getField(controller, "userName")).getTextTrim());
    }

    /**
     * 获取字段
     *
     * @param target 目标
     * @param name 名称
     * @return 获取到的字段
     * @throws Exception 异常
     */
    private static Object getField(Object target, String name) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        return field.get(target);
    }

    /**
     * 设置字段
     *
     * @param target 目标
     * @param name 名称
     * @param value 值
     * @throws Exception 异常
     */
    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    /**
     * 沿继承链查找字段
     *
     * @param type 目标类型
     * @param name 字段名称
     * @return 字段
     * @throws Exception 异常
     */
    private static Field findField(Class<?> type, String name) throws Exception {
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static class TestableTableDesignTab extends ShellDBTableDesignTab {

        /**
         * 加载ContentForTest
         */
        private void loadContentForTest() {
            this.loadContent();
        }

        /**
         * 获取controllerForTest
         *
         * @return 处理结果
         */
        private ShellDBTableDesignTabController controllerForTest() {
            return this.controller();
        }
    }
}
