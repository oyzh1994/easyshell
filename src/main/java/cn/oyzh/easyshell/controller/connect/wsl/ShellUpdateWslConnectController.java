package cn.oyzh.easyshell.controller.connect.wsl;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * WSL连接修改业务
 *
 * @author oyzh
 * @since 2026-12-23
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/wsl/shellUpdateWslConnect.fxml"
)
/**
 * Wsl 编辑连接控制器。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellUpdateWslConnectController extends ShellWslConnectController {

    /**
     * 连接
     */
    private ShellConnect shellConnect;

    /**
     * 修改连接信息
     */
    @FXML
    private void update() {
        if (!this.validateName()) {
            return;
        }
        try {
            this.fillConnect(this.shellConnect);
            if (this.connectStore.replace(this.shellConnect)) {
                ShellEventUtil.connectUpdated(this.shellConnect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.warn("update WSL connect failed", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.shellConnect = this.getProp("shellConnect");
        this.fillForm(this.shellConnect);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.connectUpdateTitle();
    }
}
