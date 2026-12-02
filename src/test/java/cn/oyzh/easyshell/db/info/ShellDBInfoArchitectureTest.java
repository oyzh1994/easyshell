package cn.oyzh.easyshell.db.info;

import cn.oyzh.easyshell.controller.db.info.ShellDBEventInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBFunctionInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBProcedureInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBSequenceInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTableInfoController;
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
        INFO_PAGES.put("/fxml/db/info/shellDBTableInfo.fxml", ShellDBTableInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBViewInfo.fxml", ShellDBViewInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBFunctionInfo.fxml", ShellDBFunctionInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBProcedureInfo.fxml", ShellDBProcedureInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBEventInfo.fxml", ShellDBEventInfoController.class);
        INFO_PAGES.put("/fxml/db/info/shellDBSequenceInfo.fxml", ShellDBSequenceInfoController.class);
    }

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
     * 方言 Info 页面与 data 页面保留，但整体注释，不再参与编译与解析
     */
    @Test
    public void dialectInfoAndDataPagesAreCommentedOut() throws Exception {
        int infoFxml = 0;
        int infoController = 0;
        int dataFxml = 0;
        int dataController = 0;
        for (String dialect : DIALECTS) {
            Path fxmlRoot = Path.of("src/main/resources/fxml", dialect);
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
            Path controllerRoot = Path.of("src/main/java/cn/oyzh/easyshell/controller", dialect);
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
     * 信息入口统一收敛到 ShellDBInfoViewFactory
     */
    @Test
    public void infoEntriesAreRoutedByCommonFactory() throws Exception {
        Map<String, Class<?>> methods = Map.of(
                "tableInfo", ShellDBTableInfoData.class,
                "viewInfo", ShellDBDefinitionInfoData.class,
                "functionInfo", ShellDBDefinitionInfoData.class,
                "procedureInfo", ShellDBDefinitionInfoData.class,
                "eventInfo", ShellDBDefinitionInfoData.class,
                "sequenceInfo", ShellDBSequenceInfoData.class);
        for (Map.Entry<String, Class<?>> entry : methods.entrySet()) {
            Method method = ShellDBInfoViewFactory.class.getDeclaredMethod(
                    entry.getKey(), ShellDBInfoProvider.class);
            assertTrue(entry.getKey(), Modifier.isStatic(method.getModifiers()));
            assertEquals(entry.getKey(), void.class, method.getReturnType());
            assertEquals(entry.getKey(), ShellDBInfoProvider.class, method.getParameterTypes()[0]);
            assertNotNull(entry.getKey(), entry.getValue());
        }
        // SQLite 函数与其它函数共用入口，不再保留专用入口
        try {
            ShellDBInfoViewFactory.class.getDeclaredMethod("sqliteFunctionInfo", ShellDBInfoProvider.class);
            throw new AssertionError("SQLite 函数不应保留专用信息入口");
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
                    if (content.contains("DBObjectCapability.INFO")) {
                        continue;
                    }
                    assertFalse(node.toString(), content.contains("loadInfoData"));
                    assertTrue(node.toString(), content.contains("ShellDBInfoViewFactory."));
                    assertFalse(node.toString(), content.contains("sqliteFunctionInfo"));
                    count++;
                }
            }
        }
        assertEquals(40, count);
    }

    /**
     * 信息数据按对象类型覆盖各自字段
     */
    @Test
    public void infoDataShapesAreComplete() {
        ShellDBTableInfoData table = ShellDBTableInfoData.of(DBDialect.MYSQL, "t")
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

        ShellDBTableInfoData sqliteTable = ShellDBTableInfoData.of(DBDialect.SQLITE, "t")
                .type("table")
                .withoutRowid("true")
                .strict("false");
        assertTrue(sqliteTable.hasType());
        assertTrue(sqliteTable.hasWithoutRowid());
        assertTrue(sqliteTable.hasStrict());

        ShellDBDefinitionInfoData routine = ShellDBDefinitionInfoData.of(DBDialect.ORACLE, "f")
                .definition("BEGIN END;")
                .createDefinition("CREATE FUNCTION f");
        assertEquals("f", routine.getName());
        assertTrue(routine.hasDefinition());
        assertFalse(routine.hasComment());
        assertTrue(routine.hasCreateDefinition());

        ShellDBSequenceInfoData sequence = ShellDBSequenceInfoData.of(DBDialect.DB2, "s")
                .minVal("1")
                .order("N")
                .cycle("N");
        assertTrue(sequence.hasMinVal());
        assertFalse(sequence.hasMaxVal());
        assertEquals("N", sequence.getOrder());
        assertFalse(sequence.hasCreateDefinition());
    }

    /**
     * 不存在定义、注释与 DDL 时不产生空白区域
     */
    @Test
    public void absentSectionsAreHidden() {
        ShellDBTableInfoData table = ShellDBTableInfoData.of(DBDialect.H2, "t");
        assertFalse(table.hasComment());
        assertFalse(table.hasCreateDefinition());
        assertFalse(table.hasEngine());
        assertFalse(table.hasTableSpace());
        assertFalse(table.hasType());

        ShellDBDefinitionInfoData view = ShellDBDefinitionInfoData.of(DBDialect.H2, "v");
        assertFalse(view.hasDefinition());
        assertFalse(view.hasComment());
        assertFalse(view.hasCreateDefinition());

        ShellDBSequenceInfoData sequence = ShellDBSequenceInfoData.of(DBDialect.ORACLE, "s");
        assertFalse(sequence.hasMinVal());
        assertFalse(sequence.hasMaxVal());
        assertFalse(sequence.hasCurrentVal());
        assertFalse(sequence.hasIncrementBy());
        assertFalse(sequence.hasCreateDefinition());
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
