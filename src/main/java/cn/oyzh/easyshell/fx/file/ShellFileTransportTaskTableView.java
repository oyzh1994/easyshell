package cn.oyzh.easyshell.fx.file;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.file.ShellFileTransportTask;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.tableview.TableViewMouseSelectHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 文件传输任务表格视图
 *
 * @author oyzh
 * @since 2025-03-21
 */
public class ShellFileTransportTaskTableView extends FXTableView<ShellFileTransportTask> {

    @Override
    public void initNode() {
        this.setSelectionMode(SelectionMode.MULTIPLE);
        super.initNode();
    }

    @Override
    protected void initEvenListener() {
        super.initEvenListener();
        // 右键菜单事件
        this.setOnContextMenuRequested(e -> {
            List<? extends MenuItem> menuItems = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(menuItems)) {
                this.showContextMenu(menuItems, e.getScreenX(), e.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
        // 初始化鼠标多选辅助类
        TableViewMouseSelectHelper.install(this);
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<ShellFileTransportTask> tasks = this.getSelectedItems();
        if (CollectionUtil.isEmpty(tasks)) {
            return Collections.emptyList();
        }
        List<MenuItem> menuItems = new ArrayList<>();
        List<ShellFileTransportTask> list = new ArrayList<>(tasks);
        // 取消
        MenuItem cancel = MenuItemHelper.cancel(() -> this.cancel(list));
        menuItems.add(cancel);

        // 重试
        MenuItem retry = MenuItemHelper.retry(() -> this.retry(list));
        menuItems.add(retry);

        // 错误
        ShellFileTransportTask task = list.getFirst();
        MenuItem errorInfo = MenuItemHelper.errorInfo(() -> this.errorInfo(task));
        errorInfo.setDisable(list.size() != 1 || !task.isFailed());
        menuItems.add(errorInfo);
        return menuItems;
    }

    /**
     * 取消
     *
     * @param tasks 任务列表
     */
    protected void cancel(List<ShellFileTransportTask> tasks) {
        for (ShellFileTransportTask task : tasks) {
            task.cancel();
        }
    }

    /**
     * 重试
     *
     * @param tasks 任务列表
     */
    protected void retry(List<ShellFileTransportTask> tasks) {
        for (ShellFileTransportTask task : tasks) {
            if (task.isFailed()) {
                task.retry();
            }
        }
    }

    /**
     * 错误信息
     *
     * @param task 任务
     */
    protected void errorInfo(ShellFileTransportTask task) {
        ShellViewFactory.fileError(task, this.getWindow());
    }

    /**
     * 取消
     */
    public void cancel() {
        List<ShellFileTransportTask> tasks = new ArrayList<>(this.getSelectedItems());
        for (ShellFileTransportTask task : tasks) {
            task.cancel();
        }
    }
}
