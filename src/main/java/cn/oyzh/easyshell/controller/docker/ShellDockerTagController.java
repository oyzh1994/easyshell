package cn.oyzh.easyshell.controller.docker;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.ssh.docker.ShellDockerExec;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImage;
import cn.oyzh.easyshell.ssh.docker.ShellDockerTag;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * docker标签更改业务
 *
 * @author oyzh
 * @since 2026-03-11
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "docker/shellDockerTag.fxml"
)
/**
 * Docker Tag 控制器。
 *
 * @author oyzh
 * @since 2026-03-11
 */
public class ShellDockerTagController extends StageController {

    /**
     * 新名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 镜像名称
     */
    @FXML
    private ReadOnlyTextField imageName;

    /**
     * exec对象
     */
    private ShellDockerExec exec;

    /**
     * 镜像
     */
    private ShellDockerImage image;

    /**
     * 预览
     */
    @FXML
    private ReadOnlyTextArea preview;

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.name.addTextChangeListener((observable, oldValue, newValue) -> {
            this.updatePreview();
        });
    }

    /**
     * 初始化参数
     *
     * @return 参数
     */
    private ShellDockerTag initParam() {
        ShellDockerTag tag = new ShellDockerTag();
        tag.setImageName(this.image.getImageName());
        tag.setNewImageName(this.name.getTextTrim());
        return tag;
    }

    /**
     * 更新预览
     */
    private void updatePreview() {
        ShellDockerTag tag = this.initParam();
        String cmd = this.exec.docker_tag_cmd(tag);
        this.preview.text(cmd);
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.exec = this.getProp("exec");
        this.image = this.getProp("image");
        this.name.setText(this.image.getImageName());
        this.imageName.setText(this.image.getImageName());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.updateTag();
    }

    /**
     * 修改镜像标签
     */
    @FXML
    private void run() {
        try {
            ShellDockerTag tag = this.initParam();
            this.exec.docker_tag(tag);
            ShellEventUtil.imageTag(this.exec);
            this.closeWindow();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
