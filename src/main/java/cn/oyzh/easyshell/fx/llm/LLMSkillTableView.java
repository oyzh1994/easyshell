package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.llm.skill.LLMSkill;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Agent Skill 表格。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMSkillTableView extends FXTableView<LLMSkill> {

    {
        TableViewUtil.copyCellDataOnDoubleClicked(this);
    }

    private Runnable addAction;

    private Runnable editAction;

    private Runnable deleteAction;

    private Runnable exportAction;

    /**
     * 设置添加Action
     *
     * @param addAction 添加Action
     */
    public void setAddAction(Runnable addAction) {
        this.addAction = addAction;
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
     * 设置删除Action
     *
     * @param deleteAction 删除Action
     */
    public void setDeleteAction(Runnable deleteAction) {
        this.deleteAction = deleteAction;
    }

    /**
     * 设置ExportAction
     *
     * @param exportAction exportAction
     */
    public void setExportAction(Runnable exportAction) {
        this.exportAction = exportAction;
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
        List<MenuItem> items = new ArrayList<>();
        boolean empty = this.getSelectedItems().isEmpty();
        items.add(MenuItemHelper.add(this.addAction));
        MenuItem edit = MenuItemHelper.edit(this.editAction);
        edit.setDisable(empty);
        items.add(edit);
        MenuItem delete = MenuItemHelper.delete(this.deleteAction);
        delete.setDisable(empty);
        items.add(delete);
        MenuItem export = MenuItemHelper.export(this.exportAction);
        export.setDisable(empty);
        items.add(export);
        return items;
    }
}
