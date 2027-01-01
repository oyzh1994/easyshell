package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBDatabase;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRecordFilter;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSchema;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.ShellCockroachDBTreeView;
import cn.oyzh.easyshell.trees.cockroachdb.database.ShellCockroachDBDatabaseTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.schema.ShellCockroachDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.table.ShellCockroachDBTableTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.view.ShellCockroachDBViewTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * CockroachDB 真库记录页适配器：通过真实树节点构造表/视图 target。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBRecordDriver implements RecordDriver {

    private final ShellCockroachDBClient client;

    private final String database;

    private final String schema;

    private final DbDriver db;

    private ShellCockroachDBTreeView treeView;

    private ShellCockroachDBSchemaTreeItem schemaItem;

    public CockroachDBRecordDriver(ShellCockroachDBClient client, String database, String schema) {
        this.client = client;
        this.database = database;
        this.schema = schema;
        this.db = new CockroachDBLiveDbDriver(client, database, schema);
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "cockroachdb-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellCockroachDBTreeView();
            treeView.setClient(client);
            CockroachDBDatabase databaseObject = new CockroachDBDatabase();
            databaseObject.setName(database);
            ShellCockroachDBDatabaseTreeItem databaseItem =
                    new ShellCockroachDBDatabaseTreeItem(databaseObject, treeView);
            treeView.root().addChild(databaseItem);
            CockroachDBSchema schemaObject = new CockroachDBSchema();
            schemaObject.setDbName(database);
            schemaObject.setName(schema);
            schemaItem = new ShellCockroachDBSchemaTreeItem(schemaObject, treeView);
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
            ShellDBTablesTreeItem<ShellCockroachDBClient> tables =
                    new ShellDBTablesTreeItem<>(treeView);
            schemaItem.addChild(tables);
            CockroachDBTable table = new CockroachDBTable();
            table.setDbName(database);
            table.setSchema(schema);
            table.setName(tableName);
            ShellCockroachDBTableTreeItem item = new ShellCockroachDBTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellCockroachDBClient> views =
                    new ShellDBViewsTreeItem<>(treeView);
            schemaItem.addChild(views);
            CockroachDBView view = client.<CockroachDBView>selectViewsSimple(database, schema).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("CockroachDB 视图不存在: " + viewName));
            ShellCockroachDBViewTreeItem item = new ShellCockroachDBViewTreeItem(view, treeView);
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
        CockroachDBRecordFilter filter = new CockroachDBRecordFilter();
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
    public boolean supportsGeneratedColumn() {
        return true;
    }

    @Override
    public String timestampType() {
        return "TIMESTAMP";
    }

    @Override
    public String generatedColumnDdl(String name, String type, String expression) {
        return name + " " + type + " GENERATED ALWAYS AS (" + expression + ") STORED";
    }

    @Override
    public boolean supportsUpdatableView() {
        // CockroachDB 视图不可直接 DML，简单单表投影视图通过基表更新映射支持增改删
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
        // CockroachDB 不支持触发器
        return false;
    }
}
