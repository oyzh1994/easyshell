package cn.oyzh.easyshell.fx.etcdv3;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3User;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.LockSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.PermissionSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * etcdv3用户表
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3UserTableView extends FXTableView<ShellEtcdV3User> {

    /**
     * 是否只读连接
     */
    private boolean readonly;

    /**
     * 新增用户回调
     */
    private Runnable onAdd;

    /**
     * 角色授权回调
     */
    private Consumer<ShellEtcdV3User> onRoles;

    /**
     * 修改密码回调
     */
    private Consumer<ShellEtcdV3User> onPassword;

    /**
     * 删除用户回调
     */
    private Consumer<ShellEtcdV3User> onDelete;

    public boolean isReadonly() {
        return readonly;
    }

    public void setReadonly(boolean readonly) {
        this.readonly = readonly;
    }

    public void setOnAdd(Runnable onAdd) {
        this.onAdd = onAdd;
    }

    public void setOnRoles(Consumer<ShellEtcdV3User> onRoles) {
        this.onRoles = onRoles;
    }

    public void setOnPassword(Consumer<ShellEtcdV3User> onPassword) {
        this.onPassword = onPassword;
    }

    public void setOnDelete(Consumer<ShellEtcdV3User> onDelete) {
        this.onDelete = onDelete;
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
        ShellEtcdV3User data = this.getSelectedItem();
        MenuItem add = MenuItemHelper.add(() -> {
            if (this.onAdd != null) {
                this.onAdd.run();
            }
        });
        add.setDisable(this.readonly || this.onAdd == null);
        items.add(add);
        items.add(MenuItemHelper.separator());
        MenuItem roles = MenuItemHelper.menuItem(ShellI18nHelper.etcdv3UserRolesTitle(), new PermissionSVGGlyph(), () -> {
            if (this.onRoles != null) {
                this.onRoles.accept(data);
            }
        });
        roles.setDisable(this.readonly || data == null || this.onRoles == null);
        items.add(roles);
        MenuItem password = MenuItemHelper.menuItem(ShellI18nHelper.etcdv3UserPassword(), new LockSVGGlyph(), () -> {
            if (this.onPassword != null) {
                this.onPassword.accept(data);
            }
        });
        password.setDisable(this.readonly || data == null || this.onPassword == null);
        items.add(password);
        items.add(MenuItemHelper.separator());
        FXMenuItem copy = MenuItemHelper.copy(() -> {
            if (data != null) {
                ClipboardUtil.setStringAndTip(data.getName());
            }
        });
        copy.setDisable(data == null);
        items.add(copy);
        FXMenuItem delete = MenuItemHelper.delete(() -> {
            if (this.onDelete != null) {
                this.onDelete.accept(data);
            }
        });
        delete.setDisable(this.readonly || data == null || this.onDelete == null);
        items.add(delete);
        return items;
    }

    /**
     * 复制选中用户信息
     */
    public void copySelected() {
        ShellEtcdV3User data = this.getSelectedItem();
        if (data != null) {
            ClipboardUtil.setStringAndTip(data.getName() + (data.getRoles().isEmpty() ? "" : "\n" + data.getRolesText()));
        }
    }
}