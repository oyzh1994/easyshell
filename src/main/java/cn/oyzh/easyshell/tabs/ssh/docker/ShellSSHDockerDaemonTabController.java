package cn.oyzh.easyshell.tabs.ssh.docker;

import cn.oyzh.common.exception.ExceptionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.sftp.ShellSFTPClient;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.exec.ShellSSHExec;
import cn.oyzh.easyshell.tabs.ssh.ShellSSHDockerTabController;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

import java.io.ByteArrayInputStream;

/**
 * docker守护进程配置tab内容组件
 *
 * @author oyzh
 * @since 2025-03-12
 */
public class ShellSSHDockerDaemonTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * 文件路径
     */
    @FXML
    private FXLabel filePath;

    /**
     * 配置数据
     */
    @FXML
    private ShellDataEditor data;

    /**
     * 刷新配置
     */
    @FXML
    private void refresh() {
        // 设置文件路径
        if (this.filePath.isEmpty()) {
            this.filePath.text(this.client().dockerExec().getDaemonFilePath());
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String filePath = this.filePath.getText();
                if (this.sftpClient().exist(filePath)) {
                    ShellSSHExec exec = this.client().sshExec();
                    String output = exec.cat_file(filePath);
                    this.data.text(output);
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 复制
     */
    @FXML
    private void copy() {
        ClipboardUtil.copy(this.data.getText());
        MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
    }

    /**
     * 保存
     */
    @FXML
    private void save() {
        String text = this.data.getText();
        StageManager.showMask(this.getWindow(), () -> {
            ShellSSHExec exec = this.client().sshExec();
            try {
                ShellSFTPClient sftpClient = this.sftpClient();
                // 创建json文件
                String jsonFile = this.filePath.getText();
                if (!sftpClient.exist(jsonFile)) {
                    sftpClient.touch(jsonFile);
                }
                // 创建临时文件
                String tempFile = this.filePath.getText() + ".temp";
                if (!sftpClient.exist(tempFile)) {
                    sftpClient.touch(tempFile);
                }
                // 上传内容
                sftpClient.put(new ByteArrayInputStream(text.getBytes()), tempFile, null);
                // 把临时文件内容copy到真实文件
//                String output = exec.echo("$(cat " + tempFile + ")", jsonFile);
                String output = exec.cat_file(tempFile, jsonFile);
                if (!StringUtil.isBlank(output)) {
                    MessageBox.warn(output, this.getWindow());
                } else {
                    // 删除临时文件
                    this.sftpClient().delete(tempFile);
                }
            } catch (Exception ex) {
                if (!ExceptionUtil.hasMessage(ex, "No such file")) {
                    JulLog.error("Exception caught", ex);
                    MessageBox.exception(ex, this.getWindow());
                }
            }
        });
    }

    /**
     * 数据按键事件
     *
     * @param event 事件
     */
    @FXML
    private void onDataKeyPressed(KeyEvent event) {
        if (KeyboardUtil.isCtrlS(event)) {
            this.save();
        }
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        this.root.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1) {
                this.refresh();
            }
        });
    }

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellSSHClient client() {
        return this.parent().getClient();
    }

    /**
     * 获取sftp客户端
     *
     * @return sftp客户端
     */
    public ShellSFTPClient sftpClient() {
        return this.client().sftpClient();
    }

    @Override
    public ShellSSHDockerTabController parent() {
        return (ShellSSHDockerTabController) super.parent();
    }

//    @Override
//    public void destroy() {
//        this.data.destroy();
//        super.destroy();
//    }
}
