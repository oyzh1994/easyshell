package cn.oyzh.easyshell.trees.trino.schema;

import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoSchema;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.trino.database.ShellTrinoDatabaseTreeItem;
import cn.oyzh.easyshell.trees.trino.table.ShellTrinoTableTreeItem;
import cn.oyzh.easyshell.trees.trino.terminal.ShellTrinoTerminalTreeItem;
import cn.oyzh.easyshell.trees.trino.view.ShellTrinoViewTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.easyshell.util.trino.ShellTrinoViewFactory;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Trino schema 节点（模式层级）。
 * <p>
 * schema 下提供 Tables / Views / Queries / Terminal 分组；Trino 不提供索引、外键、触发器、
 * 函数、存储过程、序列、自定义类型与事件，因此不展示这些分组。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, TrinoSchema, ShellTrinoClient, ShellTrinoDatabaseTreeItem> {

    /**
     * 构造 Trino schema 节点
     *
     * @param schema   schema 对象
     * @param treeView 树视图
     */
    public ShellTrinoSchemaTreeItem(TrinoSchema schema, RichTreeView treeView) {
        super(treeView, schema);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellTrinoClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellTrinoClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellTrinoClient>(this.getTreeView()));
        items.add(new ShellTrinoTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellTrinoClient, ?> newTableNode(DBTable table) {
        return new ShellTrinoTableTreeItem((TrinoTable) table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellTrinoClient, ?> newViewNode(DBView view) {
        return new ShellTrinoViewTreeItem((TrinoView) view, this.getTreeView());
    }

    @Override
    public DBTable newTable() {
        TrinoTable table = new TrinoTable();
        table.setDbName(this.dbName());
        table.setSchema(this.schema());
        return table;
    }

    @Override
    public DBView newView() {
        TrinoView view = new TrinoView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public void editDB() {
        ShellTrinoViewFactory.updateSchema(this.value(), this.parent());
    }

    @Override
    public String dataScope() {
        // 数据工作流使用 catalog/schema 作用域，客户端按 / 拆分 catalog 与 schema
        return this.dbName() + "/" + this.schema();
    }

    @Override
    protected void dump() {
        // 有 schema 层级，整库转储在 schema 节点按当前 schema 进行
        ShellTrinoViewFactory.dumpData(this.client(), this.dataScope(), null, 1);
    }

    @Override
    protected void runSqlFile() {
        ShellTrinoViewFactory.runSqlFile(this.client(), this.dataScope());
    }

    @Override
    protected void transportData() {
        ShellTrinoViewFactory.transportData(this.connect(), this.dataScope());
    }
}
