package cn.oyzh.easyshell.trees.hive.database;

import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.object.HiveDatabase;
import cn.oyzh.easyshell.hive.object.HiveIndex;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.hive.root.ShellHiveRootTreeItem;
import cn.oyzh.easyshell.trees.hive.table.ShellHiveTableTreeItem;
import cn.oyzh.easyshell.trees.hive.terminal.ShellHiveTerminalTreeItem;
import cn.oyzh.easyshell.trees.hive.view.ShellHiveViewTreeItem;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Hive 数据库节点。
 * <p>
 * database 即作用域节点，内部提供 Tables / Views / Queries / Terminal 分组；
 * 表、视图、记录与 SQL 的增删改查由公共模板 {@link ShellDBDatabaseTreeItem} 统一提供。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveDatabaseTreeItem extends ShellDBDatabaseTreeItem<ShellDBScopeTreeItemValue, HiveDatabase, ShellHiveClient, ShellHiveRootTreeItem> {

    /**
     * 构造数据库节点
     *
     * @param database 数据库对象
     * @param treeView 树视图
     */
    public ShellHiveDatabaseTreeItem(HiveDatabase database, RichTreeView treeView) {
        super(treeView, database);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::dbName, DatabaseSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellHiveClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellHiveClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellHiveClient>(this.getTreeView()));
        items.add(new ShellHiveTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void editDB() {
        this.showInfo();
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellHiveClient, ?> newTableNode(DBTable table) {
        return new ShellHiveTableTreeItem((HiveTable) table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellHiveClient, ?> newViewNode(DBView view) {
        return new ShellHiveViewTreeItem((HiveView) view, this.getTreeView());
    }

    @Override
    public DBTable newTable() {
        HiveTable table = new HiveTable();
        table.setDbName(this.dbName());
        return table;
    }

    @Override
    public DBView newView() {
        HiveView view = new HiveView();
        view.setDbName(this.dbName());
        return view;
    }

    @Override
    public DBIndex newIndex() {
        return new HiveIndex();
    }
}
