package cn.oyzh.easyshell.data.hsqldb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumnDefinitionParser;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.generator.record.HsqldbRecordSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbIndex;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBProcedureSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;

/**
 * Hsqldb 数据转储处理器。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class ShellHsqldbDataDumpHandler extends DBDataDumpHandler {

    private final ShellHsqldbClient client;

    private final List<String> foreignKeyScripts = new ArrayList<>();

    /**
     * 构造HsqldbDataDumpHandler实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellHsqldbDataDumpHandler(ShellHsqldbClient client, String dbName) {
        super(DBDialect.HSQLDB);
        this.dbName = dbName;
        this.client = client;
        this.schema = client.schemaName(dbName);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Dump Starting");
        this.foreignKeyScripts.clear();
        try {
            this.writeHeader();
            try {
                if (this.dumpType == 1) {
                    this.dumpDatabase();
                } else if (this.dumpType == 2) {
                    this.dumpTable(this.tableName);
                } else {
                    throw new IllegalArgumentException("Unsupported Hsqldb dump type: " + this.dumpType);
                }
                this.writeForeignKeyScripts();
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
        this.fileWriter.writeLine("CREATE SCHEMA IF NOT EXISTS "
                + HsqldbGeneratorUtil.quote(this.schema) + ";");
        // 序列先于表写出：表字段默认值可能引用序列
        this.dumpSequences();
        for (HsqldbTable table : this.client.<HsqldbTable>selectTablesSimple(null, this.schema)) {
            this.checkInterrupt();
            try {
                this.dumpTable(table.getName(), false);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (HsqldbIndex index : this.client.selectIndexes(this.client.indexesParam(null, this.schema, null))) {
            if (StringUtil.isBlank(index.getDefinition())) {
                continue;
            }
            this.checkInterrupt();
            try {
                this.writeSql(index.getDefinition());
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        // 例程在表之后、视图/触发器之前写出：SQL/PSM 函数体可能读取表，视图又可能引用函数
        this.dumpFunctions();
        this.dumpProcedures();
        for (HsqldbView view : this.client.<HsqldbView>selectViewsSimple(null, this.schema)) {
            this.checkInterrupt();
            try {
                // 视图 DDL 由 VIEW_DEFINITION 重建
                String sql = this.viewDdl(view.getName());
                if (sql == null) {
                    continue;
                }
                this.writeSql(sql);
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (HsqldbTrigger trigger : this.client.<HsqldbTrigger>selectTriggers(DBTriggerSelectParam.of(null, this.schema, null))) {
            String definition = triggerDefinition(trigger);
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            this.checkInterrupt();
            try {
                this.writeSql(definition);
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 输出模式下的序列
     * <p>
     * 序列在 Hsqldb 中是一等对象（树节点与传输页都单列），整库转储必须带上，
     * 否则恢复后依赖 {@code NEXT VALUE FOR} 的对象会失效。
     *
     * @throws Exception 异常
     */
    private void dumpSequences() throws Exception {
        for (HsqldbSequence sequence : this.client.<HsqldbSequence>selectSequences(new DBSequenceSelectParam(null, this.schema, null))) {
            this.checkInterrupt();
            try {
                String definition = this.client.showCreateSequence(sequence);
                if (StringUtil.isBlank(definition)) {
                    continue;
                }
                this.writeSql(definition);
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 输出模式下的函数（SQL/PSM FUNCTION）
     *
     * @throws Exception 异常
     */
    private void dumpFunctions() throws Exception {
        for (HsqldbRoutine function : this.client.<HsqldbRoutine>selectFunctions(new DBFunctionSelectParam(null, this.schema, null))) {
            this.checkInterrupt();
            try {
                String definition = this.client.showCreateFunction(function);
                if (StringUtil.isBlank(definition)) {
                    continue;
                }
                this.writeSql(definition);
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 输出模式下的存储过程（SQL/PSM PROCEDURE）
     *
     * @throws Exception 异常
     */
    private void dumpProcedures() throws Exception {
        for (HsqldbRoutine procedure : this.client.<HsqldbRoutine>selectProcedures(new DBProcedureSelectParam(null, this.schema, null))) {
            this.checkInterrupt();
            try {
                String definition = this.client.showCreateProcedure(procedure);
                if (StringUtil.isBlank(definition)) {
                    continue;
                }
                this.writeSql(definition);
                this.processedIncr();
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
     * @param tableName 表名称
     * @param writeDependencies 写入Dependencies
     * @throws Exception 异常
     */
    private void dumpTable(String tableName, boolean writeDependencies) throws Exception {
        tableName = this.client.canonicalObjectName(this.schema, tableName);
        HsqldbTable table = this.client.selectTable(this.client.tableParam(null, this.schema, tableName));
        if (table == null) {
            throw new IllegalArgumentException("Hsqldb table does not exist: " + tableName);
        }
        // selectTable 不加载建表语句，统一使用 showCreate 生成 DDL
        String definition = this.client.showCreate(this.schema, tableName);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Hsqldb table definition is empty: " + tableName);
        }
        String resolvedTableName = tableName;
        this.foreignKeyScripts.addAll(HsqldbColumnDefinitionParser.foreignKeys(definition).stream()
                .filter(foreignKey -> !foreignKey.isInvalid())
                .map(foreignKey -> "ALTER TABLE "
                        + HsqldbGeneratorUtil.qualified(this.schema, resolvedTableName)
                        + " ADD " + foreignKey.toConstraintSql())
                .toList());
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        this.writeSql(HsqldbColumnDefinitionParser.withoutForeignKeys(definition));
        this.processedIncr();
        if (this.isDumpRecord()) {
            this.dumpRecords(tableName);
        }
        if (writeDependencies) {
            this.dumpTableIndexes(tableName);
            this.dumpTableTriggers(tableName);
        }
    }

    /**
     * 写入Foreign键Scripts
     *
     * @throws java.io.IOException 异常
     */
    private void writeForeignKeyScripts() throws java.io.IOException {
        for (String sql : this.foreignKeyScripts) {
            this.writeSql(sql);
            this.processedIncr();
        }
        this.foreignKeyScripts.clear();
    }

    /**
     * 转储指定表的索引
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpTableIndexes(String tableName) throws Exception {
        for (HsqldbIndex index : this.client.selectIndexes(this.client.indexesParam(null, this.schema, tableName))) {
            if (StringUtil.isBlank(index.getDefinition())) {
                continue;
            }
            this.checkInterrupt();
            this.writeSql(index.getDefinition());
            this.processedIncr();
        }
    }

    /**
     * 转储指定表的触发器
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpTableTriggers(String tableName) throws Exception {
        for (HsqldbTrigger trigger : this.client.<HsqldbTrigger>selectTriggers(DBTriggerSelectParam.of(null, this.schema, tableName))) {
            String definition = triggerDefinition(trigger);
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            this.checkInterrupt();
            this.writeSql(definition);
            this.processedIncr();
        }
    }

    /**
     * 取触发器的完整创建语句。
     *
     * <p>{@code definition} 只是用户编写的触发动作主体（如 {@code SELECT 1;}），
     * 直接执行不会创建触发器；落库/落文件必须用完整 CREATE TRIGGER。</p>
     *
     * @param trigger 触发器
     * @return 完整创建语句，可为空
     */
    private static String triggerDefinition(HsqldbTrigger trigger) {
        String definition = trigger.getCreateDefinition();
        return StringUtil.isBlank(definition) ? trigger.getDefinition() : definition;
    }

    /**
     * 写入一条 SQL，自动去除尾部多余分号，保证每行以单个分号结束。
     *
     * @param sql SQL 内容
     */
    private void writeSql(String sql) throws java.io.IOException {
        String value = sql.strip();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).stripTrailing();
        }
        this.fileWriter.writeLine(value + ";");
    }

    /**
     * 依据 VIEW_DEFINITION 重建视图 DDL。
     *
     * @param viewName 视图名称
     * @return 建视图语句，定义不可用时返回 null
     */
    private String viewDdl(String viewName) {
        String definition = this.client.viewDefinition(this.schema, viewName);
        if (StringUtil.isBlank(definition)) {
            return null;
        }
        return "CREATE VIEW " + HsqldbGeneratorUtil.qualified(this.schema, viewName)
                + " AS " + definition.strip();
    }

    /**
     * 输出Records
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        List<HsqldbColumn> columns = this.client.selectColumns(new DBColumnSelectParam(this.dbName, this.schema, tableName)).stream()
                .filter(column -> !column.isGenerated())
                .toList();
        if (columns.isEmpty()) {
            return;
        }
        long offset = 0;
        while (true) {
            this.checkInterrupt();
            List<Map<String, Object>> records =
                    this.client.selectRecords(null, this.schema, tableName, columns,
                            offset, this.queryLimit);
            if (records.isEmpty()) {
                break;
            }
            for (Map<String, Object> record : records) {
                this.fileWriter.writeLine(HsqldbRecordSqlGenerator.insertWithTypes(
                        this.schema, tableName, columns, record));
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
        // Hsqldb 不支持 SQLite 的 PRAGMA 语法，仅写注释头
        this.fileWriter.writeLine("-- Hsqldb database dump, generated by EasyShell");
        this.fileWriter.writeLine("-- EasyShell Hsqldb source schema: "
                + HsqldbGeneratorUtil.quote(this.schema));
    }

    @Override
    protected void writeTail() throws java.io.IOException {
        this.fileWriter.writeLine("-- dump finished");
    }
}
