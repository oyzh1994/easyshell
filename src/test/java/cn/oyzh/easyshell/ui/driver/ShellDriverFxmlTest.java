package cn.oyzh.easyshell.ui.driver;

import cn.oyzh.easyshell.controller.HeaderController;
import cn.oyzh.easyshell.controller.driver.ShellDriverController;
import cn.oyzh.easyshell.controller.driver.ShellDriverImportController;
import cn.oyzh.easyshell.controller.driver.ShellDriverInstallController;
import cn.oyzh.easyshell.fx.driver.ShellDriverSVGLabel;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedTableView;
import cn.oyzh.easyshell.fx.driver.ShellDriverTagTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeComboBox;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.layout.Region;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 驱动管理页 FXML 装载测试。
 */
public class ShellDriverFxmlTest {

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
     * 执行driverPageLoads处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void driverPageLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriver.fxml");
                assertTrue(result.getController() instanceof ShellDriverController);
                Field tableField = ShellDriverController.class.getDeclaredField("driverTable");
                tableField.setAccessible(true);
                Object tableViewValue = tableField.get(result.getController());
                assertTrue(tableViewValue instanceof ShellDriverUnifiedTableView);
                // JDBC 与协议驱动共用一张表，不再拆成两张
                javafx.scene.control.TableView<?> tableView = (javafx.scene.control.TableView<?>) tableViewValue;
                assertEquals(9, tableView.getColumns().size());
                // 协议列只显示协议标签，厂商只是后端、不再单独占标签
                assertTrue(tableView.getColumns().get(1) instanceof ShellDriverTagTableColumn);
                // 第 3、4 列是已安装版本与要求版本，都是普通文本列
                assertTrue(tableView.getColumns().get(2) instanceof javafx.scene.control.TableColumn);
                assertTrue(tableView.getColumns().get(3) instanceof javafx.scene.control.TableColumn);
                // 第 5 列是支持的服务端范围：一个协议可以有多条互不兼容的驱动线，
                // 不标范围用户不知道该装哪条
                assertTrue(tableView.getColumns().get(4) instanceof javafx.scene.control.TableColumn);
                // 状态列按已安装 / 未安装 / 需升级上色
                assertTrue(tableView.getColumns().get(7)
                        instanceof cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedStatusTableColumn);
                // 操作列两个动作：安装或升级、已安装版本列表
                assertTrue(tableView.getColumns().get(8) instanceof ShellDriverActionTableColumn);
                Field searchField = ShellDriverController.class.getDeclaredField("searchField");
                searchField.setAccessible(true);
                assertNotNull(searchField.get(result.getController()));
                Field installButton = ShellDriverController.class.getDeclaredField("installButton");
                installButton.setAccessible(true);
                assertNotNull(installButton.get(result.getController()));
                Field installedCountLabel = ShellDriverController.class.getDeclaredField("installedCountLabel");
                installedCountLabel.setAccessible(true);
                assertNotNull(installedCountLabel.get(result.getController()));
                assertNotNull(ShellDriverFxmlTest.class.getResource("/css/driver/driver.css"));

                FXMLResult importPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverImport.fxml");
                assertTrue(importPage.getController() instanceof ShellDriverImportController);
                Field pathField = ShellDriverImportController.class.getDeclaredField("pathField");
                pathField.setAccessible(true);
                assertNotNull(pathField.get(importPage.getController()));
                Field typeCombo = ShellDriverImportController.class.getDeclaredField("typeCombo");
                typeCombo.setAccessible(true);
                ShellDriverTypeComboBox inferredType = (ShellDriverTypeComboBox) typeCombo.get(importPage.getController());
                ((cn.oyzh.easyshell.fx.driver.ShellDriverPathField) pathField.get(importPage.getController()))
                        .setText("/tmp/h2-1.4.200.jar");
                assertEquals("H2", inferredType.value().value());
                ((cn.oyzh.easyshell.fx.driver.ShellDriverPathField) pathField.get(importPage.getController()))
                        .setText("/tmp/ojdbc11-23.26.4.0.0.jar");
                assertEquals("ORACLE", inferredType.value().value());

