package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.polardbx.object.PolardbxDatabase;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordFilter;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.polardbx.ShellPolardbxTreeView;
import cn.oyzh.easyshell.trees.polardbx.database.ShellPolardbxDatabaseTreeItem;
import cn.oyzh.easyshell.trees.polardbx.table.ShellPolardbxTableTreeItem;
import cn.oyzh.easyshell.trees.polardbx.view.ShellPolardbxViewTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

/**
 * PolarDB 真库记录页适配器：真实连接 + 真实树节点 target。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class PolardbxRecordDriver implements RecordDriver {

    private final ShellPolardbxClient client;
    private final String database;
    private final DbDriver db;
    private ShellPolardbxTreeView treeView;
    private ShellPolardbxDatabaseTreeItem databaseItem;

    public PolardbxRecordDriver(ShellPolardbxClient client, String database) {
        this.client = client;
        this.database = database;
        // PolarDB-X 不支持 SET GLOBAL sql_mode 且连接不固定，ANSI_QUOTES 无法生效；
        // 场景 SQL 中双引号包裹的标识符由执行器统一转换为反引号
        this.db = new SimpleLiveDbDriver("polardb-live", DBDialect.POLARDB, client, database, null, "\"",
                sql -> client.executeSql(database, null, toBacktickQuotes(sql)));
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "polardb-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellPolardbxTreeView();
            treeView.setClient(client);
            PolardbxDatabase databaseObject = new PolardbxDatabase();
            databaseObject.setName(database);
            databaseItem = new ShellPolardbxDatabaseTreeItem(databaseObject, treeView);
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
            ShellDBTablesTreeItem<ShellPolardbxClient> tables = new ShellDBTablesTreeItem<>(treeView);
            databaseItem.addChild(tables);
            PolardbxTable table = new PolardbxTable();
            table.setDbName(database);
            table.setName(tableName);
            ShellPolardbxTableTreeItem item = new ShellPolardbxTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellPolardbxClient> views = new ShellDBViewsTreeItem<>(treeView);
            databaseItem.addChild(views);
            PolardbxView view = client.<PolardbxView>selectViewsSimple(database, null).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("PolarDB 视图不存在: " + viewName));
            ShellPolardbxViewTreeItem item = new ShellPolardbxViewTreeItem(view, treeView);
            views.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public String scalar(String sql) {
        return RecordSql.scalar(this, toBacktickQuotes(sql));
    }

    @Override
    public long count(String sql) {
        return RecordSql.count(this, toBacktickQuotes(sql));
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
        PolardbxRecordFilter filter = new PolardbxRecordFilter();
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
     * PolarDB-X 的 information_schema.VIEWS 对简单视图也固定返回 IS_UPDATABLE=NO，
     * 客户端据此把视图标为只读，矩阵按只读视图断言并显式跳过视图写用例。
     *
     * @return 支持返回 true
     */
    @Override
    public boolean supportsUpdatableView() {
        return !this.client.isPolardbxServer();
    }

    /**
     * PolarDB-X 生成列表达式无法回读，矩阵显式 SKIP；标准 PolarDB MySQL 支持。
     *
     * @return 结果
     */
    @Override
    public boolean supportsGeneratedColumn() {
        return !this.client.isPolardbxServer();
    }

    /**
     * PolarDB-X 不支持外键与 CHECK 约束，矩阵显式 SKIP；标准 PolarDB MySQL 支持。
     *
     * @return 结果
     */
    /**
     * PolarDB-X 的 TIMESTAMP 隐式 NOT NULL DEFAULT CURRENT_TIMESTAMP，写 NULL 会被替换为当前时间；
     * 该单元格显式 SKIP，标准 PolarDB MySQL 支持。
     *
     * @return 结果
     */
    @Override
    public boolean supportsNullableTimestamp() {
        return !this.client.isPolardbxServer();
    }

    /**
     * 将场景 SQL 中的双引号标识符转为反引号。
     * <p>PolarDB-X 无法通过 SET GLOBAL/SESSION sql_mode 稳定开启 ANSI_QUOTES（GLOBAL 被忽略、连接不固定），
     * 且字符串字面量统一使用单引号，因此可直接将双引号替换为反引号。</p>
     *
     * @param sql 原始 SQL
     * @return 转换后的 SQL
     */
    private static String toBacktickQuotes(String sql) {
        if (sql == null) {
            return null;
        }
        return sql.replace('"', '`');
    }

    @Override
    public boolean supportsReferentialConstraints() {
        return !this.client.isPolardbxServer();
    }
}
