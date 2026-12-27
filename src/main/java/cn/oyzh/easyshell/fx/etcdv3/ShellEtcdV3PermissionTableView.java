package cn.oyzh.easyshell.fx.etcdv3;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Permission;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.AddSVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * etcdv3角色权限表
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3PermissionTableView extends FXTableView<ShellEtcdV3Permission> {

    /**
     * 是否只读连接
     */
    private boolean readonly;

    /**
     * 授予权限回调
     */
    private Runnable onGrant;

    /**
     * 撤销权限回调
     */
    private Consumer<ShellEtcdV3Permission> onRevoke;

    /**
     * 当前角色是否为内置角色（内置角色禁用授予/撤销）
     */
    private boolean builtinRole;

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
     * 设置OnGrant。
     *
     * @param onGrant 参数 onGrant。
     */
    public void setOnGrant(Runnable onGrant) {
        this.onGrant = onGrant;
    }

    /**
     * 设置OnRevoke。
     *
     * @param onRevoke 参数 onRevoke。
     */
    public void setOnRevoke(Consumer<ShellEtcdV3Permission> onRevoke) {
        this.onRevoke = onRevoke;
    }

    /**
     * 判断是否BuiltinRole。
     *
     * @return 判断结果。
     */
    public boolean isBuiltinRole() {
        return builtinRole;
    }

    /**
     * 设置BuiltinRole。
     *
     * @param builtinRole 参数 builtinRole。
     */
    public void setBuiltinRole(boolean builtinRole) {
        this.builtinRole = builtinRole;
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
        ShellEtcdV3Permission data = this.getSelectedItem();
        MenuItem grant = MenuItemHelper.menuItem(ShellI18nHelper.etcdv3PermGrant(), new AddSVGGlyph(), () -> {
            if (this.onGrant != null) {
                this.onGrant.run();
            }
        });
        grant.setDisable(this.readonly || this.builtinRole || this.onGrant == null);
        items.add(grant);
        FXMenuItem revoke = MenuItemHelper.delete(() -> {
            if (this.onRevoke != null) {
                this.onRevoke.accept(data);
            }
        });
        revoke.setText(ShellI18nHelper.etcdv3PermRevoke());
        revoke.setDisable(this.readonly || this.builtinRole || data == null || this.onRevoke == null);
        items.add(revoke);
        items.add(MenuItemHelper.separator());
        FXMenuItem copy = MenuItemHelper.copy(() -> {
            if (data != null) {
                ClipboardUtil.setStringAndTip(data.summary());
            }
        });
        copy.setDisable(data == null);
        items.add(copy);
        return items;
    }
}