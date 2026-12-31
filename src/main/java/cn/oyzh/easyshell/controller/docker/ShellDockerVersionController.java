package cn.oyzh.easyshell.controller.docker;

import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * docker版本信息业务
 *
 * @author oyzh
 * @since 2025-03-13
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "docker/shellDockerVersion.fxml"
)
/**
 * Docker Version 控制器。
 *
 * @author oyzh
 * @since 2025-04-16
 */
public class ShellDockerVersionController extends StageController {

    /**
     * 信息
     */
    @FXML
    private ShellDataEditor version;

    /**
     * 复制版本信息
     */
    @FXML
    private void copyVersion() {
        ClipboardUtil.copy(this.version.getText());
        MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        String inspect = this.getProp("version");
        this.version.text(inspect);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.containerVersion();
    }

    @Override
    public void destroy() {
        this.version.destroy();
        super.destroy();
    }
}
