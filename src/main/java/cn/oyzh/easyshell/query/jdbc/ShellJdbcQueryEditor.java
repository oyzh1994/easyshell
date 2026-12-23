package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用 JDBC SQL 查询编辑器。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcQueryEditor extends ShellQueryEditor {

    /**
     * 提示弹窗
     */
    private ShellJdbcQueryPromptPopup promptPopup;

    @Override
    protected ShellJdbcQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellJdbcQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.promptPopup().setOnItemSelected(item -> this.promptPopup().autoComplete(this, item));
        this.setDialect(DBDialect.JDBC);
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<MenuItem> menuItems = new ArrayList<>();
        if (this.isSelectedText()) {
            FXMenuItem menuItem = MenuItemHelper.runSelected(this::run);
            menuItems.add(menuItem);
        }
        if (!menuItems.isEmpty()) {
            menuItems.add(MenuItemHelper.separator());
        }
        menuItems.addAll(super.getMenuItems());
        return menuItems;
    }
}
