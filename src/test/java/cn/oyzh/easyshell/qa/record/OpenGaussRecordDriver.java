package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.opengauss.object.OpenGaussDatabase;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordFilter;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSchema;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.database.ShellOpenGaussDatabaseTreeItem;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;
import cn.oyzh.easyshell.trees.opengauss.table.ShellOpenGaussTableTreeItem;
import cn.oyzh.easyshell.trees.opengauss.view.ShellOpenGaussViewTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * openGauss 真库记录页适配器：通过真实树节点构造表/视图 target。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussRecordDriver implements RecordDriver {

    private final ShellOpenGaussClient client;
    private final String database;
    private final String schema;
    private final DbDriver db;
    private ShellOpenGaussTreeView treeView;
    private ShellOpenGaussSchemaTreeItem schemaItem;

    public OpenGaussRecordDriver(ShellOpenGaussClient client, String database, String schema) {
        this.client = client;
        this.database = database;
        this.schema = schema;
        this.db = new OpenGaussLiveDbDriver(client, database, schema);
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "opengauss-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellOpenGaussTreeView();
            treeView.setClient(client);
            OpenGaussDatabase databaseObject = new OpenGaussDatabase();
            databaseObject.setName(database);
            ShellOpenGaussDatabaseTreeItem databaseItem =
                    new ShellOpenGaussDatabaseTreeItem(databaseObject, treeView);
            treeView.root().addChild(databaseItem);
            OpenGaussSchema schemaObject = new OpenGaussSchema();
            schemaObject.setDbName(database);
            schemaObject.setName(schema);
            schemaItem = new ShellOpenGaussSchemaTreeItem(schemaObject, treeView);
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
            ShellDBTablesTreeItem<ShellOpenGaussClient> tables =
                    new ShellDBTablesTreeItem<>(treeView);
            schemaItem.addChild(tables);
            OpenGaussTable table = new OpenGaussTable();
            table.setDbName(database);
            table.setSchema(schema);
            table.setName(tableName);
            ShellOpenGaussTableTreeItem item = new ShellOpenGaussTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellOpenGaussClient> views =
                    new ShellDBViewsTreeItem<>(treeView);
            schemaItem.addChild(views);
            OpenGaussView view = client.<OpenGaussView>selectViewsSimple(database, schema).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("openGauss 视图不存在: " + viewName));
            ShellOpenGaussViewTreeItem item = new ShellOpenGaussViewTreeItem(view, treeView);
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
        OpenGaussRecordFilter filter = new OpenGaussRecordFilter();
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

    @Override
    public String triggerExecuteKeyword() {
        return "EXECUTE PROCEDURE";
    }
}
