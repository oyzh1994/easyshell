package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseDatabase;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecordFilter;
import cn.oyzh.easyshell.kingbase.object.KingbaseSchema;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.kingbase.object.KingbaseView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.database.ShellKingbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.kingbase.schema.ShellKingbaseSchemaTreeItem;
import cn.oyzh.easyshell.trees.kingbase.table.ShellKingbaseTableTreeItem;
import cn.oyzh.easyshell.trees.kingbase.view.ShellKingbaseViewTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * Kingbase 真库记录页适配器：通过真实树节点构造表/视图 target。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class KingbaseRecordDriver implements RecordDriver {

    private final ShellKingbaseClient client;
    private final String database;
    private final String schema;
    private final DbDriver db;
    private ShellKingbaseTreeView treeView;
    private ShellKingbaseSchemaTreeItem schemaItem;

    public KingbaseRecordDriver(ShellKingbaseClient client, String database, String schema) {
        this.client = client;
        this.database = database;
        this.schema = schema;
        this.db = new KingbaseLiveDbDriver(client, database, schema);
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "kingbase-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellKingbaseTreeView();
            treeView.setClient(client);
            KingbaseDatabase databaseObject = new KingbaseDatabase();
            databaseObject.setName(database);
            ShellKingbaseDatabaseTreeItem databaseItem =
                    new ShellKingbaseDatabaseTreeItem(databaseObject, treeView);
            treeView.root().addChild(databaseItem);
            KingbaseSchema schemaObject = new KingbaseSchema();
            schemaObject.setDbName(database);
            schemaObject.setName(schema);
            schemaItem = new ShellKingbaseSchemaTreeItem(schemaObject, treeView);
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
            ShellDBTablesTreeItem<ShellKingbaseClient> tables =
                    new ShellDBTablesTreeItem<>(treeView);
            schemaItem.addChild(tables);
            KingbaseTable table = new KingbaseTable();
            table.setDbName(database);
            table.setSchema(schema);
            table.setName(tableName);
            ShellKingbaseTableTreeItem item = new ShellKingbaseTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellKingbaseClient> views =
                    new ShellDBViewsTreeItem<>(treeView);
            schemaItem.addChild(views);
            KingbaseView view = client.<KingbaseView>selectViewsSimple(database, schema).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("Kingbase 视图不存在: " + viewName));
            ShellKingbaseViewTreeItem item = new ShellKingbaseViewTreeItem(view, treeView);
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
        KingbaseRecordFilter filter = new KingbaseRecordFilter();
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
        // 当前社区 KingbaseES V9 镜像仅提供 sqlserver 兼容模式，不支持生成列语法。
        return false;
    }

    @Override
    public String timestampType() {
        // sqlserver 兼容模式下 TIMESTAMP 是 rowversion 类型，普通日期时间列使用 DATETIME。
        return "DATETIME";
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
