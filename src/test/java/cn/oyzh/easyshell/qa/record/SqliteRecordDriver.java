package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecordFilter;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;

/**
 * SQLite 记录页测试适配器。
 *
 * <p>SQLite 无 schema 层：作用域是库（main），树链为 root → tables/views → item。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class SqliteRecordDriver implements RecordDriver {

    private final SqliteDriver db = new SqliteDriver();
    private ShellSqliteTreeView treeView;

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "sqlite";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellSqliteTreeView();
            treeView.setClient(db.client());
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
            ShellDBTablesTreeItem<ShellSqliteClient> tables =
                    new ShellDBTablesTreeItem<>(treeView);
            treeView.root().addChild(tables);
            SQLiteTable table = new SQLiteTable(tableName);
            ShellSqliteTableTreeItem item = new ShellSqliteTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellSqliteClient> views =
                    new ShellDBViewsTreeItem<>(treeView);
            treeView.root().addChild(views);
            SQLiteView view = new SQLiteView(viewName);
            ShellSqliteViewTreeItem item = new ShellSqliteViewTreeItem(view, treeView);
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
        return "\"" + name + "\"";
    }

    /**
     * SQLite 视图原生不支持直接写入，需 INSTEAD OF 触发器才可写，矩阵按只读视图验证。
     *
     * @return 固定返回 false
     */
    @Override
    public boolean supportsUpdatableView() {
        return false;
    }

    @Override
    public String autoIncrementColumnDdl() {
        return "\"ID\" INTEGER PRIMARY KEY AUTOINCREMENT";
    }

    @Override
    public String generatedColumnDdl(String name, String type, String expression) {
        return name + " " + type + " GENERATED ALWAYS AS (" + expression + ") STORED";
    }

    @Override
    public DBRecordFilter newFilter(DBColumn column, DBCondition condition, Object value) {
        SQLiteRecordFilter filter = new SQLiteRecordFilter();
        filter.setColumn(column);
        filter.setCondition(condition);
        filter.setValue(value);
        filter.setEnabled(true);
        filter.setJoinSymbol("AND");
        return filter;
    }

    @Override
    public boolean supportsSqlTrigger() {
        return true;
    }

    // SQLite 视图默认只读；特殊方言开关保持默认 false。
}
