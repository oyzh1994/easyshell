package cn.oyzh.easyshell.controller.connect.generic;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * 通用连接修改业务
 *
 * @author oyzh
 * @since 2026-12-30
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/generic/shellUpdateGenericConnect.fxml"
)
public class ShellUpdateGenericConnectController extends StageController {

    /**
     * tab组件
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 连接ip
     */
    @FXML
    private ClearableTextField hostIp;

    /**
     * 连接端口
     */
    @FXML
    private PortTextField hostPort;

    /**
     * 用户名
     */
    @FXML
    private ClearableTextField userName;

    /**
     * 密码
     */
    @FXML
    private PasswordTextField password;

    /**
     * 系统类型
     */
    @FXML
    private ShellOsTypeComboBox osType;

    /**
     * 连接超时时间
     */
    @FXML
    private NumberTextField connectTimeOut;

    /**
     * 备注
     */
    @FXML
    private FXTextArea remark;

    /**
     * 连接信息
     */
    private ShellConnect shellConnect;

    /**
     * 连接储存对象
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * 修改信息
     */
    @FXML
    private void update() {
        if (!this.name.validate()) {
            this.tabPane.select(0);
            return;
        }
        if (!this.hostIp.validate()) {
            this.tabPane.select(0);
            return;
        }
        if (StringUtil.isNotBlank(this.hostPort.getTextTrim()) && !this.hostPort.validate()) {
            this.tabPane.select(0);
            return;
        }
        if (!this.connectTimeOut.validate()) {
            this.tabPane.select(1);
            return;
        }
        try {
            String host = this.hostIp.getTextTrim();
            Integer port = this.hostPort.getIntValue();
            if (port != null) {
                if (host.contains(":") && !host.startsWith("[")) {
                    host = "[" + host + "]";
                }
                host = host + ":" + port;
            }
            this.shellConnect.setName(this.name.getTextTrim());
            this.shellConnect.setHost(host);
            this.shellConnect.setUser(this.userName.getTextTrim());
            this.shellConnect.setPassword(this.password.getPassword());
            this.shellConnect.setOsType(this.osType.getSelectedItem());
            this.shellConnect.setConnectTimeOut(this.connectTimeOut.getIntValue());
            this.shellConnect.setRemark(this.remark.getTextTrim());
            if (this.connectStore.replace(this.shellConnect)) {
                ShellEventUtil.connectUpdated(this.shellConnect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.error("Update generic connect error", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.name.setText(this.shellConnect.getName());
        this.hostIp.setText(this.shellConnect.hostIp());
        int port = this.shellConnect.hostPort();
        if (port > 0) {
            this.hostPort.setValue(port);
        }
        this.userName.setText(this.shellConnect.getUser());
        this.password.setText(this.shellConnect.getPassword());
        this.osType.selectType(this.shellConnect.getOsType());
        this.connectTimeOut.setValue(this.shellConnect.getConnectTimeOut());
        this.remark.setText(this.shellConnect.getRemark());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}
