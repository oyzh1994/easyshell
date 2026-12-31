package cn.oyzh.easyshell.data.cratedb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.CrateDBSqlUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.generator.view.CrateDBViewCreateSqlGenerator;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.data.cratedb.ShellCrateDBDataSqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CrateDB 数据转储处理器。
 * <p>
 * 按外键依赖顺序输出表结构与记录，随后输出普通索引与视图。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBDataDumpHandler extends DBDataDumpHandler {

    private final ShellCrateDBClient client;

    private final String schema;

    /**
     * 构造 ShellCrateDBDataDumpHandler 实例
     *
     * @param client 客户端
     * @param dbName 模式作用域（为空时使用 doc）
     */
    public ShellCrateDBDataDumpHandler(ShellCrateDBClient client, String dbName) {
        super(DBDialect.CRATEDB);
        this.dbName = dbName;
        this.schema = StringUtil.isBlank(dbName) ? "doc" : dbName;
        this.client = client;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Dump Starting");
        try {
            this.writeHeader();
            try {
                if (this.dumpType == 1) {
                    this.dumpDatabase();
                } else if (this.dumpType == 2) {
                    this.dumpTable(this.tableName);
                } else {
                    throw new IllegalArgumentException("Unsupported CrateDB dump type: " + this.dumpType);
                }
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        } finally {
            try {
                this.writeTail();
            } finally {
                this.fileWriter.close();
                this.message("Dump Finished");
                this.message("Dump File To -> " + this.dumpFile.getPath());
            }
        }
    }

    /**
     * 输出数据库
     *
     * @throws Exception 异常
     */
    private void dumpDatabase() throws Exception {
        List<String> tableNames = new ArrayList<>();
        for (CrateDBTable table : this.client.<CrateDBTable>selectTables(
                this.client.tableParam(null, this.schema, null, false))) {
            tableNames.add(table.getName());
        }
        List<String> ordered = ShellCrateDBDataSqlUtil.sortByForeignKey(this.client, this.schema, tableNames);
        // 输出 DROP 语句使转储文件可重复运行在已有同名对象的库上：
        // 先删视图（否则表被视图引用无法删除），再按外键依赖逆序删表（先删子表）。
        for (CrateDBView view : this.client.<CrateDBView>selectViewsSimple(null, this.schema)) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP VIEW IF EXISTS "
                    + CrateDBDdlUtil.qualified(this.schema, view.getName()) + ";");
        }
        for (int index = ordered.size() - 1; index >= 0; index--) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP TABLE IF EXISTS "
                    + CrateDBDdlUtil.qualified(this.schema, ordered.get(index)) + ";");
        }
        for (String tableName : ordered) {
            this.checkInterrupt();
            try {
                this.dumpTable(tableName, false);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (String tableName : ordered) {
            this.checkInterrupt();
            try {
                this.dumpTableIndexes(tableName);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (CrateDBView view : this.client.<CrateDBView>selectViewsSimple(null, this.schema)) {
            this.checkInterrupt();
            try {
                this.dumpView(view.getName());
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 输出表
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpTable(String tableName) throws Exception {
        this.dumpTable(tableName, true);
    }

    /**
     * 输出表
     *
     * @param tableName         表名称
     * @param writeDependencies 是否写入表依赖对象
     * @throws Exception 异常
     */
    private void dumpTable(String tableName, boolean writeDependencies) throws Exception {
        CrateDBTable table = this.client.selectTable(this.client.tableParam(null, this.schema, tableName, false));
        if (table == null) {
            throw new IllegalArgumentException("CrateDB table does not exist: " + tableName);
        }
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        List<String> dependentViews = List.of();
        if (writeDependencies) {
            dependentViews = this.client.dependentViewNames(this.schema, tableName);
            // 单表转储：目标库可能已存在同名表，先删除依赖该表的视图（否则表被视图引用无法删除），
            // 再删除同名表；按依赖层级自顶向下输出 DROP VIEW
            for (int index = dependentViews.size() - 1; index >= 0; index--) {
                this.fileWriter.writeLine("DROP VIEW IF EXISTS "
                        + CrateDBDdlUtil.qualified(this.schema, dependentViews.get(index)) + ";");
            }
            this.fileWriter.writeLine("DROP TABLE IF EXISTS "
                    + CrateDBDdlUtil.qualified(this.schema, tableName) + ";");
        }
        this.fileWriter.writeLine(CrateDBSqlUtil.normalizeStatement(
                ShellCrateDBDataSqlUtil.tableCreateSql(this.client, this.schema, tableName)));
        this.processedIncr();
        if (this.isDumpRecord()) {
            this.dumpRecords(tableName);
        }
        if (writeDependencies) {
            this.dumpTableIndexes(tableName);
            // 表结构与数据恢复后按依赖层级自底向上重建被摘除的视图
            for (String viewName : dependentViews) {
                this.checkInterrupt();
                this.dumpView(viewName);
            }
        }
    }

    /**
     * 输出表普通索引
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpTableIndexes(String tableName) throws Exception {
        for (String definition : ShellCrateDBDataSqlUtil.plainIndexDefinitions(this.client, this.schema, tableName)) {
            this.checkInterrupt();
            this.fileWriter.writeLine(CrateDBSqlUtil.normalizeStatement(definition + ";"));
            this.processedIncr();
        }
    }

    /**
     * 输出视图
     *
     * @param viewName 视图名称
     * @throws Exception 异常
     */
    private void dumpView(String viewName) throws Exception {
        CrateDBView view = this.client.selectView(this.client.viewParam(null, this.schema, viewName));
        if (view == null) {
            return;
        }
        String sql = null;
        if (StringUtil.isNotBlank(view.getDefinition())) {
            String definition = CrateDBSqlUtil.qualifyRelations(view.getDefinition(), this.schema);
            sql = CrateDBViewCreateSqlGenerator.createView(this.schema, view.getName(), definition);
        } else if (StringUtil.isNotBlank(view.getCreateDefinition())) {
            sql = CrateDBSqlUtil.qualifyRelations(view.getCreateDefinition(), this.schema);
        }
        if (StringUtil.isBlank(sql)) {
            return;
        }
        this.fileWriter.writeLine(CrateDBSqlUtil.normalizeStatement(sql));
        this.processedIncr();
    }

    /**
     * 输出记录
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        List<CrateDBColumn> columns = this.client.<CrateDBColumn>selectColumns(
                new DBColumnSelectParam(null, this.schema, tableName)).stream()
                .filter(column -> !column.isGenerated())
                .toList();
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records = ShellCrateDBDataSqlUtil.selectRecordValues(
                    this.client, this.schema, tableName, columns, offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                this.fileWriter.writeLine(CrateDBSqlUtil.normalizeStatement(
                        ShellCrateDBDataSqlUtil.toInsertSql(this.schema, tableName, columns, record)));
                this.processedIncr();
            }
            offset += records.size();
            if (records.size() < this.queryLimit) {
                break;
            }
        }
        for (String sql : ShellCrateDBDataSqlUtil.autoIncrementSequenceSyncSqls(tableName, columns)) {
            this.fileWriter.writeLine(CrateDBSqlUtil.normalizeStatement(sql));
        }
    }

    @Override
    protected void writeHeader() throws IOException {
        this.fileWriter.writeLine("-- CrateDB dump");
    }

    @Override
    protected void writeTail() throws IOException {
        this.fileWriter.writeLine("-- Dump finished");
    }
}
