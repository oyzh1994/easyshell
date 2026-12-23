package cn.oyzh.easyshell.controller.connect.wsl;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.login.ShellLoginScriptProviderPane;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.fx.term.ShellTermBackspaceTypeCombobox;
import cn.oyzh.easyshell.fx.term.ShellTermTypeComboBox;
import cn.oyzh.easyshell.login.ShellLoginScriptOptions;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.util.ShellConnectUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.wsl.ShellWslCommand;
import cn.oyzh.easyshell.wsl.ShellWslOptions;
import cn.oyzh.fx.plus.gui.combobox.CharsetComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

import java.io.IOException;
import java.util.List;

/**
 * WSL 连接编辑窗口公共逻辑。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public abstract class ShellWslConnectController extends StageController {

    /**
     * 名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 备注
     */
    @FXML
    private FXTextArea remark;

    /**
     * 系统类型
     */
    @FXML
    private ShellOsTypeComboBox osType;

    /**
     * 发行版
     */
    @FXML
    private SelectTextFiled<String> distribution;

    /**
     * 用户名
     */
    @FXML
    private ClearableTextField user;

    /**
     * 启动目录
     */
    @FXML
    private ClearableTextField workingDir;

    /**
     * 字符集
     */
    @FXML
    private CharsetComboBox charset;

    /**
     * 终端类型
     */
    @FXML
    private ShellTermTypeComboBox termType;

    /**
     * 终端退格类型
     */
    @FXML
    private ShellTermBackspaceTypeCombobox backspaceType;

    /**
     * alt修饰
     */
    @FXML
    private FXCheckBox altSendsEscape;

    /**
     * 登录脚本面板
     */
    @FXML
    private ShellLoginScriptProviderPane loginScriptPane;

    /**
     * tab组件
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 连接储存对象
     */
    protected final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * 校验连接名称。
     *
     * @return 校验通过返回 true
     */
    protected boolean validateName() {
        return this.name.validate();
    }

    /**
     * 填充新增表单默认值。
     */
    protected void initDefaults() {
        this.name.setText(ShellI18nHelper.wslName());
        this.osType.select(ShellPrototype.WSL);
        this.loadDistributions();
    }

    /**
     * 从连接填充表单。
     *
     * @param connect 连接
     */
    protected void fillForm(ShellConnect connect) {
        this.name.setText(connect.getName());
        this.remark.setText(connect.getRemark());
        this.osType.selectType(connect.getOsType());
        this.distribution.setText(connect.getHost());
        this.user.setText(connect.getUser());
        this.workingDir.setText(ShellWslOptions.getWorkingDir(connect));
        this.charset.setValue(connect.getCharset());
        this.termType.select(connect.getTermType());
        this.backspaceType.selectType(connect.getBackspaceType());
        this.altSendsEscape.setSelected(connect.isAltSendsEscape());
        this.loginScriptPane.setItems(ShellLoginScriptOptions.getScripts(connect));
        this.loadDistributions();
    }

    /**
     * 从表单填充连接配置。
     *
     * @param connect 连接
     */
    protected void fillConnect(ShellConnect connect) {
        connect.setName(this.name.getTextTrim());
        connect.setRemark(this.remark.getTextTrim());
        connect.setOsType(this.osType.getSelectedItem());
        connect.setHost(this.distribution.getText().trim());
        connect.setUser(this.user.getTextTrim());
        ShellWslOptions.setWorkingDir(connect, this.workingDir.getTextTrim());
        connect.setCharset(this.charset.getCharsetName());
        connect.setTermType(this.termType.getSelectedItem());
        connect.setBackspaceType(this.backspaceType.getSelectedIndex());
        connect.setAltSendsEscape(this.altSendsEscape.isSelected());
        connect.setType(ShellPrototype.WSL);
        ShellLoginScriptOptions.setScripts(connect, this.loginScriptPane.getItems());
    }

    /**
     * 静默预加载已安装的发行版候选。
     */
    protected void loadDistributions() {
        if (!ShellWslCommand.isAvailable()) {
            return;
        }
        try {
            this.distribution.setItemList(ShellWslCommand.listDistributions());
        } catch (IOException ex) {
            JulLog.warn("detect WSL distributions failed", ex);
        }
    }

    /**
     * 检测并填充已安装的发行版候选，提示检测结果。
     */
    @FXML
    private void detectDistributions() {
        if (!ShellWslCommand.isAvailable()) {
            MessageBox.warn(ShellI18nHelper.wslDetectFailed(ShellWslCommand.WSL_EXE), this.getWindow());
            return;
        }
        try {
            List<String> distributions = ShellWslCommand.listDistributions();
            this.distribution.setItemList(distributions);
            MessageBox.okToast(ShellI18nHelper.wslDetected(distributions.size()), this.getWindow());
        } catch (IOException ex) {
            JulLog.warn("detect WSL distributions failed", ex);
            MessageBox.warn(ShellI18nHelper.wslDetectFailed(ex.getMessage()), this.getWindow());
        }
    }

    /**
     * 测试当前表单的连接。
     */
    @FXML
    protected void testConnect() {
        ShellConnect connect = new ShellConnect();
        this.fillConnect(connect);
        ShellConnectUtil.testConnect(this.stage, connect);
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectAddTitle();
    }
}
