package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.llm.session.LLMSession;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM会话表格
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMSessionTableView extends FXTableView<LLMSession> {

    private Runnable restoreAction;

    private Runnable editAction;

    private Runnable deleteAction;

    /**
     * 获取RestoreAction
     *
     * @return 获取到的RestoreAction
     */
    public Runnable getRestoreAction() {
        return restoreAction;
    }

    /**
     * 设置RestoreAction
     *
     * @param restoreAction restoreAction
     */
    public void setRestoreAction(Runnable restoreAction) {
        this.restoreAction = restoreAction;
    }

    /**
     * 获取编辑Action
     *
     * @return 获取到的编辑Action
     */
    public Runnable getEditAction() {
        return editAction;
    }

    /**
     * 设置编辑Action
     *
     * @param editAction 编辑Action
     */
    public void setEditAction(Runnable editAction) {
        this.editAction = editAction;
    }

    /**
     * 获取删除Action
     *
     * @return 获取到的删除Action
     */
    public Runnable getDeleteAction() {
        return deleteAction;
    }

    /**
     * 设置删除Action
     *
     * @param deleteAction 删除Action
     */
    public void setDeleteAction(Runnable deleteAction) {
        this.deleteAction = deleteAction;
    }

    @Override
    protected void initEvenListener() {
        super.initEvenListener();
        this.setOnContextMenuRequested(event -> {
            List<? extends MenuItem> items = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(items)) {
                this.showContextMenu(items, event.getScreenX(), event.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<FXMenuItem> menuItems = new ArrayList<>();
        List<LLMSession> rows = this.getSelectedItems();
        FXMenuItem restore = MenuItemHelper.restore(this.restoreAction);
        restore.setDisable(rows.size() != 1);
        menuItems.add(restore);

        FXMenuItem edit = MenuItemHelper.edit(this.editAction);
        edit.setDisable(rows.size() != 1);
        menuItems.add(edit);

        FXMenuItem delete = MenuItemHelper.delete(this.deleteAction);
        delete.setDisable(rows.isEmpty());
        menuItems.add(delete);
        return menuItems;
    }

    @Override
    public void initNode() {
        this.setSelectionMode(SelectionMode.MULTIPLE);
        super.initNode();
    }
}
