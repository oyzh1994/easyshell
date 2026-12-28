package cn.oyzh.easyshell.fx.etcd;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdRole;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.list.FXListView;
import javafx.scene.control.ListCell;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * etcd角色复选列表（大量角色时使用列表展示，支持勾选）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdRoleListView extends FXListView<ShellEtcdRole> {

    /**
     * 已勾选角色名
     */
    private final Set<String> checkedRoles = new LinkedHashSet<>();

    public ShellEtcdRoleListView() {
        this.setCellFactory(list -> new RoleCheckCell());
    }

    /**
     * 设置角色列表与初始勾选角色
     *
     * @param roles   角色列表
     * @param checked 初始勾选的角色名（可为null）
     */
    public void setRoles(List<ShellEtcdRole> roles, Collection<String> checked) {
        this.checkedRoles.clear();
        if (checked != null) {
            this.checkedRoles.addAll(checked);
        }
        this.getItems().setAll(roles == null ? new ArrayList<>() : roles);
        this.refresh();
    }

    /**
     * 获取已勾选的角色名
     *
     * @return 角色名集合
     */
    public Set<String> getCheckedRoles() {
        return new LinkedHashSet<>(this.checkedRoles);
    }

    /**
     * 角色是否已勾选
     *
     * @param role 角色名
     * @return 结果
     */
    public boolean isChecked(String role) {
        return this.checkedRoles.contains(role);
    }

    /**
     * 设置角色勾选状态
     *
     * @param role    角色名
     * @param checked 是否勾选
     */
    public void setChecked(String role, boolean checked) {
        if (role == null) {
            return;
        }
        if (checked) {
            this.checkedRoles.add(role);
        } else {
            this.checkedRoles.remove(role);
        }
    }

    /**
     * 角色复选单元格
     */
    private class RoleCheckCell extends ListCell<ShellEtcdRole> {

        /**
         * 复选框
         */
        private final FXCheckBox checkBox = new FXCheckBox();

        /**
         * 是否正在同步展示状态
         */
        private boolean updating;

        RoleCheckCell() {
            this.checkBox.selectedChanged((observable, oldValue, newValue) -> {
                if (this.updating) {
                    return;
                }
                ShellEtcdRole item = this.getItem();
                if (item != null) {
                    ShellEtcdRoleListView.this.setChecked(item.getName(), newValue);
                }
            });
        }

        @Override
        protected void updateItem(ShellEtcdRole item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                this.setGraphic(null);
                this.setText(null);
                return;
            }
            this.updating = true;
            try {
                this.checkBox.setText(item.getName());
                this.checkBox.setSelected(ShellEtcdRoleListView.this.isChecked(item.getName()));
            } finally {
                this.updating = false;
            }
            this.setGraphic(this.checkBox);
        }
    }
}