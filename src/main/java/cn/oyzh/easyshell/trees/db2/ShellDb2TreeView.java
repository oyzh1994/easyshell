package cn.oyzh.easyshell.trees.db2;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.trees.db2.root.ShellDb2RootTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.event.FXEventListener;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.util.Callback;

/**
 * Db2数据库树视图
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2TreeView extends RichTreeView implements FXEventListener {

    /**
     * Db2数据库客户端
     */
    private ShellDb2Client client;

    /**
     * 设置Db2数据库客户端
     *
     * @param client Db2数据库客户端
     */
    public void setClient(ShellDb2Client client) {
        this.client = client;
    }

    /**
     * 获取Db2数据库客户端
     *
     * @return Db2数据库客户端
     */
    public ShellDb2Client getClient() {
        return client;
    }

    @Override
    public ShellDb2TreeItemFilter getItemFilter() {
        // 初始化过滤器
        if (this.itemFilter == null) {
            this.itemFilter = new ShellDb2TreeItemFilter();
        }
        return (ShellDb2TreeItemFilter) this.itemFilter;
    }

    /**
     * 构造Db2数据库树视图
     */
    public ShellDb2TreeView() {
        this.dragContent = "db_tree_drag";
        this.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.setRoot(new ShellDb2RootTreeItem(this));
        this.root().expend();
    }

    @Override
    public ShellDb2RootTreeItem root() {
        return (ShellDb2RootTreeItem) super.root();
    }
}
