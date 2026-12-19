package cn.oyzh.easyshell.query.access;

import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.text.Font;

import java.util.ArrayList;
import java.util.List;

/**
 * Access SQL 查询编辑器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessQueryEditor extends ShellQueryEditor {

    private ShellAccessQueryPromptPopup promptPopup;

    @Override
    protected ShellAccessQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellAccessQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.promptPopup().setOnItemSelected(item -> this.promptPopup().autoComplete(this, item));
        this.setDialect(DBDialect.ACCESS);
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
