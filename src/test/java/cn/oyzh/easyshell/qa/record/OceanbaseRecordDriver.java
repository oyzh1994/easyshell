package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseDatabase;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecordFilter;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.ShellOceanbaseTreeView;
import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.table.ShellOceanbaseTableTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.view.ShellOceanbaseViewTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * OceanBase 真库记录页适配器：真实连接 + 真实树节点 target。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OceanbaseRecordDriver implements RecordDriver {

    private static final Pattern INLINE_FK = Pattern.compile(
            "\"([^\"]+)\"\\s+INT\\s+REFERENCES\\s+(\\S+?)\\s*\\((\\\"[^\"]+\\\")\\)(\\s+ON\\s+DELETE\\s+CASCADE)?");

    private final ShellOceanbaseClient client;
    private final String database;
    private final DbDriver db;
    private ShellOceanbaseTreeView treeView;
    private ShellOceanbaseDatabaseTreeItem databaseItem;

    public OceanbaseRecordDriver(ShellOceanbaseClient client, String database) {
        this.client = client;
        this.database = database;
        this.db = new SimpleLiveDbDriver("oceanbase-live", DBDialect.OCEANBASE, client, database, null, "\"");
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "oceanbase-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellOceanbaseTreeView();
            treeView.setClient(client);
            OceanbaseDatabase databaseObject = new OceanbaseDatabase();
            databaseObject.setName(database);
            databaseItem = new ShellOceanbaseDatabaseTreeItem(databaseObject, treeView);
            treeView.root().addChild(databaseItem);
            return null;
        });
    }

    @Override
    public void createTable(String tableName, String columnsDef) {
        this.exec("CREATE TABLE " + this.qualified(tableName) + " (" + rewriteForeignKeys(columnsDef) + ")");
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

    /**
     * OceanBase MySQL 模式忽略列内联 REFERENCES，改写为表级 FOREIGN KEY 约束；
     * 同时把标准双引号标识符改写为反引号，规避 4.3.5 用双引号建表后生成列写入报错的问题。
     *
     * @param sql 原始 SQL
     * @return 改写后的 SQL
     */
    private static String quoteSql(String sql) {
        return sql == null ? null : sql.replace('"', '`');
    }

    /**
     * 将列级 REFERENCES 改写为表级 FOREIGN KEY。
     *
     * @param columnsDef 列定义
     * @return 改写后的列定义
     */
    private static String rewriteForeignKeys(String columnsDef) {
        Matcher matcher = INLINE_FK.matcher(columnsDef);
        StringBuilder def = new StringBuilder();
        StringBuilder fks = new StringBuilder();
        int last = 0;
        while (matcher.find()) {
            def.append(columnsDef, last, matcher.start());
            def.append('"').append(matcher.group(1)).append("\" INT");
            fks.append(", FOREIGN KEY (\"").append(matcher.group(1)).append("\") REFERENCES ")
                    .append(matcher.group(2)).append('(').append(matcher.group(3)).append(')');
            if (matcher.group(4) != null) {
                fks.append(" ON DELETE CASCADE");
            }
            last = matcher.end();
        }
        def.append(columnsDef.substring(last)).append(fks);
        return def.toString();
    }

    @Override
    public ShellRecordTarget tableTarget(String tableName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBTablesTreeItem<ShellOceanbaseClient> tables = new ShellDBTablesTreeItem<>(treeView);
            databaseItem.addChild(tables);
            OceanbaseTable table = new OceanbaseTable();
            table.setDbName(database);
            table.setName(tableName);
            ShellOceanbaseTableTreeItem item = new ShellOceanbaseTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellOceanbaseClient> views = new ShellDBViewsTreeItem<>(treeView);
            databaseItem.addChild(views);
            OceanbaseView view = client.<OceanbaseView>selectViewsSimple(database, null).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("OceanBase 视图不存在: " + viewName));
            ShellOceanbaseViewTreeItem item = new ShellOceanbaseViewTreeItem(view, treeView);
            views.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public String scalar(String sql) {
        return RecordSql.scalar(this, quoteSql(sql));
    }

    @Override
    public long count(String sql) {
        return RecordSql.count(this, quoteSql(sql));
    }

    @Override
    public void exec(String sql) {
        this.db.execute(quoteSql(sql));
    }

    @Override
    public String qualified(String name) {
        return "`" + this.database + "`.`" + name + "`";
    }

    @Override
    public DBRecordFilter newFilter(DBColumn column, DBCondition condition, Object value) {
        OceanbaseRecordFilter filter = new OceanbaseRecordFilter();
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
     * OceanBase MySQL 模式单表视图原生可更新，矩阵要求按可编辑视图验证写入。
     *
     * @return 支持返回 true
     */
    @Override
    public boolean supportsUpdatableView() {
        return true;
    }
}
