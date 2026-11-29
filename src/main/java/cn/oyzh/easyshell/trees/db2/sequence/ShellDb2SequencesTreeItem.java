package cn.oyzh.easyshell.trees.db2.sequence;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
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
 * Db2数据库树序列类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2SequencesTreeItem extends ShellDb2TreeItem<ShellDb2SequencesTreeItemValue> {

    /**
     * 构造Db2数据库树序列类型节点
     *
     * @param treeView 树视图
     */
    public ShellDb2SequencesTreeItem(RichTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        this.setValue(new ShellDb2SequencesTreeItemValue(this));
    }

    @Override
    public ShellDb2SchemaTreeItem parent() {
        return (ShellDb2SchemaTreeItem) super.parent();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        FXMenuItem add = MenuItemHelper.addSequence(this::add);
        FXMenuItem reload = MenuItemHelper.refreshData(this::reloadChild);
        items.add(add);
        items.add(reload);
        return items;
    }

    /**
     * 新增序列
     */
    private void add() {
        Db2Sequence Sequence = new Db2Sequence();
        Sequence.setSchema(this.schema());
        ShellDb2EventUtil.designSequence(Sequence, this.parent());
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
                        List<Db2Sequence> sequences = this.client().selectSequencesSimple(this.schema());
                        // 无数据直接更新列表
                        if (this.isChildEmpty()) {
                            List<TreeItem<?>> list = new ArrayList<>();
                            for (Db2Sequence Sequence : sequences) {
                                list.add(new ShellDb2SequenceTreeItem(Sequence, this.getTreeView()));
                            }
                            this.setChild(list);
                        } else {// 有数据则执行删除、新增、更新操作
                            ObservableList children = this.richChildren();
                            ObservableList<ShellDb2SequenceTreeItem> list = children;
                            List<ShellDb2SequenceTreeItem> delList = new ArrayList<>();
                            List<ShellDb2SequenceTreeItem> addList = new ArrayList<>();
                            // 删除
                            for (ShellDb2SequenceTreeItem item : list) {
                                if (sequences.parallelStream().noneMatch(f -> f.compare(item.value()))) {
                                    delList.add(item);
                                }
                            }
                            // 新增
                            for (Db2Sequence f : sequences) {
                                if (list.parallelStream().noneMatch(item -> f.compare(item.value()))) {
                                    addList.add(new ShellDb2SequenceTreeItem(f, this.getTreeView()));
                                }
                            }
                            // 更新
                            for (ShellDb2SequenceTreeItem item : list) {
                                if (!addList.contains(item) && !delList.contains(item)) {
                                    sequences.parallelStream().filter(f -> f.compare(item.value())).findFirst().ifPresent(f -> item.value().copy(f));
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
//        this.clearSequenceSize();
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
//     * 获取序列数量
//     *
//     * @return 序列数量
//     */
//    public int sequenceSize() {
//        try {
//            return this.client().sequenceSize(this.schema());
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//        return 0;
//    }

    // [已停用] 旧的数量缓存字段（保留备用）
//    /**
//     * 序列数量
//     */
//    private Integer sequenceSize;

    /**
     * 获取序列数量
     * <p>
     * 懒加载：仅在序列列表加载完成后直接使用已加载的子节点数量，避免打开模式时执行数量查询导致卡顿。
     *
     * @return 序列数量，未加载时返回null表示暂无数量
     */
    public Integer getSequenceSize() {
        // 未加载或加载中不显示数量，数量取自已加载的子节点，不访问数据库
        if (!this.isLoaded() || this.isLoading()) {
            return null;
        }
        return this.unfilteredChildrenSize();
    }

    // [已停用] 旧的缓存数量实现（保留备用）
//    /**
//     * 获取序列数量
//     *
//     * @return 序列数量
//     */
//    public synchronized Integer getSequenceSize() {
//        if (this.sequenceSize == null) {
//            this.sequenceSize = this.sequenceSize();
//        }
//        return this.sequenceSize;
//    }

    /**
     * 添加序列
     *
     * @param Sequence 序列
     */
    public void addSequence(Db2Sequence Sequence) {
        this.addChild(new ShellDb2SequenceTreeItem(Sequence, this.getTreeView()));
        this.sortChild(this.isSortAsc());
//        this.clearSequenceSize();
    }

    // [已停用] 旧的缓存清理实现（保留备用）
//    /**
//     * 清空序列数量缓存
//     */
//    public void clearSequenceSize() {
//        this.sequenceSize = null;
//    }
}
