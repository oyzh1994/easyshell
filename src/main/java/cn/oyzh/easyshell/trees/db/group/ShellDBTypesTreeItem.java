package cn.oyzh.easyshell.trees.db.group;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTypeTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTypesTreeItemValue;
import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeEventUtil;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库类型（自定义类型）类型节点
 * <p>
 * 各支持自定义类型的数据库共用此节点，类型数据与操作由 {@link ShellTypeTarget} 提供。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBTypesTreeItem extends RichTreeItem<ShellDBTypesTreeItemValue> {

    /**
     * 类型设计目标
     */
    private final ShellTypeTarget target;

    /**
     * 构造数据库类型节点
     *
     * @param treeView 树视图
     * @param target   类型设计目标
     */
    public ShellDBTypesTreeItem(RichTreeView treeView, ShellTypeTarget target) {
        super(treeView);
        super.setFilterable(true);
        this.target = target;
        this.setValue(new ShellDBTypesTreeItemValue(this));
    }

    /**
     * 获取类型设计目标
     *
     * @return 类型设计目标
     */
    public ShellTypeTarget target() {
        return target;
    }

    /**
     * 获取类型所属范围（模式名称）
     *
     * @return 范围名称
     */
    public String scope() {
        return this.target.typeScope();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        boolean editable = !(this.target instanceof ShellDBTreeItem<?, ?> targetItem) || targetItem.supportObjectEdit();
        if (editable) {
            items.add(MenuItemHelper.addType(this::add));
        }
        items.add(MenuItemHelper.refreshData(this::reloadChild));
        return items;
    }

    /**
     * 新增类型
     */
    private void add() {
        ShellDBTypeEventUtil.designType(this.target, this.target.newType());
    }

    @Override
    public boolean itemVisible() {
        return this.isVisible();
    }

    @Override
    public void loadChild() {
        if (!this.isWaiting() && !this.isLoaded() && !this.isLoading()) {
            this.setLoaded(true);
            this.setLoading(true);
            Task task = TaskBuilder.newBuilder()
                    .onStart(() -> {
                        List<? extends DBType> types = this.target.selectTypes();
                        // 无数据直接更新列表
                        if (this.isChildEmpty()) {
                            List<TreeItem<?>> list = new ArrayList<>();
                            for (DBType type : types) {
                                list.add(new ShellDBTypeTreeItem(type, this.getTreeView(), this.target));
                            }
                            this.setChild(list);
                        } else {// 有数据则执行删除、新增、更新操作
                            ObservableList children = this.richChildren();
                            ObservableList<ShellDBTypeTreeItem> list = children;
                            List<ShellDBTypeTreeItem> delList = new ArrayList<>();
                            List<ShellDBTypeTreeItem> addList = new ArrayList<>();
                            // 删除
                            for (ShellDBTypeTreeItem item : list) {
                                if (types.parallelStream().noneMatch(f -> this.isSame(f, item.value()))) {
                                    delList.add(item);
                                }
                            }
                            // 新增
                            for (DBType type : types) {
                                if (list.parallelStream().noneMatch(item -> this.isSame(type, item.value()))) {
                                    addList.add(new ShellDBTypeTreeItem(type, this.getTreeView(), this.target));
                                }
                            }
                            list.removeAll(delList);
                            list.addAll(addList);
                        }
                    })
                    .onSuccess(this::expend)
                    .onError(ex -> {
                        this.setLoaded(false);
                        MessageBox.exception(ex, this.getWindow());
                    })
                    .onFinish(() -> {
                        this.setLoading(false);
                        this.doFilter();
                        this.doSort();
                    })
                    .build();
            // 执行业务
            this.startWaiting(task);
        }
    }

    /**
     * 是否为同一个类型
     *
     * @param type1 类型1
     * @param type2 类型2
     * @return 是否为同一个类型
     */
    private boolean isSame(DBType type1, DBType type2) {
        if (type1 == null || type2 == null) {
            return false;
        }
        return StringUtil.equalsIgnoreCase(type1.getName(), type2.getName());
    }

    /**
     * 获取类型数量
     * <p>
     * 懒加载：仅在类型列表加载完成后直接使用已加载的子节点数量，避免打开模式时执行数量查询导致卡顿。
     *
     * @return 类型数量，未加载时返回null表示暂无数量
     */
    public Integer getTypeSize() {
        // 未加载或加载中不显示数量，数量取自已加载的子节点，不访问数据库
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }
}
