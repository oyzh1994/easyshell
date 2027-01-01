package cn.oyzh.easyshell.trees.influxdb.database;

import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbTable;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.influxdb.root.ShellInfluxdbRootTreeItem;
import cn.oyzh.easyshell.trees.influxdb.table.ShellInfluxdbTableTreeItem;
import cn.oyzh.easyshell.trees.influxdb.table.ShellInfluxdbTablesTreeItem;
import cn.oyzh.easyshell.trees.influxdb.terminal.ShellInfluxdbTerminalTreeItem;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * InfluxDB 数据库节点。
 * <p>
 * InfluxDB 的作用域是数据库（database），数据库下只有 measurement（表）、查询与终端分组；
 * 不支持视图、索引、触发器、例程、序列与事件。measurement 由写入隐式创建，不提供表设计页。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbDatabaseTreeItem extends ShellDBDatabaseTreeItem<ShellDBScopeTreeItemValue, InfluxdbDatabase, ShellInfluxdbClient, ShellInfluxdbRootTreeItem> {

    /**
     * 构造数据库节点
     *
     * @param database 数据库对象
     * @param treeView 树视图
     */
    public ShellInfluxdbDatabaseTreeItem(InfluxdbDatabase database, RichTreeView treeView) {
        super(treeView, database);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::dbName, DatabaseSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellInfluxdbTablesTreeItem(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellInfluxdbClient>(this.getTreeView()));
        items.add(new ShellInfluxdbTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void editDB() {
        // InfluxDB 不支持修改数据库选项（保留策略等需通过 InfluxQL 管理）
        MessageBox.warn(I18nHelper.operationNotSupport(), this.getWindow());
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellInfluxdbClient, ?> newTableNode(DBTable table) {
        return new ShellInfluxdbTableTreeItem(table, this.getTreeView());
    }

    @Override
    public DBTable newTable() {
        InfluxdbTable table = new InfluxdbTable();
        table.setDbName(this.dbName());
        return table;
    }
}
