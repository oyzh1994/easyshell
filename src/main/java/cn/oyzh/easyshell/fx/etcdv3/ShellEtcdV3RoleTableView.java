package cn.oyzh.easyshell.fx.etcdv3;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Role;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * etcdv3角色表
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3RoleTableView extends FXTableView<ShellEtcdV3Role> {

    /**
     * 是否只读连接
     */
    private boolean readonly;

    /**
     * 新增角色回调
     */
    private Runnable onAdd;

    /**
     * 删除角色回调
     */
    private Consumer<ShellEtcdV3Role> onDelete;

    /**
     * 刷新回调
     */
    private Runnable onRefresh;

    /**
     * 判断是否Readonly。
     *
     * @return 判断结果。
     */
    public boolean isReadonly() {
        return readonly;
    }

    /**
     * 设置Readonly。
     *
     * @param readonly 参数 readonly。
     */
    public void setReadonly(boolean readonly) {
        this.readonly = readonly;
    }

    /**
     * 设置OnAdd。
     *
     * @param onAdd 参数 onAdd。
     */
    public void setOnAdd(Runnable onAdd) {
        this.onAdd = onAdd;
    }

    /**
     * 设置OnDelete。
     *
     * @param onDelete 参数 onDelete。
     */
    public void setOnDelete(Consumer<ShellEtcdV3Role> onDelete) {
        this.onDelete = onDelete;
    }

    /**
     * 设置OnRefresh。
     *
     * @param onRefresh 参数 onRefresh。
     */
    public void setOnRefresh(Runnable onRefresh) {
        this.onRefresh = onRefresh;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.setOnContextMenuRequested(e -> {
            List<? extends MenuItem> menuItems = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(menuItems)) {
                this.showContextMenu(menuItems, e.getScreenX(), e.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        ShellEtcdV3Role data = this.getSelectedItem();
        MenuItem add = MenuItemHelper.add(() -> {
            if (this.onAdd != null) {
                this.onAdd.run();
            }
        });
        add.setDisable(this.readonly || this.onAdd == null);
        items.add(add);
        FXMenuItem delete = MenuItemHelper.delete(() -> {
            if (this.onDelete != null) {
                this.onDelete.accept(data);
            }
        });
        delete.setDisable(this.readonly || data == null || data.isBuiltin() || this.onDelete == null);
        items.add(delete);
        items.add(MenuItemHelper.separator());
        FXMenuItem copy = MenuItemHelper.copy(() -> {
            if (data != null) {
                ClipboardUtil.setStringAndTip(data.getName());
            }
        });
        copy.setDisable(data == null);
        items.add(copy);
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> {
            if (this.onRefresh != null) {
                this.onRefresh.run();
            }
        });
        refresh.setDisable(this.onRefresh == null);
        items.add(refresh);
        return items;
    }
}