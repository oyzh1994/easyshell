package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
import cn.oyzh.easyshell.tdsql.object.TdsqlDatabase;
import cn.oyzh.easyshell.tdsql.object.TdsqlRecordFilter;
import cn.oyzh.easyshell.tdsql.object.TdsqlTable;
import cn.oyzh.easyshell.tdsql.object.TdsqlView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.tdsql.ShellTdsqlTreeView;
import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.tdsql.table.ShellTdsqlTableTreeItem;
import cn.oyzh.easyshell.trees.tdsql.view.ShellTdsqlViewTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * TDSQL 真库记录页适配器：真实连接 + 真实树节点 target。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class TdsqlRecordDriver implements RecordDriver {

    private final ShellTdsqlClient client;
    private final String database;
    private final DbDriver db;
    private ShellTdsqlTreeView treeView;
    private ShellTdsqlDatabaseTreeItem databaseItem;

    public TdsqlRecordDriver(ShellTdsqlClient client, String database) {
        this.client = client;
        this.database = database;
        this.db = new SimpleLiveDbDriver("tdsql-live", DBDialect.TDSQL, client, database, null, "\"");
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "tdsql-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellTdsqlTreeView();
            treeView.setClient(client);
            TdsqlDatabase databaseObject = new TdsqlDatabase();
            databaseObject.setName(database);
            databaseItem = new ShellTdsqlDatabaseTreeItem(databaseObject, treeView);
            treeView.root().addChild(databaseItem);
            return null;
        });
    }

    @Override
    public void createTable(String tableName, String columnsDef) {
        this.exec("CREATE TABLE " + this.qualified(tableName) + " (" + columnsDef + ")");
    }

    @Override
    public void createView(String viewName, String selectSql) {
        this.exec("CREATE VIEW " + this.qualified(viewName) + " AS " + selectSql);
    }

    @Override
    public void dropTable(String tableName) {
        this.exec("DROP TABLE IF EXISTS " + this.qualified(tableName));
    }

    @Override
    public void dropView(String viewName) {
        this.exec("DROP VIEW IF EXISTS " + this.qualified(viewName));
    }

    @Override
    public ShellRecordTarget tableTarget(String tableName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBTablesTreeItem<ShellTdsqlClient> tables = new ShellDBTablesTreeItem<>(treeView);
            databaseItem.addChild(tables);
            TdsqlTable table = new TdsqlTable();
            table.setDbName(database);
            table.setName(tableName);
            ShellTdsqlTableTreeItem item = new ShellTdsqlTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellTdsqlClient> views = new ShellDBViewsTreeItem<>(treeView);
            databaseItem.addChild(views);
            TdsqlView view = client.<TdsqlView>selectViewsSimple(database, null).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("TDSQL 视图不存在: " + viewName));
            ShellTdsqlViewTreeItem item = new ShellTdsqlViewTreeItem(view, treeView);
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
        this.db.execute(sql);
    }

    @Override
    public String qualified(String name) {
        return "`" + this.database + "`.`" + name + "`";
    }

    @Override
    public DBRecordFilter newFilter(DBColumn column, DBCondition condition, Object value) {
        TdsqlRecordFilter filter = new TdsqlRecordFilter();
        filter.setColumn(column);
        filter.setCondition(condition);
        filter.setValue(value);
        filter.setEnabled(true);
        filter.setJoinSymbol("AND");
        return filter;
    }

    @Override
    public String autoIncrementColumnDdl() {
        return "\"ID\" INT AUTO_INCREMENT PRIMARY KEY";
    }

    @Override
    public String generatedColumnDdl(String name, String type, String expression) {
        return name + " " + type + " GENERATED ALWAYS AS (" + expression + ") STORED";
    }

    /**
     * TDSQL 简单单表视图原生可更新，矩阵要求按可编辑视图验证写入。
     *
     * @return 支持返回 true
     */
    @Override
    public boolean supportsUpdatableView() {
        return true;
    }
}
