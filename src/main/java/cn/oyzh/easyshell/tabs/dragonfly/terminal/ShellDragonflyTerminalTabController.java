package cn.oyzh.easyshell.tabs.dragonfly.terminal;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.terminal.dragonfly.DragonflyTerminalPane;
import cn.oyzh.easyshell.trees.dragonfly.database.ShellDragonflyDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import javafx.fxml.FXML;

/**
 * dragonfly命令行tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyTerminalTabController extends RichTabController {

    /**
     * dragonfly命令行文本域
     */
    @FXML
    private DragonflyTerminalPane terminal;

    /**
     * 数据库节点
     */
    private ShellDragonflyDatabaseTreeItem dbItem;

    /**
     * 初始化
     *
     * @param dbItem 数据库节点
     */
    public void init(ShellDragonflyDatabaseTreeItem dbItem) {
        this.dbItem = dbItem;
        // 如果tab已被选中，则直接初始化终端
        if (this.getTab() != null && this.getTab().isSelected()) {
            this.initTerminal();
        }
    }

    /**
     * 初始化终端
     */
    private void initTerminal() {
        if (this.dbItem != null && this.terminal.getClient() == null) {
            this.terminal.init(this.dbItem.client(), this.dbItem.dbIndex());
        }
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    public ShellDragonflyDatabaseTreeItem dbItem() {
        return dbItem;
    }

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public Integer dbIndex() {
        return this.terminal.getDbIndex();
    }

    /**
     * dragonfly信息
     *
     * @return 当前dragonfly信息
     */
    protected ShellConnect shellConnect() {
        return this.terminal.shellConnect();
    }

    /**
     * 获取dragonfly客户端
     *
     * @return dragonfly客户端
     */
    public ShellDragonflyClient getClient() {
        return this.terminal.getClient();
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
