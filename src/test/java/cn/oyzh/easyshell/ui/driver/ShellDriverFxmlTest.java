package cn.oyzh.easyshell.ui.driver;

import cn.oyzh.easyshell.controller.HeaderController;
import cn.oyzh.easyshell.controller.driver.ShellDriverController;
import cn.oyzh.easyshell.controller.driver.ShellDriverImportController;
import cn.oyzh.easyshell.controller.driver.ShellDriverInstallController;
import cn.oyzh.easyshell.fx.driver.ShellDriverSVGLabel;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstalledTableView;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeComboBox;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 驱动管理页 FXML 装载测试。
 */
public class ShellDriverFxmlTest {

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
                assertTrue(tableField.get(result.getController()) instanceof ShellDriverInstalledTableView);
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
                assertEquals("H2", inferredType.value());
                ((cn.oyzh.easyshell.fx.driver.ShellDriverPathField) pathField.get(importPage.getController()))
                        .setText("/tmp/ojdbc11-23.26.4.0.0.jar");
                assertEquals("ORACLE", inferredType.value());

                FXMLResult installPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverInstall.fxml");
                assertTrue(installPage.getController() instanceof ShellDriverInstallController);
                Field driverCombo = ShellDriverInstallController.class.getDeclaredField("driverCombo");
                driverCombo.setAccessible(true);
                assertNotNull(driverCombo.get(installPage.getController()));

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
}
