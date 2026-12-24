package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlRecordFilter;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.greatsql.object.GreatsqlView;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.greatsql.ShellGreatsqlTreeView;
import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.greatsql.table.ShellGreatsqlTableTreeItem;
import cn.oyzh.easyshell.trees.greatsql.view.ShellGreatsqlViewTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;

import java.util.ArrayList;
import java.util.List;

/**
 * GreatSQL 真库记录页适配器：真实连接 + 真实树节点 target。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class GreatsqlRecordDriver implements RecordDriver {

    private final ShellGreatsqlClient client;
    private final String database;
    private final DbDriver db;
    private ShellGreatsqlTreeView treeView;
    private ShellGreatsqlDatabaseTreeItem databaseItem;

    public GreatsqlRecordDriver(ShellGreatsqlClient client, String database) {
        this.client = client;
        this.database = database;
        this.db = new SimpleLiveDbDriver("greatsql-live", DBDialect.GREATSQL, client, database, null, "\"");
    }

    @Override
    public DbDriver db() {
        return this.db;
    }

    @Override
    public String id() {
        return "greatsql-live";
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            treeView = new ShellGreatsqlTreeView();
            treeView.setClient(client);
            GreatsqlDatabase databaseObject = new GreatsqlDatabase();
            databaseObject.setName(database);
            databaseItem = new ShellGreatsqlDatabaseTreeItem(databaseObject, treeView);
            treeView.root().addChild(databaseItem);
            return null;
        });
    }

    @Override
    public void createTable(String tableName, String columnsDef) {
        this.exec("CREATE TABLE " + this.qualified(tableName) + " (" + normalizeInlineReferences(columnsDef) + ")");
    }

    /**
     * 把列级 REFERENCES 改写为表级 FOREIGN KEY 约束。
     *
     * <p>GreatSQL 8.4 基于 MySQL 8.4，列级 REFERENCES 语法会被解析但直接忽略，外键不会生效；
     * 记录场景夹具使用标准列级写法表达外键意图，这里按 GreatSQL 支持的语法补齐表级约束。</p>
     *
     * @param columnsDef 列定义
     * @return 规范化后的建表列定义
     */
    private static String normalizeInlineReferences(String columnsDef) {
        List<String> columns = new ArrayList<>();
        List<String> foreignKeys = new ArrayList<>();
        for (String part : splitTopLevelCommas(columnsDef)) {
            String trimmed = part.trim();
            int refIndex = findReferences(trimmed);
            if (refIndex < 0) {
                columns.add(trimmed);
                continue;
            }
            String columnDef = trimmed.substring(0, refIndex).trim();
            String reference = trimmed.substring(refIndex + "REFERENCES".length()).trim();
            columns.add(columnDef);
            foreignKeys.add("FOREIGN KEY (" + firstToken(columnDef) + ") REFERENCES " + reference);
        }
        columns.addAll(foreignKeys);
        return String.join(", ", columns);
    }

    /**
     * 按顶层逗号拆分列定义。
     *
     * @param text 文本
     * @return 拆分结果
     */
    private static List<String> splitTopLevelCommas(String text) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quote != 0) {
                current.append(c);
                if (c == '\\' && i + 1 < text.length()) {
                    current.append(text.charAt(++i));
                } else if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '\'' || c == '"' || c == '`') {
                quote = c;
                current.append(c);
            } else if (c == '(') {
                depth++;
                current.append(c);
            } else if (c == ')') {
                depth--;
                current.append(c);
            } else if (c == ',' && depth == 0) {
                parts.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        parts.add(current.toString());
        return parts;
    }

    /**
     * 查找顶层列定义中的 REFERENCES 关键字位置。
     *
     * @param part 列定义
     * @return 位置，未找到返回 -1
     */
    private static int findReferences(String part) {
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < part.length(); i++) {
            char c = part.charAt(i);
            if (quote != 0) {
                if (c == '\\' && i + 1 < part.length()) {
                    i++;
                } else if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '\'' || c == '"' || c == '`') {
                quote = c;
                continue;
            }
            if (c == '(') {
                depth++;
                continue;
            }
            if (c == ')') {
                depth--;
                continue;
            }
            if (depth == 0 && part.regionMatches(true, i, "REFERENCES", 0, "REFERENCES".length())) {
                boolean startOk = i == 0 || Character.isWhitespace(part.charAt(i - 1));
                int end = i + "REFERENCES".length();
                boolean endOk = end >= part.length() || Character.isWhitespace(part.charAt(end));
                if (startOk && endOk) {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * 取列定义中的第一个词（列名）。
     *
     * @param columnDef 列定义
     * @return 列名
     */
    private static String firstToken(String columnDef) {
        int i = 0;
        while (i < columnDef.length() && !Character.isWhitespace(columnDef.charAt(i))) {
            i++;
        }
        return columnDef.substring(0, i);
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
            ShellDBTablesTreeItem<ShellGreatsqlClient> tables = new ShellDBTablesTreeItem<>(treeView);
            databaseItem.addChild(tables);
            GreatsqlTable table = new GreatsqlTable();
            table.setDbName(database);
            table.setName(tableName);
            ShellGreatsqlTableTreeItem item = new ShellGreatsqlTableTreeItem(table, treeView);
            tables.addChild(item);
            return RecordFx.toTarget(item);
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            ShellDBViewsTreeItem<ShellGreatsqlClient> views = new ShellDBViewsTreeItem<>(treeView);
            databaseItem.addChild(views);
            GreatsqlView view = client.<GreatsqlView>selectViewsSimple(database, null).stream()
                    .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("GreatSQL 视图不存在: " + viewName));
            ShellGreatsqlViewTreeItem item = new ShellGreatsqlViewTreeItem(view, treeView);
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
        GreatsqlRecordFilter filter = new GreatsqlRecordFilter();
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
     * GreatSQL 简单单表视图原生可更新，矩阵要求按可编辑视图验证写入。
     *
     * @return 支持返回 true
     */
    @Override
    public boolean supportsUpdatableView() {
        return true;
    }
}
