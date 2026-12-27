package cn.oyzh.easyshell.controller.connect.wsl;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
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
 * WSL连接新增业务
 *
 * @author oyzh
 * @since 2026-12-23
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "connect/wsl/shellAddWslConnect.fxml"
)
/**
 * Wsl 新增连接控制器。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellAddWslConnectController extends ShellWslConnectController {

    /**
     * 分组
     */
    private ShellGroup group;

    /**
     * 添加连接信息
     */
    @FXML
    private void add() {
        if (!this.validateName()) {
            return;
        }
        try {
            ShellConnect connect = new ShellConnect();
            this.fillConnect(connect);
            connect.setGroupId(this.group == null ? null : this.group.getGid());
            if (this.connectStore.insert(connect)) {
                ShellEventUtil.connectAdded(connect);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.setProp("connect", connect);
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.warn("add WSL connect failed", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.group = this.getProp("group");
        this.initDefaults();
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }
}
