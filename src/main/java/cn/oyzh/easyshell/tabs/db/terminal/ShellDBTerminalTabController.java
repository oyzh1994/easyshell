package cn.oyzh.easyshell.tabs.db.terminal;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import javafx.event.Event;
import javafx.fxml.FXML;

/**
 * 数据库命令行标签页控制器
 * <p>
 * 各数据库共用此控制器，方言终端面板由 {@link ShellTerminalTarget#newTerminalPane()} 创建。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBTerminalTabController extends RichTabController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 终端目标
     */
    private ShellTerminalTarget target;

    /**
     * 方言终端面板
     */
    private DBTerminalPane terminal;

    /**
     * 初始化
     *
     * @param target 终端目标
     */
    public void init(ShellTerminalTarget target) {
        this.target = target;
        this.terminal = target.newTerminalPane();
        this.root.getChildren().add(this.terminal);
    }

    /**
     * 获取终端目标
     *
     * @return 终端目标
     */
    public ShellTerminalTarget getTarget() {
        return target;
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellBaseClient client() {
        return this.terminal == null ? null : (ShellBaseClient) this.terminal.getClient();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect shellConnect() {
        return this.target == null ? null : this.target.connect();
    }

    @Override
    public void onTabClosed(Event event) {
        ShellBaseClient client = this.client();
        if (this.terminal != null && (client == null || client.iid() == null)) {
            try {
                client.close();
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
        super.onTabClosed(event);
    }
}
