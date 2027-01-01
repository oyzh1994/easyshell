package cn.oyzh.easyshell.tabs.memcached.terminal;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.terminal.memcached.MemcachedTerminalPane;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;

/**
 * memcached终端标签页内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTerminalTabController extends RichTabController {

    /**
     * 命令行文本域
     */
    @FXML
    private MemcachedTerminalPane terminal;

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 终端已初始化的客户端
     */
    private ShellMemcachedClient terminalClient;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void init(ShellMemcachedClient client) {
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
                ex.printStackTrace();
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    /**
     * 获取memcached客户端
     *
     * @return memcached客户端
     */
    public ShellMemcachedClient client() {
        return this.terminal.getClient();
    }

    /**
     * 获取memcached信息
     *
     * @return memcached信息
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