package cn.oyzh.easyshell.trees.db2.procedure;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeItem;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.collections.ObservableList;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Db2数据库树过程类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2ProceduresTreeItem extends ShellDb2TreeItem<ShellDb2ProceduresTreeItemValue> {

    /**
     * 构造Db2数据库树过程类型节点
     *
     * @param treeView 树视图
     */
    public ShellDb2ProceduresTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        this.setValue(new ShellDb2ProceduresTreeItemValue(this));
    }

    @Override
    public ShellDb2SchemaTreeItem parent() {
        return (ShellDb2SchemaTreeItem) super.parent();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem add = MenuItemHelper.addProcedure(this::add);
        FXMenuItem reload = MenuItemHelper.refreshData(this::reloadChild);
        items.add(add);
        items.add(reload);
        return items;
    }

    /**
     * 新增过程
     */
    private void add() {
        Db2Procedure procedure = new Db2Procedure();
        procedure.setSchema(this.schema());
        ShellDb2EventUtil.designProcedure(procedure, this.parent());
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
                        List<Db2Procedure> procedures = this.client().selectProceduresSimple(this.schema());
                        // 无数据直接更新列表
                        if (this.isChildEmpty()) {
                            List<TreeItem<?>> list = new ArrayList<>();
                            for (Db2Procedure procedure : procedures) {
                                list.add(new ShellDb2ProcedureTreeItem(procedure, this.getTreeView()));
                            }
                            this.setChild(list);
                        } else {// 有数据则执行删除、新增、更新操作
                            ObservableList children = this.richChildren();
                            ObservableList<ShellDb2ProcedureTreeItem> list = children;
                            List<ShellDb2ProcedureTreeItem> delList = new ArrayList<>();
                            List<ShellDb2ProcedureTreeItem> addList = new ArrayList<>();
                            // 删除
                            for (ShellDb2ProcedureTreeItem item : list) {
                                if (procedures.parallelStream().noneMatch(f -> f.compare(item.value()))) {
                                    delList.add(item);
                                }
                            }
                            // 新增
                            for (Db2Procedure f : procedures) {
                                if (list.parallelStream().noneMatch(item -> f.compare(item.value()))) {
                                    addList.add(new ShellDb2ProcedureTreeItem(f, this.getTreeView()));
                                }
                            }
                            // 更新
                            for (ShellDb2ProcedureTreeItem item : list) {
                                if (!addList.contains(item) && !delList.contains(item)) {
                                    procedures.parallelStream().filter(f -> f.compare(item.value())).findFirst().ifPresent(f -> item.value().copy(f));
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

    @Override
    public void reloadChild() {
//        this.clearProcedureSize();
        this.clearChild();
        this.setLoaded(false);
        this.loadChild();
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.parent().schema();
    }

    /**
     * 获取Db2数据库客户端
     *
     * @return Db2数据库客户端
     */
    public ShellDb2Client client() {
        return this.parent().client();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
    }

    // [已停用] 旧的数量查询实现（保留备用）
//    /**
//     * 获取过程数量
//     *
//     * @return 过程数量
//     */
//    public int procedureSize() {
//        try {
//            return this.client().procedureSize(this.schema());
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//        return 0;
//    }

    // [已停用] 旧的数量缓存字段（保留备用）
//    /**
//     * 过程数量
//     */
//    private Integer procedureSize;

    /**
     * 获取过程数量
     * <p>
     * 懒加载：仅在过程列表加载完成后直接使用已加载的子节点数量，避免打开模式时执行数量查询导致卡顿。
     *
     * @return 过程数量，未加载时返回null表示暂无数量
     */
    public Integer getProcedureSize() {
        // 未加载或加载中不显示数量，数量取自已加载的子节点，不访问数据库
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    // [已停用] 旧的缓存数量实现（保留备用）
//    /**
//     * 获取过程数量
//     *
//     * @return 过程数量
//     */
//    public synchronized Integer getProcedureSize() {
//        if (this.procedureSize == null) {
//            this.procedureSize = this.procedureSize();
//        }
//        return this.procedureSize;
//    }

    /**
     * 添加过程
     *
     * @param procedure 过程
     */
    public void addProcedure(Db2Procedure procedure) {
        this.addChild(new ShellDb2ProcedureTreeItem(procedure, this.getTreeView()));
        this.sortChild(this.isSortAsc());
//        this.clearProcedureSize();
    }

    // [已停用] 旧的缓存清理实现（保留备用）
//    /**
//     * 清空过程数量缓存
//     */
//    public void clearProcedureSize() {
//        this.procedureSize = null;
//    }
}
