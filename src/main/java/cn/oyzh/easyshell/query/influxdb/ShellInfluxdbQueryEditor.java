package cn.oyzh.easyshell.query.influxdb;

import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * InfluxDB SQL 查询编辑器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbQueryEditor extends ShellQueryEditor {

    private ShellInfluxdbQueryPromptPopup promptPopup;

    @Override
    protected ShellInfluxdbQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellInfluxdbQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.promptPopup().setOnItemSelected(item -> this.promptPopup().autoComplete(this, item));
        this.setDialect(DBDialect.INFLUXDB);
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
