package cn.oyzh.easyshell.popups.db;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 弹窗架构测试。
 * <p>
 * 各数据库的字段选择、索引字段选择、字段信息、数据枚举、记录过滤弹窗
 * 统一收敛到 {@code cn.oyzh.easyshell.popups.db} 下的 {@code ShellDB*PopupController}，
 * 配套的字段多选列表与索引字段选择列表统一到 {@code cn.oyzh.easyshell.fx.db}；
 * 旧方言弹窗与列表组件整体保留为注释。H2/SQLite 的索引字段弹窗与
 * Mongo 的字段信息、记录过滤弹窗因结构差异保留独立实现。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBPopupArchitectureTest {

    /**
     * 统一弹窗控制器与对应 FXML
     */
    private static final List<String[]> POPUPS = List.of(
            new String[]{"ShellDBColumnFieldPopupController", "shellDBColumnFieldPopup.fxml"},
            new String[]{"ShellDBIndexFieldPopupController", "shellDBIndexFieldPopup.fxml"},
            new String[]{"ShellDBFieldInfoPopupController", "shellDBFieldInfoPopup.fxml"},
            new String[]{"ShellDBRecordEnumPopupController", "shellDBRecordEnumPopup.fxml"},
            new String[]{"ShellDBRecordFilterPopupController", "shellDBRecordFilterPopup.fxml"});

    /**
     * 已停用的方言弹窗控制器
     */
    private static final List<String> OLD_CONTROLLERS = List.of(
            // ColumnField
            "popups/dameng/ShellDamengColumnFieldPopupController.java",
            "popups/db2/ShellDb2ColumnFieldPopupController.java",
            "popups/mariadb/ShellMariadbColumnFieldPopupController.java",
            "popups/mysql/ShellMysqlColumnFieldPopupController.java",
            "popups/oracle/ShellOracleColumnFieldPopupController.java",
            "popups/postgresql/ShellPostgresqlColumnFieldPopupController.java",
            "popups/sqlserver/ShellSqlServerColumnFieldPopupController.java",
            // IndexField
            "popups/dameng/ShellDamengIndexFieldPopupController.java",
            "popups/db2/ShellDb2IndexFieldPopupController.java",
            "popups/h2/ShellH2IndexFieldPopupController.java",
            "popups/mariadb/ShellMariadbIndexFieldPopupController.java",
            "popups/mysql/ShellMysqlIndexFieldPopupController.java",
            "popups/oracle/ShellOracleIndexFieldPopupController.java",
            "popups/postgresql/ShellPostgresqlIndexFieldPopupController.java",
            "popups/sqlite/ShellSqliteIndexFieldPopupController.java",
            "popups/sqlserver/ShellSqlServerIndexFieldPopupController.java",
            // RecordEnum
            "popups/dameng/ShellDamengRecordEnumPopupController.java",
            "popups/db2/ShellDb2RecordEnumPopupController.java",
            "popups/mariadb/ShellMariadbRecordEnumPopupController.java",
            "popups/mysql/ShellMysqlRecordEnumPopupController.java",
            "popups/oracle/ShellOracleRecordEnumPopupController.java",
            "popups/postgresql/ShellPostgresqlRecordEnumPopupController.java",
            "popups/sqlserver/ShellSqlServerRecordEnumPopupController.java",
            // FieldInfo
            "popups/dameng/ShellDamengFieldInfoPopupController.java",
            "popups/db2/ShellDb2FieldInfoPopupController.java",
            "popups/h2/ShellH2FieldInfoPopupController.java",
            "popups/mariadb/ShellMariadbFieldInfoPopupController.java",
            "popups/mysql/ShellMysqlFieldInfoPopupController.java",
            "popups/oracle/ShellOracleFieldInfoPopupController.java",
            "popups/postgresql/ShellPostgresqlFieldInfoPopupController.java",
            "popups/sqlite/ShellSqliteFieldInfoPopupController.java",
            "popups/sqlserver/ShellSqlServerFieldInfoPopupController.java",
            // RecordFilter
            "popups/dameng/ShellDamengRecordFilterPopupController.java",
            "popups/db2/ShellDb2RecordFilterPopupController.java",
            "popups/h2/ShellH2RecordFilterPopupController.java",
            "popups/mariadb/ShellMariadbRecordFilterPopupController.java",
            "popups/mysql/ShellMysqlRecordFilterPopupController.java",
            "popups/oracle/ShellOracleRecordFilterPopupController.java",
            "popups/postgresql/ShellPostgresqlRecordFilterPopupController.java",
            "popups/sqlite/ShellSqliteRecordFilterPopupController.java",
            "popups/sqlserver/ShellSqlServerRecordFilterPopupController.java");

    /**
     * 已停用的方言列表组件
     */
    private static final List<String> OLD_LIST_VIEWS = List.of(
            "fx/dameng/table/ShellDamengColumnListView.java",
            "fx/db2/table/ShellDb2ColumnListView.java",
            "fx/mariadb/table/ShellMariadbColumnListView.java",
            "fx/mysql/table/ShellMysqlColumnListView.java",
            "fx/oracle/table/ShellOracleColumnListView.java",
            "fx/postgresql/table/ShellPostgresqlColumnListView.java",
            "fx/sqlserver/table/ShellSqlServerColumnListView.java",
            "fx/dameng/table/ShellDamengIndexColumnListView.java",
            "fx/db2/table/ShellDb2IndexColumnListView.java",
            "fx/h2/table/ShellH2IndexColumnListView.java",
            "fx/mariadb/table/ShellMariadbIndexColumnListView.java",
            "fx/mysql/table/ShellMysqlIndexColumnListView.java",
            "fx/oracle/table/ShellOracleIndexColumnListView.java",
            "fx/postgresql/table/ShellPostgresqlIndexColumnListView.java",
            "fx/sqlite/table/ShellSqliteIndexColumnListView.java",
            "fx/sqlserver/table/ShellSqlServerIndexColumnListView.java");

    /**
     * 项目源码根目录
     */
    private static final Path ROOT = Path.of("src/main/java/cn/oyzh/easyshell");

    /**
     * 归档源码根目录
     */
    private static final Path LEGACY_ROOT = Path.of("legacy/src/main/java/cn/oyzh/easyshell");

    /**
     * 资源根目录
     */
    private static final Path RESOURCES = Path.of("src/main/resources");

    /**
     * 统一弹窗控制器存在且指向统一 FXML，FXML 引用统一控制器
     */
    @Test
    public void unifiedPopupsPointToUnifiedFXML() throws Exception {
        for (String[] popup : POPUPS) {
            String controller = popup[0];
            String fxml = popup[1];
            Path controllerPath = ROOT.resolve("popups/db/" + controller + ".java");
            Path fxmlPath = RESOURCES.resolve("popups/db/" + fxml);
            assertTrue(controller + " 不存在", Files.exists(controllerPath));
            assertTrue(fxml + " 不存在", Files.exists(fxmlPath));
            String content = Files.readString(controllerPath);
            assertTrue(controller + " 未指向统一 FXML", content.contains("\"db/" + fxml + "\""));
            String fxmlContent = Files.readString(fxmlPath);
            assertTrue(fxml + " 未绑定统一控制器", fxmlContent.contains("cn.oyzh.easyshell.popups.db." + controller));
        }
    }

    /**
     * 旧方言弹窗与列表组件全部停用并归档到 legacy
     */
    @Test
    public void dialectPopupsAreDeprecated() throws Exception {
        for (String item : OLD_CONTROLLERS) {
            String content = Files.readString(LEGACY_ROOT.resolve(item));
            assertTrue(item + " 未停用", content.startsWith("// 已停用"));
        }
        for (String item : OLD_LIST_VIEWS) {
            String content = Files.readString(LEGACY_ROOT.resolve(item));
            assertTrue(item + " 未停用", content.startsWith("// 已停用"));
        }
    }

    /**
     * 调用方统一使用新弹窗：记录页过滤弹窗携带 filterSupplier，字段信息弹窗携带 tags
     */
    @Test
    public void callersUseUnifiedPopups() throws Exception {
        int filterCallers = 0;
        int infoCallers = 0;
        try (Stream<Path> stream = Files.walk(ROOT)) {
            for (Path item : stream.filter(p -> p.toString().endsWith(".java")).toList()) {
                String content = Files.readString(item);
                if (content.contains("ShellDBRecordFilterPopupController.class")) {
                    assertTrue(item + " 缺少 filterSupplier", content.contains("filterSupplier"));
                    filterCallers++;
                }
                if (content.contains("ShellDBFieldInfoPopupController.class")) {
                    assertTrue(item + " 缺少 tags 属性", content.contains("setProp(\"tags\""));
                    infoCallers++;
                }
            }
        }
        assertEquals("记录过滤弹窗调用方数量不符", 19, filterCallers);
        assertEquals("字段信息弹窗调用方数量不符", 11, infoCallers);
    }

    /**
     * 列表组件统一后，调用方不再引用方言列表
     */
    @Test
    public void callersUseUnifiedListViews() throws Exception {
        List<String> dialectViews = List.of(
                "ShellDamengColumnListView", "ShellDb2ColumnListView", "ShellMariadbColumnListView",
                "ShellMysqlColumnListView", "ShellOracleColumnListView", "ShellPostgresqlColumnListView",
                "ShellSqlServerColumnListView", "ShellDamengIndexColumnListView", "ShellDb2IndexColumnListView",
                "ShellH2IndexColumnListView", "ShellMariadbIndexColumnListView", "ShellMysqlIndexColumnListView",
                "ShellOracleIndexColumnListView", "ShellPostgresqlIndexColumnListView",
                "ShellSqliteIndexColumnListView", "ShellSqlServerIndexColumnListView");
        try (Stream<Path> stream = Files.walk(ROOT)) {
            for (Path item : stream.filter(p -> p.toString().endsWith(".java")).toList()) {
                if (item.startsWith(ROOT.resolve("popups")) || item.startsWith(ROOT.resolve("fx"))) {
                    continue;
                }
                String content = Files.readString(item);
                for (String view : dialectViews) {
                    assertFalse(item + " 引用已停用组件 " + view, content.contains(view));
                }
            }
        }
    }
}
