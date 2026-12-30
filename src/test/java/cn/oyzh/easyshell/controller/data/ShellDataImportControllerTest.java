package cn.oyzh.easyshell.controller.data;

import cn.oyzh.easyshell.data.internal.ShellImportSource;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import javafx.application.Platform;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 导入页来源选择控件与 FXML 绑定测试
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellDataImportControllerTest {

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
    @SuppressWarnings("unchecked")
    public void sourceSelectorDefaultsToEasyShellAndSwitchesOptions() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/data/shellDataImport.fxml");
                assertNotNull(result.getNode());
                assertNotNull(result.getController());
                Parent root = (Parent) result.getNode();

                FXComboBox<ShellImportSource> sourceBox =
                        (FXComboBox<ShellImportSource>) root.lookup("#sourceBox");
                assertNotNull(sourceBox);
                assertEquals(7, sourceBox.getItems().size());
                assertEquals(ShellImportSource.EASYSHELL, sourceBox.getSelectedItem());

                FXCheckBox connect = (FXCheckBox) root.lookup("#connect");
                FXCheckBox group = (FXCheckBox) root.lookup("#group");
                FXCheckBox key = (FXCheckBox) root.lookup("#key");
                FXCheckBox shortcut = (FXCheckBox) root.lookup("#shortcut");
                FXText tipText = (FXText) root.lookup("#tipText");
                assertTrue(connect.isSelected());
                assertFalse(connect.isDisabled());
                assertFalse(key.isDisabled());

                sourceBox.getSelectionModel().select(ShellImportSource.DBX);
                assertTrue(connect.isSelected());
                assertFalse(connect.isDisabled());
                assertTrue(group.isSelected());
                assertFalse(group.isDisabled());
                assertTrue(key.isSelected());
                assertFalse(key.isDisabled());
                assertTrue(shortcut.isSelected());
                assertFalse(shortcut.isDisabled());
                assertEquals(ShellI18nHelper.importTipDbx(), tipText.getText());
                assertNotNull(root.lookup("#passphraseBox"));
                assertTrue(root.lookup("#passphraseBox").isVisible());
                assertTrue(root.lookup("#passphraseBox").isManaged());
                assertNull(root.lookup("#importStatus"));

                sourceBox.getSelectionModel().select(ShellImportSource.NAVICAT);
                assertEquals(ShellImportSource.NAVICAT, sourceBox.getSelectedItem());
                assertTrue(key.isSelected());
                assertFalse(key.isDisabled());
                assertEquals(ShellI18nHelper.importTipNavicat(), tipText.getText());

                sourceBox.getSelectionModel().select(ShellImportSource.FINALSHELL);
                assertEquals(ShellImportSource.FINALSHELL, sourceBox.getSelectedItem());
                assertEquals(ShellI18nHelper.importTipFinalShell(), tipText.getText());
                assertNotNull(tipText.getText());

                sourceBox.getSelectionModel().select(ShellImportSource.MOBAXTERM);
                assertEquals(ShellImportSource.MOBAXTERM, sourceBox.getSelectedItem());
                assertEquals(ShellI18nHelper.importTipMobaXterm(), tipText.getText());
                assertNotNull(tipText.getText());
                assertTrue(root.lookup("#passphraseBox").isVisible());
                assertTrue(root.lookup("#passphraseBox").isManaged());

                sourceBox.getSelectionModel().select(ShellImportSource.DBEAVER);
                assertEquals(ShellImportSource.DBEAVER, sourceBox.getSelectedItem());
                assertEquals(ShellI18nHelper.importTipDbeaver(), tipText.getText());
                assertNotNull(tipText.getText());

                sourceBox.getSelectionModel().select(ShellImportSource.DATAGRIP);
                assertEquals(ShellImportSource.DATAGRIP, sourceBox.getSelectedItem());
                assertEquals(ShellI18nHelper.importTipDataGrip(), tipText.getText());
                assertNotNull(tipText.getText());

                sourceBox.getSelectionModel().select(ShellImportSource.EASYSHELL);
                assertEquals(ShellImportSource.EASYSHELL, sourceBox.getSelectedItem());
                assertTrue(key.isSelected());
                assertFalse(key.isDisabled());
                assertTrue(connect.isSelected());
                assertFalse(connect.isDisabled());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX action timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }
}
