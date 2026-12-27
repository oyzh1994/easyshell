package cn.oyzh.easyshell.tabs.ssh.server;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.exec.ShellSSHExec;
import cn.oyzh.easyshell.tabs.ssh.ShellSSHServerTabController;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.gui.text.area.ReadOnlyTextArea;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

/**
 * 服务器cpu信息
 *
 * @author oyzh
 * @since 2025-03-18
 */
public class ShellSSHServerCpuTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * cpu信息
     */
    @FXML
    private ReadOnlyTextArea cpuInfo;

    /**
     * 刷新cpu信息
     */
    @FXML
    private void refresh() {
        this.refresh(true);
    }

    /**
     * 刷新cpu信息
     *
     * @param force 是否强制刷新
     */
    private void refresh(boolean force) {
        if (!force && !this.cpuInfo.isEmpty()) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellSSHExec exec = this.client().sshExec();
                String output = exec.cpu_info();
                this.cpuInfo.text(output);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 复制cpu信息
     */
    @FXML
    private void copyInfo() {
        ClipboardUtil.copy(this.cpuInfo.getText());
        MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        this.root.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1) {
                this.refresh(false);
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

    @Override
    public ShellSSHServerTabController parent() {
        return (ShellSSHServerTabController) super.parent();
    }
}