                FXMLResult installPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverInstall.fxml");
                assertTrue(installPage.getController() instanceof ShellDriverInstallController);
                Field driverCombo = ShellDriverInstallController.class.getDeclaredField("driverCombo");
                driverCombo.setAccessible(true);
                assertNotNull(driverCombo.get(installPage.getController()));
                Field progressLabel = ShellDriverInstallController.class.getDeclaredField("progressLabel");
                progressLabel.setAccessible(true);
                cn.oyzh.fx.plus.controls.label.FXLabel progress =
                        (cn.oyzh.fx.plus.controls.label.FXLabel) progressLabel.get(installPage.getController());
                // 进度文案要能压缩，避免长文本把安装页撑宽
                assertEquals(0, progress.getMinWidth(), 0);
                assertFalse(progress.isWrapText());

                FXMLResult versionPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverVersion.fxml");
                assertTrue(versionPage.getController()
                        instanceof cn.oyzh.easyshell.controller.driver.ShellDriverVersionController);
                Field versionTableField = cn.oyzh.easyshell.controller.driver.ShellDriverVersionController.class
                        .getDeclaredField("versionTable");
                versionTableField.setAccessible(true);
                javafx.scene.control.TableView<?> versionTable =
                        (javafx.scene.control.TableView<?>) versionTableField.get(versionPage.getController());
                // 版本行要显示「这一版支持哪个范围的服务端」，否则多版本并存时看不出该用哪个
                assertEquals(6, versionTable.getColumns().size());
                assertTrue(versionTable.getColumns().get(1) instanceof javafx.scene.control.TableColumn);

                FXMLResult header = FXMLLoaderExt.loadFromUrl("/fxml/header.fxml");
                assertTrue(header.getController() instanceof HeaderController);
                assertNotNull(new ShellDriverSVGLabel());
                assertNotNull(new ShellDriverStatusTableColumn());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("driver FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("driver FXML load failed", error.get());
        }
    }

    /**
     * 执行allJdbc连接FormsExposeDriverProviderTab处理
     *
     * @throws Exception 异常
     */
    @Test
    public void allJdbcConnectionFormsExposeDriverProviderTab() throws Exception {
        List<String> resources = List.of(
                "/fxml/connect/mysql/shellAddMysqlConnect.fxml",
                "/fxml/connect/mysql/shellUpdateMysqlConnect.fxml",
                "/fxml/connect/mariadb/shellAddMariadbConnect.fxml",
                "/fxml/connect/mariadb/shellUpdateMariadbConnect.fxml",
                "/fxml/connect/oracle/shellAddOracleConnect.fxml",
                "/fxml/connect/oracle/shellUpdateOracleConnect.fxml",
                "/fxml/connect/dameng/shellAddDamengConnect.fxml",
                "/fxml/connect/dameng/shellUpdateDamengConnect.fxml",
                "/fxml/connect/postgresql/shellAddPostgresqlConnect.fxml",
                "/fxml/connect/postgresql/shellUpdatePostgresqlConnect.fxml",
                "/fxml/connect/sqlserver/shellAddSqlServerConnect.fxml",
                "/fxml/connect/sqlserver/shellUpdateSqlServerConnect.fxml",
                "/fxml/connect/sqlite/shellAddSqliteConnect.fxml",
                "/fxml/connect/sqlite/shellUpdateSqliteConnect.fxml",
                "/fxml/connect/h2/shellAddH2Connect.fxml",
                "/fxml/connect/h2/shellUpdateH2Connect.fxml"
        );
        for (String resource : resources) {
            try (InputStream stream = ShellDriverFxmlTest.class.getResourceAsStream(resource)) {
                assertNotNull("missing FXML: " + resource, stream);
                String content = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                assertTrue(resource + " should expose the driver tab",
                        content.contains("<FixedTab text=\"%shell.driver\">"));
                assertTrue(resource + " should host the provider selector",
                        content.contains("<ShellDriverProviderPane fx:id=\"driverPane\"/>"));
            }
        }
    }
}
