package cn.oyzh.easyshell.tabs.etcd.terminal;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.terminal.etcd.EtcdTerminalPane;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;

/**
 * etcd终端标签页内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdTerminalTabController extends RichTabController {

    /**
     * 命令行文本域
     */
    @FXML
    private EtcdTerminalPane terminal;

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 终端已初始化的客户端
     */
    private ShellEtcdClient terminalClient;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void init(ShellEtcdClient client) {
        this.client = client;
        // 如果tab已被选中，则直接初始化终端
        if (this.getTab() != null && this.getTab().isSelected()) {
            this.initTerminal();
        }
    }

    /**
     * 初始化终端
     */
    private void initTerminal() {
        if (this.terminalClient == null && this.client != null) {
            try {
                this.terminalClient = this.client;
                this.terminal.init(this.terminalClient);
            } catch (Throwable ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    /**
     * 获取etcd客户端
     *
     * @return etcd客户端
     */
    public ShellEtcdClient client() {
        return this.terminal.getClient();
    }

    /**
     * 获取etcd信息
     *
     * @return etcd信息
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.selectedProperty().subscribe((oldValue, newValue) -> {
            if (newValue) {
                this.initTerminal();
            }
        });
    }

    @Override
    public void destroy() {
        this.terminal.destroy();
        super.destroy();
    }
}