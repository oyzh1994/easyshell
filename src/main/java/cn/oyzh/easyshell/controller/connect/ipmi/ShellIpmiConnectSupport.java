package cn.oyzh.easyshell.controller.connect.ipmi;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.ipmi.IpmiDiagnosis;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiOptions;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.driver.ShellDriverExceptionUtil;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import org.metricshub.ipmi.core.coding.commands.PrivilegeLevel;

import java.util.List;

/**
 * IPMI 连接表单高级选项与连接测试支持。
 *
 * <p>高级选项（加密套件、特权级别、消息超时、重试次数）写入 {@link ShellConnect} 的
 * extras 字段（见 {@link ShellIpmiOptions}），不扩展连接表结构。连接测试失败时按
 * {@link IpmiDiagnosis} 区分类别并给出对应排查建议。</p>
 *
 * @author oyzh
 * @since 2026-12-18
 */
final class ShellIpmiConnectSupport {

    /**
     * 可选加密套件（ipmi-java 受支持子集）
     */
    private static final List<Integer> CIPHER_SUITES = List.of(2, 3, 7, 8, 11, 12, 16, 17);

    /**
     * 可选特权级别名称（顺序固定：Administrator、Operator、User）
     */
    private static final List<String> PRIVILEGES = List.of("Administrator", "Operator", "User");

    /**
     * 私有构造
     */
    private ShellIpmiConnectSupport() {
    }

    /**
     * 初始化高级选项下拉框
     *
     * @param cipherCombo    加密套件下拉框
     * @param privilegeCombo 特权级别下拉框
     */
    static void initOptions(FXComboBox<Integer> cipherCombo, FXComboBox<String> privilegeCombo) {
        if (cipherCombo != null && (cipherCombo.getItems() == null || cipherCombo.getItems().isEmpty())) {
            cipherCombo.addItems(CIPHER_SUITES);
            int index = CIPHER_SUITES.indexOf(ShellIpmiOptions.DEFAULT_CIPHER_SUITE);
            cipherCombo.getSelectionModel().select(index < 0 ? 0 : index);
        }
        if (privilegeCombo != null && (privilegeCombo.getItems() == null || privilegeCombo.getItems().isEmpty())) {
            privilegeCombo.addItems(PRIVILEGES);
            privilegeCombo.getSelectionModel().select(0);
        }
    }

    /**
     * 将表单中的高级选项写入连接对象
     *
     * @param connect        连接对象
     * @param cipherCombo    加密套件下拉框
     * @param privilegeCombo 特权级别下拉框
     * @param timeoutField   消息超时输入框
     * @param retriesField   重试次数输入框
     */
    static void applyOptions(ShellConnect connect, FXComboBox<Integer> cipherCombo,
                             FXComboBox<String> privilegeCombo, NumberTextField timeoutField,
                             NumberTextField retriesField) {
        if (connect == null) {
            return;
        }
        int cipherIndex = selectedIndex(cipherCombo, CIPHER_SUITES.indexOf(ShellIpmiOptions.DEFAULT_CIPHER_SUITE));
        int cipherSuite = cipherIndex >= 0 && cipherIndex < CIPHER_SUITES.size()
                ? CIPHER_SUITES.get(cipherIndex) : ShellIpmiOptions.DEFAULT_CIPHER_SUITE;
        int privilegeIndex = selectedIndex(privilegeCombo, 0);
        int messageTimeout = timeoutField == null
                ? ShellIpmiOptions.DEFAULT_MESSAGE_TIMEOUT_MS : timeoutField.getIntValue();
        int retries = retriesField == null
                ? ShellIpmiOptions.DEFAULT_RETRIES : retriesField.getIntValue();
        ShellIpmiOptions.apply(connect, cipherSuite, privilegeAt(privilegeIndex), retries, messageTimeout);
    }

    /**
     * 将连接对象中的高级选项回填到表单
     *
     * @param connect        连接对象
     * @param cipherCombo    加密套件下拉框
     * @param privilegeCombo 特权级别下拉框
     * @param timeoutField   消息超时输入框
     * @param retriesField   重试次数输入框
     */
    static void loadOptions(ShellConnect connect, FXComboBox<Integer> cipherCombo,
                            FXComboBox<String> privilegeCombo, NumberTextField timeoutField,
                            NumberTextField retriesField) {
        if (connect == null) {
            return;
        }
        int cipherIndex = CIPHER_SUITES.indexOf(ShellIpmiOptions.getCipherSuite(connect));
        if (cipherCombo != null && cipherIndex >= 0) {
            cipherCombo.getSelectionModel().select(cipherIndex);
        }
        if (privilegeCombo != null) {
            privilegeCombo.getSelectionModel().select(privilegeIndex(ShellIpmiOptions.getPrivilege(connect)));
        }
        if (timeoutField != null) {
            timeoutField.setValue(ShellIpmiOptions.getMessageTimeout(connect));
        }
        if (retriesField != null) {
            retriesField.setValue(ShellIpmiOptions.getRetries(connect));
        }
    }

    /**
     * 测试 IPMI 连接并展示诊断建议
     *
     * @param adapter   页面
     * @param connect   连接配置（含 extras 高级选项）
     * @param timeoutMs 连接超时（毫秒）
     */
    static void testConnect(StageAdapter adapter, ShellConnect connect, int timeoutMs) {
        StageManager.showMask(adapter, () -> {
            ShellBaseClient client = null;
            try {
                client = ShellClientUtil.newClient(connect);
                client.start(timeoutMs);
                if (client.isConnected()) {
                    IOUtil.close(client);
                    MessageBox.okToast(I18nHelper.connectSuccess(), adapter);
                } else {
                    Throwable error = client instanceof ShellIpmiClient ipmi ? ipmi.getLastError() : null;
                    IOUtil.close(client);
                    MessageBox.warn(I18nHelper.connectFail() + "\n" + IpmiDiagnosis.advice(error), adapter);
                }
            } catch (Throwable ex) {
                IOUtil.close(client);
                if (ShellDriverExceptionUtil.isMissingDriver(ex)) {
                    return;
                }
                JulLog.error("Exception caught", ex);
                MessageBox.warn(I18nHelper.connectFail() + "\n" + IpmiDiagnosis.advice(ex), adapter);
            }
        });
    }

    /**
     * 获取下拉框选中下标
     *
     * @param combo    下拉框
     * @param fallback 兜底下标
     * @return 下标
     */
    private static int selectedIndex(FXComboBox<?> combo, int fallback) {
        if (combo == null) {
            return fallback;
        }
        Number index = combo.getSelectionModel().getSelectedIndex();
        return index == null ? fallback : index.intValue();
    }

    /**
     * 下标转特权级别
     *
     * @param index 下标
     * @return 特权级别
     */
    private static PrivilegeLevel privilegeAt(int index) {
        return switch (index) {
            case 1 -> PrivilegeLevel.Operator;
            case 2 -> PrivilegeLevel.User;
            default -> PrivilegeLevel.Administrator;
        };
    }

    /**
     * 特权级别转下标
     *
     * @param level 特权级别
     * @return 下标
     */
    private static int privilegeIndex(PrivilegeLevel level) {
        if (level == PrivilegeLevel.Operator) {
            return 1;
        }
        if (level == PrivilegeLevel.User) {
            return 2;
        }
        return 0;
    }
}
