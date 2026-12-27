package cn.oyzh.easyshell.controller.docker;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.ssh.docker.ShellDockerCommit;
import cn.oyzh.easyshell.ssh.docker.ShellDockerContainer;
import cn.oyzh.easyshell.ssh.docker.ShellDockerExec;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

/**
 * docker容器保存业务
 *
 * @author oyzh
 * @since 2025-07-03
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "docker/shellDockerCommit.fxml"
)
/**
 * Docker Commit 控制器。
 *
 * @author oyzh
 * @since 2025-07-03
 */
public class ShellDockerCommitController extends StageController {

    /**
     * 容器名称
     */
    @FXML
    private ReadOnlyTextField containerName;

    /**
     * 仓库
     */
    @FXML
    private ClearableTextField repository;

    /**
     * 标签
     */
    @FXML
    private ClearableTextField tag;

    /**
     * 注释
     */
    @FXML
    private FXTextArea comment;

    /**
     * 预览
     */
    @FXML
    private ReadOnlyTextArea preview;

    /**
     * exec对象
     */
    private ShellDockerExec exec;

    /**
     * 镜像
     */
    private ShellDockerContainer container;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.exec = this.getProp("exec");
        this.container = this.getProp("container");
        this.repository.setText(this.container.getImage());
        this.containerName.setText(this.container.getNames());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.tag.addTextChangeListener((observable, oldValue, newValue) -> {
            this.updatePreview();
        });
        this.comment.addTextChangeListener((observable, oldValue, newValue) -> {
            this.updatePreview();
        });
        this.repository.addTextChangeListener((observable, oldValue, newValue) -> {
            this.updatePreview();
        });
    }

    /**
     * 初始化参数
     *
     * @return 参数
     */
    private ShellDockerCommit initParam() {
        ShellDockerCommit commit = new ShellDockerCommit();
        commit.setTag(this.tag.getTextTrim());
        commit.setComment(this.comment.getTextTrim());
        commit.setRepository(this.repository.getTextTrim());
        commit.setContainerId(this.container.getContainerId());
        return commit;
    }

    /**
     * 更新预览
     */
    private void updatePreview() {
        ShellDockerCommit commit = this.initParam();
        String cmd = this.exec.docker_commit_cmd(commit);
        this.preview.text(cmd);
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.saveContainer();
    }

    /**
     * 提交容器为镜像
     */
    @FXML
    private void run() {
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellDockerCommit commit = this.initParam();
                String output = this.exec.docker_commit(commit);
                if (StringUtil.isBlank(output)) {
                    MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                } else {
                    MessageBox.info(ShellI18nHelper.imageIdMessage(output), this.getWindow());
                    ShellEventUtil.containerCommit(this.exec);
                    this.closeWindow();
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }
}
