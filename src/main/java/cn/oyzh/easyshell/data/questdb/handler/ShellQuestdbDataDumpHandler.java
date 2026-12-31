package cn.oyzh.easyshell.data.questdb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.QuestdbSqlUtil;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.generator.view.QuestdbViewCreateSqlGenerator;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.data.questdb.ShellQuestdbDataSqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * QuestDB 数据转储处理器。
 * <p>
 * 按外键依赖顺序输出表结构与记录，随后输出普通索引与视图。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbDataDumpHandler extends DBDataDumpHandler {

    private final ShellQuestdbClient client;

    /**
     * 构造 ShellQuestdbDataDumpHandler 实例
     *
     * @param client 客户端
     * @param dbName 数据库名称（QuestDB 忽略）
     */
    public ShellQuestdbDataDumpHandler(ShellQuestdbClient client, String dbName) {
        super(DBDialect.QUESTDB);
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
                    throw new IllegalArgumentException("Unsupported QuestDB dump type: " + this.dumpType);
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
        for (QuestdbTable table : this.client.<QuestdbTable>selectTables(
                this.client.tableParam(null, null, null, false))) {
            tableNames.add(table.getName());
        }
        List<String> ordered = ShellQuestdbDataSqlUtil.sortByForeignKey(this.client, tableNames);
        // 输出 DROP 语句使转储文件可重复运行在已有同名对象的库上：
        // 先删视图（否则表被视图引用无法删除），再按外键依赖逆序删表（先删子表）。
        for (QuestdbView view : this.client.<QuestdbView>selectViewsSimple(null, null)) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP VIEW IF EXISTS " + QuestdbDdlUtil.quote(view.getName()) + ";");
        }
        for (int index = ordered.size() - 1; index >= 0; index--) {
            this.checkInterrupt();
            this.fileWriter.writeLine("DROP TABLE IF EXISTS " + QuestdbDdlUtil.quote(ordered.get(index)) + ";");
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
        for (QuestdbView view : this.client.<QuestdbView>selectViewsSimple(null, null)) {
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
        QuestdbTable table = this.client.selectTable(this.client.tableParam(null, null, tableName, false));
        if (table == null) {
            throw new IllegalArgumentException("QuestDB table does not exist: " + tableName);
        }
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        List<String> dependentViews = List.of();
        if (writeDependencies) {
            dependentViews = this.client.dependentViewNames(tableName);
            // 单表转储：目标库可能已存在同名表，先删除依赖该表的视图（否则表被视图引用无法删除），
            // 再删除同名表；按依赖层级自顶向下输出 DROP VIEW
            for (int index = dependentViews.size() - 1; index >= 0; index--) {
                this.fileWriter.writeLine("DROP VIEW IF EXISTS "
                        + QuestdbDdlUtil.quote(dependentViews.get(index)) + ";");
            }
            this.fileWriter.writeLine("DROP TABLE IF EXISTS " + QuestdbDdlUtil.quote(tableName) + ";");
        }
        this.fileWriter.writeLine(QuestdbSqlUtil.normalizeStatement(
                ShellQuestdbDataSqlUtil.tableCreateSql(this.client, tableName) + ";"));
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
        for (String definition : ShellQuestdbDataSqlUtil.plainIndexDefinitions(this.client, tableName)) {
            this.checkInterrupt();
            this.fileWriter.writeLine(QuestdbSqlUtil.normalizeStatement(definition + ";"));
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
        QuestdbView view = this.client.selectView(this.client.viewParam(null, null, viewName));
        if (view == null) {
            return;
        }
        String sql = null;
        if (StringUtil.isNotBlank(view.getDefinition())) {
            sql = QuestdbViewCreateSqlGenerator.createView(view.getName(), view.getDefinition());
        } else if (StringUtil.isNotBlank(view.getCreateDefinition())) {
            sql = view.getCreateDefinition();
        }
        if (StringUtil.isBlank(sql)) {
            return;
        }
        this.fileWriter.writeLine(QuestdbSqlUtil.normalizeStatement(sql));
        this.processedIncr();
    }

    /**
     * 输出记录
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        List<QuestdbColumn> columns = this.client.<QuestdbColumn>selectColumns(
                new DBColumnSelectParam(null, null, tableName)).stream()
                .filter(column -> !column.isGenerated())
                .toList();
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records = ShellQuestdbDataSqlUtil.selectRecordValues(
                    this.client, tableName, columns, offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                this.fileWriter.writeLine(QuestdbSqlUtil.normalizeStatement(
                        ShellQuestdbDataSqlUtil.toInsertSql(tableName, columns, record)));
                this.processedIncr();
            }
            offset += records.size();
            if (records.size() < this.queryLimit) {
                break;
            }
        }
    }

    @Override
    protected void writeHeader() throws IOException {
        this.fileWriter.writeLine("-- QuestDB dump");
    }

    @Override
    protected void writeTail() throws IOException {
        this.fileWriter.writeLine("-- Dump finished");
    }
}
