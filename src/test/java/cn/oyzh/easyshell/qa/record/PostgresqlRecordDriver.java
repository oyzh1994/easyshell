package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordFilter;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.postgresql.object.PostgresqlView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.table.ShellPostgresqlTableTreeItem;
import cn.oyzh.easyshell.trees.postgresql.view.ShellPostgresqlViewTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * PostgreSQL 真库记录页适配器：通过真实树节点构造表/视图 target。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class PostgresqlRecordDriver implements RecordDriver {

    private final ShellPostgresqlClient client;
    private final String database;
    private final String schema;
    private final DbDriver db;
    private ShellPostgresqlTreeView treeView;
    private ShellPostgresqlSchemaTreeItem schemaItem;

    public PostgresqlRecordDriver(ShellPostgresqlClient client, String database, String schema) {
        this.client = client;
        this.database = database;
        this.schema = schema;
        this.db = new PostgresqlLiveDbDriver(client, database, schema);
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "postgresql-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellPostgresqlTreeView();
            treeView.setClient(client);
            PostgresqlDatabase databaseObject = new PostgresqlDatabase();
            databaseObject.setName(database);
            ShellPostgresqlDatabaseTreeItem databaseItem =
                    new ShellPostgresqlDatabaseTreeItem(databaseObject, treeView);
            treeView.root().addChild(databaseItem);
            PostgresqlSchema schemaObject = new PostgresqlSchema();
            schemaObject.setDbName(database);
            schemaObject.setName(schema);
            schemaItem = new ShellPostgresqlSchemaTreeItem(schemaObject, treeView);
            databaseItem.addChild(schemaItem);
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
            ShellDBTablesTreeItem<ShellPostgresqlClient> tables =
                    new ShellDBTablesTreeItem<>(treeView);
            schemaItem.addChild(tables);
            PostgresqlTable table = new PostgresqlTable();
            table.setDbName(database);
            table.setSchema(schema);
            table.setName(tableName);
            ShellPostgresqlTableTreeItem item = new ShellPostgresqlTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellPostgresqlClient> views =
                    new ShellDBViewsTreeItem<>(treeView);
            schemaItem.addChild(views);
            PostgresqlView view = client.<PostgresqlView>selectViewsSimple(database, schema).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("PostgreSQL 视图不存在: " + viewName));
            ShellPostgresqlViewTreeItem item = new ShellPostgresqlViewTreeItem(view, treeView);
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
        return this.schema + ".\"" + name + "\"";
    }

    @Override
    public DBRecordFilter newFilter(DBColumn column, DBCondition condition, Object value) {
        PostgresqlRecordFilter filter = new PostgresqlRecordFilter();
        filter.setColumn(column);
        filter.setCondition(condition);
        filter.setValue(value);
        filter.setEnabled(true);
        filter.setJoinSymbol("AND");
        return filter;
    }

    @Override
    public String autoIncrementColumnDdl() {
        return "\"ID\" SERIAL PRIMARY KEY";
    }

    @Override
    public String generatedColumnDdl(String name, String type, String expression) {
        return name + " " + type + " GENERATED ALWAYS AS (" + expression + ") STORED";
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

    @Override
    public boolean supportsSqlTrigger() {
        return true;
    }
}
