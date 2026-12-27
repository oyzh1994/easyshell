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
     * 设置OnRoles。
     *
     * @param onRoles 参数 onRoles。
     */
    public void setOnRoles(Consumer<ShellEtcdV3User> onRoles) {
        this.onRoles = onRoles;
    }

    /**
     * 设置On密码。
     *
     * @param onPassword on密码。
     */
    public void setOnPassword(Consumer<ShellEtcdV3User> onPassword) {
        this.onPassword = onPassword;
    }

    /**
     * 设置OnDelete。
     *
     * @param onDelete 参数 onDelete。
     */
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