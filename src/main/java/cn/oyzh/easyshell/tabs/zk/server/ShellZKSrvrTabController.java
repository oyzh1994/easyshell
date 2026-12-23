package cn.oyzh.easyshell.tabs.zk.server;

import cn.oyzh.easyshell.dto.zk.ShellZKEnvNode;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;

import java.util.List;

/**
 * zk客户端srvr信息tab内容组件
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKSrvrTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * 服务信息
     */
    @FXML
    private FXTableView<ShellZKEnvNode> srvrTable;

    @Override
    public ShellZKServerTabController parent() {
        return (ShellZKServerTabController) super.parent();
    }

    /**
     * 刷新服务信息
     */
    @FXML
    private void refreshSrvr() {
        // 服务信息
        List<ShellZKEnvNode> srvrNodes = this.parent().getClient().srvrNodes();
        this.srvrTable.setItem(srvrNodes);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.root.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.refreshSrvr();
            }
        });
    }
}
