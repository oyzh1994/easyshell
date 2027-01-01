package cn.oyzh.easyshell.trees.influxdb.table;

import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * InfluxDB 表（measurement）节点。
 * <p>
 * measurement 没有表设计页，因此菜单不提供「设计表」；
 * 支持打开记录、重命名（SELECT INTO 重建）、清空（DELETE FROM）、删除（DROP MEASUREMENT）、
 * 转储、导出、克隆（含数据）与表信息。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, DBTable, ShellInfluxdbClient, ShellDBTablesTreeItem<ShellInfluxdbClient>> {

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellInfluxdbTableTreeItem(DBTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        items.add(MenuItemHelper.openTable(this::open));
        items.add(MenuItemHelper.renameTable(this::rename));
        items.add(MenuItemHelper.clearTable(this::clear));
        items.add(MenuItemHelper.deleteTable(this::delete));
        items.add(MenuItemHelper.separator());
        items.add(MenuItemHelper.dumpData(this::dump));
        items.add(MenuItemHelper.exportData(this::export));
        if (this.cloneSupported()) {
            Menu cloneMenu = MenuItemHelper.menu(I18nHelper.cloneTable(), new CopySVGGlyph());
            cloneMenu.getItems().add(MenuItemHelper.menuItem(this.cloneWithDataText(), () -> this.cloneObject(true)));
            items.add(cloneMenu);
        }
        if (this.infoSupported()) {
            items.add(MenuItemHelper.tableInfo(this::showInfo));
        }
        return items;
    }

    @Override
    protected void dropObject() {
        this.client().dropTable(this.client().table(this.dbName(), null, this.tableName()));
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameTable(new DBRenameParam(this.dbName(), null, oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.clearColumnsCache();
        this.parent().doSort();
    }

    @Override
    public void dump() {
        ShellInfluxdbViewFactory.dumpData(this.client(), this.dbName(), this.tableName(), 2, 0);
    }

    @Override
    public void export() {
        ShellInfluxdbViewFactory.exportData(this.client(), this.dbName(), this.tableName(), 0, null);
    }

    @Override
    protected ShellInfoTable loadTableInfo() {
        InfluxdbTable table = this.client().selectTable(this.client().tableParam(this.dbName(), null, this.tableName()));
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(DBDialect.INFLUXDB, table.getName())
                .type(table.getType())
                .comment(table.getComment());
    }

    @Override
    protected String cloneWithDataText() {
        return I18nHelper.data();
    }

    @Override
    public String cloneStructureText() {
        return I18nHelper.structure();
    }
}
