package cn.oyzh.easyshell.db.info;

import cn.oyzh.easyshell.controller.db.info.ShellDBDatabaseInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBEventInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBFunctionInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBIndexInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBProcedureInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBSequenceInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTableInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTriggerInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTypeInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBViewInfoController;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * JDBC 对象信息页公共化架构测试。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBInfoArchitectureTest {

    /**
     * JDBC 方言目录
     */
    private static final List<String> DIALECTS = List.of(
            "mysql", "mariadb", "oracle", "postgresql", "sqlserver", "db2", "dameng", "h2", "sqlite");

    /**
     * 公共信息页 FXML 与控制器
     */
    private static final Map<String, Class<?>> INFO_PAGES = new LinkedHashMap<>();

    static {
        INFO_PAGES.put("/fxml/db/info/shellDBDatabaseInfo.fxml", ShellDBDatabaseInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBIndexInfo.fxml", ShellDBIndexInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBTriggerInfo.fxml", ShellDBTriggerInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBTypeInfo.fxml", ShellDBTypeInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBTableInfo.fxml", ShellDBTableInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBViewInfo.fxml", ShellDBViewInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBFunctionInfo.fxml", ShellDBFunctionInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBProcedureInfo.fxml", ShellDBProcedureInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBEventInfo.fxml", ShellDBEventInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBSequenceInfo.fxml", ShellDBSequenceInfoController.class);
    }

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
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
     * 方言 Info 页面与 data 页面已归档到 legacy 并整体注释，不再参与编译与解析
     */
    @Test
    public void dialectInfoAndDataPagesAreCommentedOut() throws Exception {
        int infoFxml = 0;
        int infoController = 0;
        int dataFxml = 0;
        int dataController = 0;
        for (String dialect : DIALECTS) {
            Path fxmlRoot = Path.of("legacy/src/main/resources/fxml", dialect);
            try (Stream<Path> stream = Files.walk(fxmlRoot)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    String name = file.getFileName().toString();
                    boolean dataFile = file.getParent().getFileName().toString().equals("data");
                    if (!name.endsWith("Info.fxml") && !dataFile) {
                        continue;
                    }
                    String content = Files.readString(file);
                    assertTrue(file.toString(), content.stripLeading().startsWith("<!--")
                            && content.replaceAll("(?s)<!--.*?-->", "").isBlank());
                    if (dataFile) {
                        dataFxml++;
                    } else {
                        infoFxml++;
                    }
                }
            }
            Path controllerRoot = Path.of("legacy/src/main/java/cn/oyzh/easyshell/controller", dialect);
            try (Stream<Path> stream = Files.walk(controllerRoot)) {
                for (Path file : stream.filter(Files::isRegularFile).toList()) {
                    String name = file.getFileName().toString();
                    boolean dataFile = file.getParent().getFileName().toString().equals("data");
                    if (!name.endsWith("InfoController.java") && !dataFile) {
                        continue;
                    }
                    assertTrue(file.toString(), this.isCommentedOut(file));
                    if (dataFile) {
                        dataController++;
                    } else {
                        infoController++;
                    }
                }
            }
        }
        assertEquals(40, infoFxml);
        assertEquals(40, infoController);
        assertEquals(45, dataFxml);
        assertEquals(45, dataController);
    }

    /**
     * 公共 FXML 可被 FXMLLoader 解析
     */
    @Test
    public void commonInfoFxmlLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                for (Map.Entry<String, Class<?>> entry : INFO_PAGES.entrySet()) {
                    FXMLResult result = FXMLLoaderExt.loadFromUrl(entry.getKey());
                    assertNotNull(entry.getKey(), result.getNode());
                    assertEquals(entry.getKey(), entry.getValue(), result.getController().getClass());
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("info page FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("info page FXML load failed", error.get());
        }
    }

    /**
     * 各信息页彼此独立，不共用抽象父类
     */
    @Test
    public void commonInfoPagesAreIndependent() {
        for (Map.Entry<String, Class<?>> entry : INFO_PAGES.entrySet()) {
            Class<?> controller = entry.getValue();
            assertSame(entry.getKey(), StageController.class, controller.getSuperclass());
            assertFalse(entry.getKey(), Modifier.isAbstract(controller.getModifiers()));
        }
    }

    /**
     * 公共信息页注解满足窗口行为要求
     */
    @Test
    public void commonInfoControllersHaveExpectedStageAttributes() {
        for (Map.Entry<String, Class<?>> entry : INFO_PAGES.entrySet()) {
            StageAttribute attribute = entry.getValue().getAnnotation(StageAttribute.class);
            assertNotNull(entry.getKey(), attribute);
            assertEquals(entry.getKey(), attribute.value());
            assertTrue(attribute.multipliable());
            assertEquals(FXStageStyle.EXTENDED, attribute.stageStyle());
            assertEquals(javafx.stage.Modality.APPLICATION_MODAL, attribute.modality());
            assertFalse("FXML 不应写死方言", this.fxmlText(entry.getKey()).contains("dialect=\""));
        }
    }

    /**
     * 信息入口统一收敛到 ShellInfoViewFactory
     */
    @Test
    public void infoEntriesAreRoutedByCommonFactory() throws Exception {
        Map<String, Class<?>> methods = Map.of(
                "databaseInfo", ShellInfoDatabase.class,
                "indexInfo", ShellInfoIndex.class,
                "triggerInfo", ShellInfoTrigger.class,
                "typeInfo", ShellInfoType.class,
                "tableInfo", ShellInfoTable.class,
                "viewInfo", ShellInfoDefinition.class,
                "functionInfo", ShellInfoDefinition.class,
                "procedureInfo", ShellInfoDefinition.class,
                "eventInfo", ShellInfoDefinition.class,
                "sequenceInfo", ShellInfoSequence.class);
        for (Map.Entry<String, Class<?>> entry : methods.entrySet()) {
            Method method = ShellInfoViewFactory.class.getDeclaredMethod(
                    entry.getKey(), ShellInfoProvider.class);
            assertTrue(entry.getKey(), Modifier.isStatic(method.getModifiers()));
            assertEquals(entry.getKey(), void.class, method.getReturnType());
            assertEquals(entry.getKey(), ShellInfoProvider.class, method.getParameterTypes()[0]);
            assertNotNull(entry.getKey(), entry.getValue());
        }
        // SQLite 函数与其它函数共用入口，不再保留专用入口
        try {
            ShellInfoViewFactory.class.getDeclaredMethod("sqliteFunctionInfo", ShellInfoProvider.class);
            throw new AssertionError("SQLite functions should not keep a dedicated info entry");
        } catch (NoSuchMethodException ignored) {
            // 符合预期
        }
    }

    /**
     * 方言 ViewFactory 不再保留信息页跳转
     */
    @Test
    public void dialectViewFactoriesHaveNoInfoEntries() throws Exception {
        Map<String, String> factoryNames = Map.of(
                "mysql", "ShellMysqlViewFactory.java",
                "mariadb", "ShellMariadbViewFactory.java",
                "oracle", "ShellOracleViewFactory.java",
                "postgresql", "ShellPostgresqlViewFactory.java",
                "sqlserver", "ShellSqlServerViewFactory.java",
                "db2", "ShellDb2ViewFactory.java",
                "dameng", "ShellDamengViewFactory.java",
                "h2", "ShellH2ViewFactory.java",
                "sqlite", "ShellSqliteViewFactory.java");
        for (String dialect : DIALECTS) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/util", dialect, factoryNames.get(dialect));
            String content = Files.readString(file);
            assertFalse(dialect, content.contains("Info"));
        }
    }

    /**
     * 各类型树节点均通过公共工厂打开信息页
     */
    @Test
    public void everyJdbcObjectTreeItemRoutesToCommonFactory() throws Exception {
        List<String> types = List.of("TableTreeItem", "ViewTreeItem", "FunctionTreeItem",
                "ProcedureTreeItem", "EventTreeItem", "SequenceTreeItem");
        int count = 0;
        for (String dialect : DIALECTS) {
            Path root = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect);
            if (!Files.isDirectory(root)) {
                continue;
            }
            try (Stream<Path> stream = Files.walk(root)) {
                for (Path node : stream.filter(Files::isRegularFile).toList()) {
                    String name = node.getFileName().toString().replace(".java", "");
                    if (types.stream().noneMatch(name::endsWith) || name.contains("sTreeItem")) {
                        continue;
                    }
                    String content = Files.readString(node);
                    // 不提供信息页入口的对象不需要跳转
                    if (content.contains("infoSupported")) {
                        continue;
                    }
                    assertFalse(node.toString(), content.contains("loadInfoData"));
                    // 信息页入口已上提到公共基类（ShellDB*TreeItem），方言子类只需继承，
                    // 因此本类不含工厂调用、但公共基类含时同样视为已接入公共工厂
                    assertTrue(node.toString(), content.contains("ShellInfoViewFactory.")
                            || this.commonBaseProvidesInfoFactory(name, types));
                    assertFalse(node.toString(), content.contains("sqliteFunctionInfo"));
                    count++;
                }
            }
        }
        assertEquals(18, count);
    }

    /**
     * 判断对象树节点的公共基类是否统一提供信息页工厂
     * <p>
     * 方言节点继承 {@code ShellDB*TreeItem}，信息页入口由基类统一实现，
     * 子类不再重复声明 {@code ShellInfoViewFactory} 调用。
     *
     * @param name  节点类名
     * @param types 对象类型后缀集合
     * @return 是否由公共基类提供
     * @throws IOException 读取异常
     */
    private boolean commonBaseProvidesInfoFactory(String name, List<String> types) throws IOException {
        String type = types.stream().filter(name::endsWith).findFirst().orElse(null);
        if (type == null) {
            return false;
        }
        Path base = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object", "ShellDB" + type + ".java");
        return Files.exists(base) && Files.readString(base).contains("ShellInfoViewFactory.");
    }

    /**
     * 信息数据按对象类型覆盖各自字段
     */
    @Test
    public void infoDataShapesAreComplete() {
        ShellInfoTable table = ShellInfoTable.of(DBDialect.MYSQL, "t")
                .comment("c")
                .engine("InnoDB")
                .charset("utf8mb4")
                .collation("utf8mb4_general_ci")
                .rowFormat("Dynamic")
                .autoIncrement("10")
                .createDefinition("CREATE TABLE t (id INT)");
        assertEquals(DBDialect.MYSQL, table.getDialect());
        assertTrue(table.hasComment());
        assertTrue(table.hasEngine());
        assertTrue(table.hasCharset());
        assertTrue(table.hasCollation());
        assertTrue(table.hasRowFormat());
        assertTrue(table.hasAutoIncrement());
        assertTrue(table.hasCreateDefinition());
        assertFalse(table.hasTableSpace());
        assertFalse(table.hasType());
        assertFalse(table.hasWithoutRowid());
        assertFalse(table.hasStrict());

        ShellInfoTable sqliteTable = ShellInfoTable.of(DBDialect.SQLITE, "t")
                .type("table")
                .withoutRowid("true")
                .strict("false");
        assertTrue(sqliteTable.hasType());
        assertTrue(sqliteTable.hasWithoutRowid());
        assertTrue(sqliteTable.hasStrict());

        ShellInfoDefinition routine = ShellInfoDefinition.of(DBDialect.ORACLE, "f")
                .definition("BEGIN END;")
                .createDefinition("CREATE FUNCTION f");
        assertEquals("f", routine.getName());
        assertTrue(routine.hasDefinition());
        assertFalse(routine.hasComment());
        assertTrue(routine.hasCreateDefinition());

        ShellInfoSequence sequence = ShellInfoSequence.of(DBDialect.DB2, "s")
                .minVal("1")
                .order("N")
                .cycle("N");
        assertTrue(sequence.hasMinVal());
        assertFalse(sequence.hasMaxVal());
        assertEquals("N", sequence.getOrder());
        assertFalse(sequence.hasCreateDefinition());
    }

    /**
     * 新增四类信息数据覆盖各自字段
     */
    @Test
    public void extraInfoDataShapesAreComplete() {
        ShellInfoDatabase database = ShellInfoDatabase.of(DBDialect.MYSQL, "demo")
                .charset("utf8mb4")
                .collation("utf8mb4_general_ci")
                .owner("root")
                .encoding("UTF-8")
                .version("9.4")
                .filePath("/data/demo")
                .size("1024")
                .user("root")
                .schema("public")
                .product("MySQL")
                .details("pageSize: 4096")
                .comment("demo db")
                .createDefinition("CREATE DATABASE demo");
        assertEquals("demo", database.getName());
        assertEquals(DBDialect.MYSQL, database.getDialect());
        assertTrue(database.hasCharset());
        assertTrue(database.hasCollation());
        assertTrue(database.hasOwner());
        assertTrue(database.hasEncoding());
        assertTrue(database.hasVersion());
        assertTrue(database.hasFilePath());
        assertTrue(database.hasSize());
        assertTrue(database.hasUser());
        assertTrue(database.hasSchema());
        assertTrue(database.hasProduct());
        assertTrue(database.hasDetails());
        assertTrue(database.hasComment());
        assertTrue(database.hasCreateDefinition());

        ShellInfoIndex index = ShellInfoIndex.of(DBDialect.POSTGRESQL, "idx_t_id")
                .tableName("t")
                .type("UNIQUE BTREE")
                .method("btree")
                .columns("id")
                .comment("primary lookup")
                .createDefinition("CREATE UNIQUE INDEX idx_t_id ON t (id)");
        assertEquals("idx_t_id", index.getName());
        assertTrue(index.hasTableName());
        assertTrue(index.hasType());
        assertTrue(index.hasMethod());
        assertTrue(index.hasColumns());
        assertTrue(index.hasComment());
        assertTrue(index.hasCreateDefinition());

        ShellInfoTrigger trigger = ShellInfoTrigger.of(DBDialect.ORACLE, "trg_t")
                .tableName("t")
                .policy("BEFORE INSERT")
                .definition("BEGIN NULL; END;")
                .createDefinition("CREATE TRIGGER trg_t BEFORE INSERT ON t");
        assertEquals("trg_t", trigger.getName());
        assertTrue(trigger.hasTableName());
        assertTrue(trigger.hasPolicy());
        assertTrue(trigger.hasDefinition());
        assertTrue(trigger.hasCreateDefinition());

        ShellInfoType type = ShellInfoType.of(DBDialect.POSTGRESQL, "status")
                .objectType("ENUM")
                .definition("CREATE TYPE status AS ENUM ('ON', 'OFF')")
                .bodyDefinition("CREATE TYPE BODY status")
                .dependencies("schema.flag")
                .createDefinition("CREATE TYPE status AS ENUM ('ON', 'OFF')");
        assertEquals("status", type.getName());
        assertTrue(type.hasObjectType());
        assertTrue(type.hasDefinition());
        assertTrue(type.hasBodyDefinition());
        assertTrue(type.hasDependencies());
        assertTrue(type.hasCreateDefinition());
    }

    /**
     * 四类树节点统一通过公共工厂打开信息页
     */
    @Test
    public void extraTreeItemsRouteToCommonFactory() throws Exception {
        Map<String, String> entries = Map.of(
                "ShellDBIndexTreeItem.java", "MenuItemHelper.indexInfo(this::showInfo)",
                "ShellDBTriggerTreeItem.java", "MenuItemHelper.triggerInfo(this::showInfo)",
                "ShellDBTypeTreeItem.java", "MenuItemHelper.typeInfo(this::showInfo)",
                "ShellDBDatabaseTreeItem.java", "MenuItemHelper.databaseInfo(this::showInfo)");
        for (Map.Entry<String, String> entry : entries.entrySet()) {
            Path file = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/object", entry.getKey());
            if (!Files.exists(file)) {
                file = Path.of("src/main/java/cn/oyzh/easyshell/trees/db/scope", entry.getKey());
            }
            String content = Files.readString(file);
            assertTrue(entry.getKey(), content.contains(entry.getValue()));
            assertTrue(entry.getKey(), content.contains("ShellInfoViewFactory."));
        }
    }

    /**
     * 不存在定义、注释与 DDL 时不产生空白区域
     */
    @Test
    public void absentSectionsAreHidden() {
        ShellInfoTable table = ShellInfoTable.of(DBDialect.H2, "t");
        assertFalse(table.hasComment());
        assertFalse(table.hasCreateDefinition());
        assertFalse(table.hasEngine());
        assertFalse(table.hasTableSpace());
        assertFalse(table.hasType());

        ShellInfoDefinition view = ShellInfoDefinition.of(DBDialect.H2, "v");
        assertFalse(view.hasDefinition());
        assertFalse(view.hasComment());
        assertFalse(view.hasCreateDefinition());

        ShellInfoSequence sequence = ShellInfoSequence.of(DBDialect.ORACLE, "s");
        assertFalse(sequence.hasMinVal());
        assertFalse(sequence.hasMaxVal());
        assertFalse(sequence.hasCurrentVal());
        assertFalse(sequence.hasIncrementBy());
        assertFalse(sequence.hasCreateDefinition());
    }

    /**
     * 函数/过程信息页必须走 full 查询参数，否则 DDL 页签拿不到 SHOW CREATE 结果
     */
    @Test
    public void routineInfoLoadersRequestFullDdl() throws Exception {
        String function = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/trees/db/object/ShellDBFunctionTreeItem.java"));
        assertTrue(function, function.contains("this.client().functionParam("));
        assertFalse(function, function.contains(
                "new DBFunctionSelectParam(this.dbName(), this.schema(), this.functionName())"));

        String procedure = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/trees/db/object/ShellDBProcedureTreeItem.java"));
        assertTrue(procedure, procedure.contains("this.client().procedureParam("));
        assertFalse(procedure, procedure.contains(
                "new DBProcedureSelectParam(this.dbName(), this.schema(), this.procedureName())"));
    }

    /**
     * Mongo 原有信息页不受影响
     */
    @Test
    public void mongoInfoPagesRemain() throws Exception {
        for (String resource : List.of(
                "/fxml/mongo/function/shellMongoFunctionInfo.fxml",
                "/fxml/mongo/view/shellMongoViewInfo.fxml",
                "/fxml/mongo/collection/shellMongoCollectionInfo.fxml")) {
            assertNotNull(resource, this.getClass().getResource(resource));
        }
        assertNotNull(Class.forName("cn.oyzh.easyshell.controller.mongo.function.ShellMongoFunctionInfoController"));
        assertNotNull(Class.forName("cn.oyzh.easyshell.controller.mongo.view.ShellMongoViewInfoController"));
        assertNotNull(Class.forName("cn.oyzh.easyshell.controller.mongo.collection.ShellMongoCollectionInfoController"));
    }

    /**
     * 判断文件是否整体注释
     *
     * @param file 文件
     * @return 结果
     */
    private boolean isCommentedOut(Path file) throws IOException {
        for (String line : Files.readAllLines(file)) {
            if (!line.isBlank() && !line.stripLeading().startsWith("//")) {
                return false;
            }
        }
        return true;
    }

    /**
     * 读取 FXML 文本
     *
     * @param resource 资源路径
     * @return 文本
     */
    private String fxmlText(String resource) {
        try (var input = this.getClass().getResourceAsStream(resource)) {
            assertNotNull(resource, input);
            return new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new AssertionError(ex);
        }
    }
}
