package cn.oyzh.easyshell.trees;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * SequenceDesignRefreshTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-23
 */
public class SequenceDesignRefreshTest {

    private static final Path CONTROLLER = Path.of(
            "src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBSequenceDesignTabController.java");

    private static final Path FXML = Path.of(
            "src/main/resources/tabs/db/sequence/shellDBSequenceDesignTab.fxml");

    /**
     * 执行sequenceDesignTabsCanReloadExistingSequences处理
     *
     * @throws Exception 异常
     */
    @Test
    public void sequenceDesignTabsCanReloadExistingSequences() throws Exception {
        String controllerSource = Files.readString(CONTROLLER);
        String fxmlSource = Files.readString(FXML);
        assertTrue(CONTROLLER + " does not show refresh for existing sequences",
                controllerSource.contains("NodeGroupUtil.display(this.getTab(), \"action3\")"));
        assertTrue(CONTROLLER + " does not hide refresh for new sequences",
                controllerSource.contains("NodeGroupUtil.disappear(this.getTab(), \"action3\")"));
        assertTrue(CONTROLLER + " does not reload sequence data",
                controllerSource.contains("this.init(this.sequence, this.target);"));
        assertTrue(FXML + " has no refresh action",
                fxmlSource.contains("onMousePrimaryClicked=\"#refresh\""));
    }

    /**
     * 公共设计页的 SQL 预览必须走方言自己的生成器，不能引入统一工厂
     *
     * @throws Exception 异常
     */
    @Test
    public void everySequenceTargetKeepsItsOwnGenerator() throws Exception {
        List<String> dialects = List.of("oracle", "postgresql", "sqlserver", "db2", "dameng");
        for (String dialect : dialects) {
            Path item = Path.of("src/main/java/cn/oyzh/easyshell/trees", dialect, "schema",
                    switch (dialect) {
                        case "oracle" -> "ShellOracleSchemaTreeItem.java";
                        case "postgresql" -> "ShellPostgresqlSchemaTreeItem.java";
                        case "sqlserver" -> "ShellSqlServerSchemaTreeItem.java";
                        case "db2" -> "ShellDb2SchemaTreeItem.java";
                        case "dameng" -> "ShellDamengSchemaTreeItem.java";
                        default -> throw new IllegalStateException(dialect);
                    });
            String source = Files.readString(item);
            assertTrue(item + " does not implement sequence SQL preview",
                    source.contains("public String createSequenceSql(DBSequenceCreateParam<?> param)"));
            assertTrue(item + " does not implement sequence alert preview",
                    source.contains("public String alertSequenceSql(DBSequenceAlertParam<?> param)"));
        }
    }

    /**
     * 五个方言的TabPane必须统一打开公共序列设计页
     *
     * @throws Exception 异常
     */
    @Test
    public void allDialectsOpenTheSharedSequenceDesignTab() throws Exception {
        List<String> dialects = List.of("oracle", "postgresql", "sqlserver", "db2", "dameng");
        for (String dialect : dialects) {
            String name = switch (dialect) {
                case "oracle" -> "ShellOracleTabPane.java";
                case "postgresql" -> "ShellPostgresqlTabPane.java";
                case "sqlserver" -> "ShellSqlServerTabPane.java";
                case "db2" -> "ShellDb2TabPane.java";
                case "dameng" -> "ShellDamengTabPane.java";
                default -> throw new IllegalStateException(dialect);
            };
            Path tabPane = Path.of("src/main/java/cn/oyzh/easyshell/tabs", dialect, name);
            String source = Files.readString(tabPane);
            assertTrue(tabPane + " does not use the shared sequence design tab",
                    source.contains("new ShellDBSequenceDesignTab()"));
        }
        assertTrue(FXML + " has wrong controller",
                Files.readString(FXML).contains("cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTabController"));
    }

    /**
     * 执行postgresqlHidesUnsupportedOrderOption处理
     *
     * @throws Exception 异常
     */
    @Test
    public void postgresqlHidesUnsupportedOrderOption() throws Exception {
        String controller = Files.readString(CONTROLLER);
        assertTrue(controller, controller.contains("this.applyFieldSupport();"));
        assertTrue(controller, controller.contains("this.order.setDisable(!(this.target != null && this.target.supportsSequenceOrder()));"));
        Path item = Path.of("src/main/java/cn/oyzh/easyshell/trees/postgresql/schema/ShellPostgresqlSchemaTreeItem.java");
        String source = Files.readString(item);
        assertTrue(item + " does not disable ORDER", source.contains("public boolean supportsSequenceOrder()"));
        assertTrue(item + " does not disable ORDER", source.contains("return false;"));
    }
}
