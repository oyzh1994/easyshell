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
            "dameng/popups/ShellDamengColumnFieldPopupController.java",
            "db2/popups/ShellDb2ColumnFieldPopupController.java",
            "mariadb/popups/ShellMariadbColumnFieldPopupController.java",
            "mysql/popups/ShellMysqlColumnFieldPopupController.java",
            "oracle/popups/ShellOracleColumnFieldPopupController.java",
            "postgresql/popups/ShellPostgresqlColumnFieldPopupController.java",
            "sqlserver/popups/ShellSqlServerColumnFieldPopupController.java",
            // IndexField
            "dameng/popups/ShellDamengIndexFieldPopupController.java",
            "db2/popups/ShellDb2IndexFieldPopupController.java",
            "h2/popups/ShellH2IndexFieldPopupController.java",
            "mariadb/popups/ShellMariadbIndexFieldPopupController.java",
            "mysql/popups/ShellMysqlIndexFieldPopupController.java",
            "oracle/popups/ShellOracleIndexFieldPopupController.java",
            "postgresql/popups/ShellPostgresqlIndexFieldPopupController.java",
            "sqlite/popups/ShellSqliteIndexFieldPopupController.java",
            "sqlserver/popups/ShellSqlServerIndexFieldPopupController.java",
            // RecordEnum
            "dameng/popups/ShellDamengRecordEnumPopupController.java",
            "db2/popups/ShellDb2RecordEnumPopupController.java",
            "mariadb/popups/ShellMariadbRecordEnumPopupController.java",
            "mysql/popups/ShellMysqlRecordEnumPopupController.java",
            "oracle/popups/ShellOracleRecordEnumPopupController.java",
            "postgresql/popups/ShellPostgresqlRecordEnumPopupController.java",
            "sqlserver/popups/ShellSqlServerRecordEnumPopupController.java",
            // FieldInfo
            "dameng/popups/ShellDamengFieldInfoPopupController.java",
            "db2/popups/ShellDb2FieldInfoPopupController.java",
            "h2/popups/ShellH2FieldInfoPopupController.java",
            "mariadb/popups/ShellMariadbFieldInfoPopupController.java",
            "mysql/popups/ShellMysqlFieldInfoPopupController.java",
            "oracle/popups/ShellOracleFieldInfoPopupController.java",
            "postgresql/popups/ShellPostgresqlFieldInfoPopupController.java",
            "sqlite/popups/ShellSqliteFieldInfoPopupController.java",
            "sqlserver/popups/ShellSqlServerFieldInfoPopupController.java",
            // RecordFilter
            "dameng/popups/ShellDamengRecordFilterPopupController.java",
            "db2/popups/ShellDb2RecordFilterPopupController.java",
            "h2/popups/ShellH2RecordFilterPopupController.java",
            "mariadb/popups/ShellMariadbRecordFilterPopupController.java",
            "mysql/popups/ShellMysqlRecordFilterPopupController.java",
            "oracle/popups/ShellOracleRecordFilterPopupController.java",
            "postgresql/popups/ShellPostgresqlRecordFilterPopupController.java",
            "sqlite/popups/ShellSqliteRecordFilterPopupController.java",
            "sqlserver/popups/ShellSqlServerRecordFilterPopupController.java");

    /**
     * 已停用的方言列表组件
     */
    private static final List<String> OLD_LIST_VIEWS = List.of(
            "dameng/fx/table/ShellDamengColumnListView.java",
            "db2/fx/table/ShellDb2ColumnListView.java",
            "mariadb/fx/table/ShellMariadbColumnListView.java",
            "mysql/fx/table/ShellMysqlColumnListView.java",
            "oracle/fx/table/ShellOracleColumnListView.java",
            "postgresql/fx/table/ShellPostgresqlColumnListView.java",
            "sqlserver/fx/table/ShellSqlServerColumnListView.java",
            "dameng/fx/table/ShellDamengIndexColumnListView.java",
            "db2/fx/table/ShellDb2IndexColumnListView.java",
            "h2/fx/table/ShellH2IndexColumnListView.java",
            "mariadb/fx/table/ShellMariadbIndexColumnListView.java",
            "mysql/fx/table/ShellMysqlIndexColumnListView.java",
            "oracle/fx/table/ShellOracleIndexColumnListView.java",
            "postgresql/fx/table/ShellPostgresqlIndexColumnListView.java",
            "sqlite/fx/table/ShellSqliteIndexColumnListView.java",
            "sqlserver/fx/table/ShellSqlServerIndexColumnListView.java");

    /**
     * 项目源码根目录
     */
    private static final Path ROOT = Path.of("src/main/java/cn/oyzh/easyshell");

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
     * 旧方言弹窗与列表组件全部停用
     */
    @Test
    public void dialectPopupsAreDeprecated() throws Exception {
        for (String item : OLD_CONTROLLERS) {
            String content = Files.readString(ROOT.resolve(item));
            assertTrue(item + " 未停用", content.startsWith("// 已停用"));
        }
        for (String item : OLD_LIST_VIEWS) {
            String content = Files.readString(ROOT.resolve(item));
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
        assertEquals("字段信息弹窗调用方数量不符", 10, infoCallers);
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
                if (item.startsWith(ROOT.resolve("popups")) ||
                        item.startsWith(ROOT.resolve("fx")) ||
                        item.startsWith(ROOT.resolve("mysql")) ||
                        item.startsWith(ROOT.resolve("dameng")) ||
                        item.startsWith(ROOT.resolve("mariadb")) ||
                        item.startsWith(ROOT.resolve("postgresql")) ||
                        item.startsWith(ROOT.resolve("oracle")) ||
                        item.startsWith(ROOT.resolve("sqlserver")) ||
                        item.startsWith(ROOT.resolve("db2")) ||
                        item.startsWith(ROOT.resolve("h2")) ||
                        item.startsWith(ROOT.resolve("sqlite"))) {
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
