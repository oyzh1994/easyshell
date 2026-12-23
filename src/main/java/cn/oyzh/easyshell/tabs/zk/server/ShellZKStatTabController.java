package cn.oyzh.easyshell.tabs.zk.server;

import cn.oyzh.easyshell.dto.zk.ShellZKEnvNode;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;

import java.util.List;

/**
 * zk客户端stat信息tab内容组件
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKStatTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

    /**
     * 状态信息
     */
    @FXML
    private FXTableView<ShellZKEnvNode> statTable;

    @Override
    public ShellZKServerTabController parent() {
        return (ShellZKServerTabController) super.parent();
    }

    /**
     * 刷新状态信息
     */
    @FXML
    private void refreshStat() {
        // 状态信息
        List<ShellZKEnvNode> statNodes = this.parent().getClient().statNodes();
        this.statTable.setItem(statNodes);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.root.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.refreshStat();
            }
        });
    }
}
