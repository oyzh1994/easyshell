package cn.oyzh.easyshell.data.access.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.AccessSqlUtil;
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;
import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.generator.view.AccessViewCreateSqlGenerator;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessTable;
import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.data.access.ShellAccessDataSqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Access 数据转储处理器。
 * <p>
 * 按外键依赖顺序输出表结构与记录，随后输出普通索引与视图。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessDataDumpHandler extends DBDataDumpHandler {

    private final ShellAccessClient client;

    /**
     * 构造 ShellAccessDataDumpHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称（Access 忽略）
     */
    public ShellAccessDataDumpHandler(ShellAccessClient client, String dbName) {
        super(DBDialect.ACCESS);
        this.dbName = dbName;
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
                    throw new IllegalArgumentException("Unsupported Access dump type: " + this.dumpType);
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
        for (AccessTable table : this.client.<AccessTable>selectTables(
                this.client.tableParam(null, null, null, false))) {
            tableNames.add(table.getName());
        }
        List<String> ordered = ShellAccessDataSqlUtil.sortByForeignKey(this.client, tableNames);
        // 输出 DROP 语句使转储文件可重复运行在已有同名对象的库上：
        // 先删视图（否则表被视图引用无法删除），再按外键依赖逆序删表（先删子表）。
        for (AccessView view : this.client.<AccessView>selectViewsSimple(null, null)) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP VIEW IF EXISTS " + AccessDdlUtil.quote(view.getName()) + ";");
        }
        for (int index = ordered.size() - 1; index >= 0; index--) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP TABLE IF EXISTS " + AccessDdlUtil.quote(ordered.get(index)) + ";");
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
        for (AccessView view : this.client.<AccessView>selectViewsSimple(null, null)) {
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
        AccessTable table = this.client.selectTable(this.client.tableParam(null, null, tableName, false));
        if (table == null) {
            throw new IllegalArgumentException("Access table does not exist: " + tableName);
        }
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        List<String> dependentViews = List.of();
        if (writeDependencies) {
            dependentViews = this.client.dependentViewNames(tableName);
            // 单表转储：目标库可能已存在同名表，先删除依赖该表的视图（否则表被视图引用无法删除），
            // 再删除同名表；按依赖层级自顶向下输出 DROP VIEW
            for (int index = dependentViews.size() - 1; index >= 0; index--) {
                this.fileWriter.writeLine("DROP VIEW IF EXISTS "
                        + AccessDdlUtil.quote(dependentViews.get(index)) + ";");
            }
            this.fileWriter.writeLine("DROP TABLE IF EXISTS " + AccessDdlUtil.quote(tableName) + ";");
        }
        this.fileWriter.writeLine(AccessSqlUtil.normalizeStatement(
                ShellAccessDataSqlUtil.tableCreateSql(this.client, tableName) + ";"));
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
        for (String definition : ShellAccessDataSqlUtil.plainIndexDefinitions(this.client, tableName)) {
            this.checkInterrupt();
            this.fileWriter.writeLine(AccessSqlUtil.normalizeStatement(definition + ";"));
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
        AccessView view = this.client.selectView(this.client.viewParam(null, null, viewName));
        if (view == null) {
            return;
        }
        String sql = null;
        if (StringUtil.isNotBlank(view.getDefinition())) {
            sql = AccessViewCreateSqlGenerator.createView(view.getName(), view.getDefinition());
        } else if (StringUtil.isNotBlank(view.getCreateDefinition())) {
            sql = view.getCreateDefinition();
        }
        if (StringUtil.isBlank(sql)) {
            return;
        }
        this.fileWriter.writeLine(AccessSqlUtil.normalizeStatement(sql));
        this.processedIncr();
    }

    /**
     * 输出记录
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        List<AccessColumn> columns = this.client.<AccessColumn>selectColumns(
                new DBColumnSelectParam(null, null, tableName)).stream()
                .filter(column -> !column.isGenerated())
                .toList();
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records = ShellAccessDataSqlUtil.selectRecordValues(
                    this.client, tableName, columns, offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                this.fileWriter.writeLine(AccessSqlUtil.normalizeStatement(
                        ShellAccessDataSqlUtil.toInsertSql(tableName, columns, record)));
                this.processedIncr();
            }
            offset += records.size();
            if (records.size() < this.queryLimit) {
                break;
            }
        }
    }

    @Override
    protected void writeHeader() throws java.io.IOException {
        this.fileWriter.writeLine("-- Microsoft Access dump");
    }

    @Override
    protected void writeTail() throws java.io.IOException {
        this.fileWriter.writeLine("-- Dump finished");
    }
}
