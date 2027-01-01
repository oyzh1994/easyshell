package cn.oyzh.easyshell.query.hive;

import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Hive SQL 查询编辑器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveQueryEditor extends ShellQueryEditor {

    private ShellHiveQueryPromptPopup promptPopup;

    @Override
    protected ShellHiveQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellHiveQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.promptPopup().setOnItemSelected(item -> this.promptPopup().autoComplete(this, item));
        this.setDialect(DBDialect.HIVE);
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
