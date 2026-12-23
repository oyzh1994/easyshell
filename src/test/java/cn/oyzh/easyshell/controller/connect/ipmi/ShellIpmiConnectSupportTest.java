package cn.oyzh.easyshell.controller.connect.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.ipmi.ShellIpmiOptions;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * IPMI 连接表单高级选项支持类测试：下拉/输入控件到 ShellConnect.extras 的读写与回填。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellIpmiConnectSupportTest {

    /**
     * 启动 JavaFX
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 表单控件 -> extras -> 表单控件往返
     *
     * @throws Exception 异常
     */
    @Test
    public void optionsRoundTripThroughFormControls() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXComboBox<Integer> cipherCombo = new FXComboBox<>();
                FXComboBox<String> privilegeCombo = new FXComboBox<>();
                NumberTextField timeoutField = new NumberTextField();
                NumberTextField retriesField = new NumberTextField();
                ShellIpmiConnectSupport.initOptions(cipherCombo, privilegeCombo);
                assertEquals("加密套件应有 8 个受支持选项", 8, cipherCombo.getItems().size());
                assertEquals("默认加密套件应为 3", Integer.valueOf(3), cipherCombo.getSelectedItem());
                assertEquals("默认特权级别应为 Administrator", "Administrator", privilegeCombo.getSelectedItem());

                // 选中加密套件 8（下标 3）、Operator（下标 1）、3500ms、5 次
                cipherCombo.getSelectionModel().select(3);
                privilegeCombo.getSelectionModel().select(1);
                timeoutField.setValue(3500);
                retriesField.setValue(5);

                ShellConnect connect = new ShellConnect();
                ShellIpmiConnectSupport.applyOptions(connect, cipherCombo, privilegeCombo, timeoutField, retriesField);
                assertEquals(8, ShellIpmiOptions.getCipherSuite(connect));
                assertEquals(PrivilegeLevel.Operator, ShellIpmiOptions.getPrivilege(connect));
                assertEquals(5, ShellIpmiOptions.getRetries(connect));
                assertEquals(3500, ShellIpmiOptions.getMessageTimeout(connect));
                assertNotNull("高级选项应写入 extras 字段", connect.getExtras());
                assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_CIPHER_SUITE));
                assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_PRIVILEGE));
                assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_RETRIES));
                assertTrue(connect.containsExtra(ShellIpmiOptions.EXTRA_MESSAGE_TIMEOUT));

                // 回填到另一组控件
                FXComboBox<Integer> cipherCombo2 = new FXComboBox<>();
                FXComboBox<String> privilegeCombo2 = new FXComboBox<>();
                NumberTextField timeoutField2 = new NumberTextField();
                NumberTextField retriesField2 = new NumberTextField();
                ShellIpmiConnectSupport.initOptions(cipherCombo2, privilegeCombo2);
                ShellIpmiConnectSupport.loadOptions(connect, cipherCombo2, privilegeCombo2,
                        timeoutField2, retriesField2);
                assertEquals(Integer.valueOf(8), cipherCombo2.getSelectedItem());
                assertEquals("Operator", privilegeCombo2.getSelectedItem());
                assertEquals(3500L, ((Number) timeoutField2.getValue()).longValue());
                assertEquals(5L, ((Number) retriesField2.getValue()).longValue());

                // 未选择时回退默认值
                FXComboBox<Integer> emptyCipher = new FXComboBox<>();
                FXComboBox<String> emptyPrivilege = new FXComboBox<>();
                ShellConnect fallback = new ShellConnect();
                ShellIpmiConnectSupport.applyOptions(fallback, emptyCipher, emptyPrivilege, null, null);
                assertEquals(ShellIpmiOptions.DEFAULT_CIPHER_SUITE, ShellIpmiOptions.getCipherSuite(fallback));
                assertEquals(ShellIpmiOptions.DEFAULT_PRIVILEGE, ShellIpmiOptions.getPrivilege(fallback));
                assertEquals(ShellIpmiOptions.DEFAULT_RETRIES, ShellIpmiOptions.getRetries(fallback));
                assertEquals(ShellIpmiOptions.DEFAULT_MESSAGE_TIMEOUT_MS,
                        ShellIpmiOptions.getMessageTimeout(fallback));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("测试超时", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("表单高级选项测试失败: " + error.get(), error.get());
        }
    }
}
