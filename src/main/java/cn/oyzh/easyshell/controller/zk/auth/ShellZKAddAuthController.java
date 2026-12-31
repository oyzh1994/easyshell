package cn.oyzh.easyshell.controller.zk.auth;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.zk.ShellZKAuth;
import cn.oyzh.easyshell.store.zk.ShellZKAuthStore;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * zk认证信息新增业务
 *
 * @author oyzh
 * @since 2025-09-06
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "zk/auth/shellZKAddAuth.fxml"
)
/**
 * ZK Add Auth 控制器。
 *
 * @author oyzh
 * @since 2025-09-06
 */
public class ShellZKAddAuthController extends StageController {

    /**
     * 用户名
     */
    @FXML
    private ClearableTextField user;

    /**
     * 密码
     */
    @FXML
    private PasswordTextField password;

    /**
     * 状态
     */
    @FXML
    private FXToggleSwitch status;

    /**
     * 连接
     */
    private ShellConnect connect;

    /**
     * 认证储存
     */
    private final ShellZKAuthStore authStore = ShellZKAuthStore.INSTANCE;

    /**
     * 新增认证信息
     */
    @FXML
    private void addAuth() {
        try {
            String user = this.user.getText().trim();
            String password = StringUtil.trim(this.password.getPassword());
            if (StringUtil.isBlank(user)) {
                MessageBox.tipMsg(I18nHelper.userNameCanNotEmpty(), this.user);
                return;
            }
            if (StringUtil.isBlank(password)) {
                MessageBox.tipMsg(I18nHelper.passwordCanNotEmpty(), this.password);
                return;
            }
            if (this.authStore.exist(this.connect.getId(), user, password)) {
                MessageBox.warn(I18nHelper.contentAlreadyExists(), this.getWindow());
                return;
            }
            String iid = this.connect.getId();
            // 检查是否存在
            if (this.authStore.exist(user, password, iid)) {
                MessageBox.warn(I18nHelper.authAlreadyExists(), this.getWindow());
                return;
            }
            ShellZKAuth auth = new ShellZKAuth(iid, user, password);
            auth.setEnable(this.status.isSelected());
            if (this.authStore.replace(auth)) {
                this.setProp("auth", auth);
                //System.out.println(this.connect.getAuths().contains(auth));
                //this.connect.addAuth(auth);
                //MessageBox.okToast(I18nHelper.operationCancel(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.connect = this.getProp("connect");
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.addAuth();
    }
}
