package cn.oyzh.easyshell.fx.file;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.file.ShellFileDownloadTask;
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
 * 文件下载任务表格视图
 *
 * @author oyzh
 * @since 2025-04-26
 */
public class ShellFileDownloadTaskTableView extends FXTableView<ShellFileDownloadTask> {

    @Override
    public void initNode() {
        super.initNode();
        this.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    }

    @Override
    protected void initEvenListener() {
        super.initEvenListener();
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
        List<ShellFileDownloadTask> tasks = this.getSelectedItems();
        if (CollectionUtil.isEmpty(tasks)) {
            return Collections.emptyList();
        }
        List<MenuItem> menuItems = new ArrayList<>();
        List<ShellFileDownloadTask> list = new ArrayList<>(tasks);
        // 取消
        MenuItem cancel = MenuItemHelper.cancel(() -> this.cancel(list));
        menuItems.add(cancel);

        // 重试
        MenuItem retry = MenuItemHelper.retry(() -> this.retry(list));
        menuItems.add(retry);

        // 错误
        ShellFileDownloadTask task = list.getFirst();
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
    protected void cancel(List<ShellFileDownloadTask> tasks) {
        for (ShellFileDownloadTask task : tasks) {
            task.cancel();
        }
    }

    /**
     * 重试
     *
     * @param tasks 任务列表
     */
    protected void retry(List<ShellFileDownloadTask> tasks) {
        for (ShellFileDownloadTask task : tasks) {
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
    protected void errorInfo(ShellFileDownloadTask task) {
        ShellViewFactory.fileError(task, this.getWindow());
    }

}
