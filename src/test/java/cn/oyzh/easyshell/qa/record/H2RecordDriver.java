package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.h2.object.H2RecordFilter;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewTreeItem;
import cn.oyzh.easyshell.h2.ShellH2Client;

/**
 * H2 记录页测试适配器。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class H2RecordDriver implements RecordDriver {

    private final H2Driver db = new H2Driver();
    private ShellH2TreeView treeView;
    private ShellH2SchemaTreeItem schemaItem;

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "h2";
    }

    /**
     * 确保真实库与树节点已初始化。
     */
    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellH2TreeView();
            treeView.setClient(db.client());
            H2Schema schema = db.client().schema(null, db.schema());
            schemaItem = new ShellH2SchemaTreeItem(schema, treeView);
            treeView.root().addChild(schemaItem);
            return null;
        });
    }

    @Override
    public void createTable(String tableName, String columnsDef) {
        db.execute("CREATE TABLE " + qualified(tableName) + " (" + columnsDef + ")");
    }

    @Override
    public void createView(String viewName, String selectSql) {
        db.execute("CREATE VIEW " + qualified(viewName) + " AS " + selectSql);
    }

    @Override
    public void dropTable(String tableName) {
        db.execute("DROP TABLE IF EXISTS " + qualified(tableName));
    }

    @Override
    public void dropView(String viewName) {
        db.execute("DROP VIEW IF EXISTS " + qualified(viewName));
    }

    @Override
    public ShellRecordTarget tableTarget(String tableName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBTablesTreeItem<ShellH2Client> tables =
                    new ShellDBTablesTreeItem<>(treeView);
            schemaItem.addChild(tables);
            H2Table table = new H2Table(tableName);
            ShellH2TableTreeItem item = new ShellH2TableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellH2Client> views =
                    new ShellDBViewsTreeItem<>(treeView);
            schemaItem.addChild(views);
            H2View view = db.client().selectView(db.client().viewParam(null, db.schema(), viewName));
            if (view == null) {
                throw new IllegalStateException("H2 视图不存在: " + viewName);
            }
            ShellH2ViewTreeItem item = new ShellH2ViewTreeItem(view, treeView);
            views.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public String scalar(String sql) {
        return RecordSql.scalar(this, sql);
    }

    @Override
    public long count(String sql) {
        return RecordSql.count(this, sql);
    }

    @Override
    public void exec(String sql) {
        db.execute(sql);
    }

    @Override
    public String qualified(String name) {
        return "\"" + db.schema() + "\".\"" + name + "\"";
    }

    @Override
    public String autoIncrementColumnDdl() {
        return "\"ID\" INT AUTO_INCREMENT PRIMARY KEY";
    }

    @Override
    public DBRecordFilter newFilter(DBColumn column, DBCondition condition, Object value) {
        H2RecordFilter filter = new H2RecordFilter();
        filter.setColumn(column);
        filter.setCondition(condition);
        filter.setValue(value);
        filter.setEnabled(true);
        filter.setJoinSymbol("AND");
        return filter;
    }

    @Override
    public boolean supportsUpdatableView() {
        return true;
    }

    @Override
    public boolean supportsUuidLiteral() {
        return true;
    }

    @Override
    public boolean supportsJsonLiteral() {
        return true;
    }
}
