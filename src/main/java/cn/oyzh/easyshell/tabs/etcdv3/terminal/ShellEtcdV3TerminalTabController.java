package cn.oyzh.easyshell.tabs.etcdv3.terminal;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3TerminalPane;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;

/**
 * etcdv3终端标签页内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3TerminalTabController extends RichTabController {

    /**
     * 命令行文本域
     */
    @FXML
    private EtcdV3TerminalPane terminal;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 终端已初始化的客户端
     */
    private ShellEtcdV3Client terminalClient;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void init(ShellEtcdV3Client client) {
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
     * 获取etcdv3客户端
     *
     * @return etcdv3客户端
     */
    public ShellEtcdV3Client client() {
        return this.terminal.getClient();
    }

    /**
     * 获取etcdv3信息
     *
     * @return etcdv3信息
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