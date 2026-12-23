package cn.oyzh.easyshell.tabs.zk.server;

import cn.oyzh.easyshell.dto.zk.ShellZKEnvNode;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;

import java.util.List;

/**
 * zk客户端envi信息tab内容组件
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKEnviTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * 服务端环境
     */
    @FXML
    private FXTableView<ShellZKEnvNode> enviTable;

    @Override
    public ShellZKServerTabController parent() {
        return (ShellZKServerTabController) super.parent();
    }

    /**
     * 刷新服务端环境信息
     */
    @FXML
    private void refreshEnvi() {
        // 服务端环境信息
        List<ShellZKEnvNode> serverEnviNodes = this.parent().getClient().enviNodes();
        this.enviTable.setItem(serverEnviNodes);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.root.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.refreshEnvi();
            }
        });
    }
}
