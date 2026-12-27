package cn.oyzh.easyshell.controller.docker;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.easyshell.sftp.ShellSFTPClient;
import cn.oyzh.easyshell.sftp.ShellSFTPFile;
import cn.oyzh.easyshell.ssh.docker.ShellDockerExec;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImage;
import cn.oyzh.easyshell.ssh.docker.ShellDockerSave;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.ReadOnlyTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.FXProgressBar;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * docker镜像保存业务
 *
 * @author oyzh
 * @since 2025-07-03
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "docker/shellDockerSave.fxml"
)
/**
 * Docker Save 控制器。
 *
 * @author oyzh
 * @since 2025-07-03
 */
public class ShellDockerSaveController extends StageController {

    /**
     * 文件名称
     */
    @FXML
    private ClearableTextField name;

    /**
     * 镜像名称
     */
    @FXML
    private ReadOnlyTextField imageName;

    /**
     * 进度
     */
    @FXML
    private FXProgressBar process;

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
    private ShellDockerImage image;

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
    private ShellDockerSave initParam() {
        // 文件路径
        String filePath = this.name.getTextTrim();
        ShellDockerSave save = new ShellDockerSave();
        save.setFilePath(filePath);
        save.setImageName(this.image.getImageName());
        return save;
    }

    /**
     * 更新预览
     */
    private void updatePreview() {
        ShellDockerSave save = this.initParam();
        String cmd = this.exec.docker_save_cmd(save);
        this.preview.text(cmd);
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.exec = this.getProp("exec");
        this.image = this.getProp("image");
        String fPath = this.exec.getClient().getUserHome();
        String imgName = this.image.getImageName();
        imgName = imgName.replaceAll(":", "_").replaceAll("/", "_");
        fPath = fPath + imgName + ".tar";
        this.imageName.setText(this.image.getImageName());
        this.name.setText(fPath);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        super.onWindowHidden(event);
        ThreadUtil.interrupt(this.execThread);
        ThreadUtil.interrupt(this.processThread);
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.saveImage();
    }

    /**
     * 执行线程
     */
    private Thread execThread;

    /**
     * 进度线程
     */
    private Thread processThread;

    /**
     * 保存镜像
     */
    @FXML
    private void run() {
        try {
            // 禁用按钮
            NodeGroupUtil.disable(this.stage, "run");
            // 文件路径
            String filePath = this.name.getTextTrim();
            // sftp客户端
            ShellSFTPClient client = this.exec.getClient().sftpClient();
            // 文件大小
            double fSize = NumberUtil.parseSize(this.image.getSize());
            // 导出执行状态
            AtomicBoolean finished = new AtomicBoolean(false);
            // 更新进度
            this.processThread = ThreadUtil.start(() -> {
                try {
                    double process = 0;
                    while (!finished.get()) {
                        ThreadUtil.sleep(500);
                        try {
                            ShellSFTPFile file = client.fileInfo(filePath);
                            if (file != null) {
                                double p = file.getFileSize() / fSize;
                                // 对进度进行修正
                                p *= 1.02;
                                if (p > 1) {
                                    p = 1;
                                }
                                this.process.setProgress(p);
                            } else {
                                process += 0.005;
                                if (process >= 0.97) {
                                    process = 0.97;
                                }
                                this.process.setProgress(process);
                            }
                        } catch (Exception ex) {
                            JulLog.error("Exception caught", ex);
                        }
                    }
                    MessageBox.info(I18nHelper.fileSaved(), this.getWindow());
                } finally {
                    NodeGroupUtil.enable(this.stage, "run");
                }
            });
            // 执行导出
            this.execThread = ThreadUtil.start(() -> {
                try {
                    ShellDockerSave save = this.initParam();
                    this.exec.docker_save(save);
                } finally {
                    finished.set(true);
                }
            });
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
