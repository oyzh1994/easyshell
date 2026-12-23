package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.provider.LLMProvider;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM provider table.
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMProviderTableView extends FXTableView<LLMProvider> {

    {
        TableViewUtil.copyCellDataOnDoubleClicked(this);
    }

    private Runnable addAction;

    private Runnable editAction;

    private Runnable deleteAction;

    /**
     * 获取添加Action
     *
     * @return 获取到的添加Action
     */
    public Runnable getAddAction() {
        return addAction;
    }

    /**
     * 设置添加Action
     *
     * @param addAction 添加Action
     */
    public void setAddAction(Runnable addAction) {
        this.addAction = addAction;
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
        List<LLMProvider> rows = this.getSelectedItems();
        menuItems.add(MenuItemHelper.add(this.addAction));

        FXMenuItem edit = MenuItemHelper.edit(this.editAction);
        edit.setDisable(rows.isEmpty());
        menuItems.add(edit);

        FXMenuItem delete = MenuItemHelper.delete(this.deleteAction);
        delete.setDisable(rows.isEmpty());
        menuItems.add(delete);
        return menuItems;
    }
}
