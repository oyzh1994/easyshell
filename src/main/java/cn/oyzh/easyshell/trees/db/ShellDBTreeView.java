package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.event.FXEventListener;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeView;
import javafx.util.Callback;

/**
 * 数据库树视图
 * <p>
 * 统一客户端、选择模式、单元格工厂、过滤器与根节点初始化，
 * 子类只需提供具体根节点与过滤器。
 *
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTreeView<C extends ShellBaseClient & DBClient> extends RichTreeView implements FXEventListener {

    /**
     * 数据库客户端
     */
    private C client;

    /**
     * 构造数据库树视图
     */
    protected ShellDBTreeView() {
        this.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.setRoot(this.createRoot());
    }

    /**
     * 设置数据库客户端
     *
     * @param client 客户端
     */
    public void setClient(C client) {
        this.client = client;
    }

    /**
     * 获取数据库客户端
     *
     * @return 客户端
     */
    public C getClient() {
        return this.client;
    }

    /**
     * 创建根节点
     *
     * @return 根节点
     */
    protected abstract ShellDBTreeItem<?, C> createRoot();

    /**
     * 创建节点过滤器
     *
     * @return 节点过滤器
     */
    protected abstract ShellDBTreeItemFilter<C> createItemFilter();

    @Override
    @SuppressWarnings("unchecked")
    public ShellDBTreeItem<?, C> root() {
        return (ShellDBTreeItem<?, C>) super.root();
    }

    @Override
    @SuppressWarnings("unchecked")
    public ShellDBTreeItemFilter<C> getItemFilter() {
        if (this.itemFilter == null) {
            this.itemFilter = this.createItemFilter();
        }
        return (ShellDBTreeItemFilter<C>) this.itemFilter;
    }
}
