package cn.oyzh.easyshell.tabs.ssh.server;

import cn.oyzh.easyshell.fx.ShellDiskInfoTableView;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.exec.ShellSSHDiskInfo;
import cn.oyzh.easyshell.ssh.exec.ShellSSHExec;
import cn.oyzh.easyshell.tabs.ssh.ShellSSHServerTabController;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.fxml.FXML;

import java.util.List;

/**
 * 服务器磁盘信息
 *
 * @author oyzh
 * @since 2025-03-18
 */
public class ShellSSHServerDiskTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * 磁盘信息
     */
    @FXML
    private ShellDiskInfoTableView diskTable;

    /**
     * 刷新磁盘信息
     */
    @FXML
    private void refresh() {
        this.refresh(true);
    }

    /**
     * 执行刷新
     *
     * @param force 是否强制
     */
    private void refresh(boolean force) {
        if (!force && !this.diskTable.isChildEmpty()) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.init();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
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

    /**
     * 初始化磁盘信息
     */
    public void init() {
        ShellSSHExec exec = this.client().sshExec();
        List<ShellSSHDiskInfo> shellDiskInfos = exec.disk_info();
        this.diskTable.setItem(shellDiskInfos);
    }

//    @Override
//    public void destroy() {
//        this.diskTable.destroy();
//        super.destroy();
//    }
}
