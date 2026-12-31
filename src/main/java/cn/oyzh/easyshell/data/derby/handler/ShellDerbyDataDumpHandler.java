package cn.oyzh.easyshell.data.derby.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyColumnDefinitionParser;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.record.DerbyRecordSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.derby.object.DerbyView;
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
 * Derby 数据转储处理器。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class ShellDerbyDataDumpHandler extends DBDataDumpHandler {

    private final ShellDerbyClient client;

    private final List<String> foreignKeyScripts = new ArrayList<>();

    /**
     * 构造DerbyDataDumpHandler实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellDerbyDataDumpHandler(ShellDerbyClient client, String dbName) {
        super(DBDialect.DERBY);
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
                    throw new IllegalArgumentException("Unsupported Derby dump type: " + this.dumpType);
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
        this.fileWriter.writeLine("CREATE SCHEMA "
                + DerbyGeneratorUtil.quote(this.schema) + ";");
        // 序列、函数与过程先于表/触发器写出：默认值、生成列、视图、触发器可能依赖这些对象
        this.dumpSequences();
        this.dumpFunctions();
        this.dumpProcedures();
        for (DerbyTable table : this.client.<DerbyTable>selectTablesSimple(null, this.schema)) {
            this.checkInterrupt();
            try {
                this.dumpTable(table.getName(), false);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
        for (DerbyIndex index : this.client.selectIndexes(this.client.indexesParam(null, this.schema, null))) {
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
        for (DerbyView view : this.client.<DerbyView>selectViewsSimple(null, this.schema)) {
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
        for (DerbyTrigger trigger : this.client.<DerbyTrigger>selectTriggers(DBTriggerSelectParam.of(null, this.schema, null))) {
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
     * 序列在 Derby 中是一等对象（树节点与传输页都单列），整库转储必须带上，
     * 否则恢复后依赖 {@code NEXT VALUE FOR} 的对象会失效。
     *
     * @throws Exception 异常
     */
    private void dumpSequences() throws Exception {
        for (DerbySequence sequence : this.client.<DerbySequence>selectSequences(new DBSequenceSelectParam(null, this.schema, null))) {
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
     * 输出模式下的函数（CREATE ALIAS）
     *
     * @throws Exception 异常
     */
    private void dumpFunctions() throws Exception {
        for (DerbyRoutine function : this.client.<DerbyRoutine>selectFunctions(new DBFunctionSelectParam(null, this.schema, null))) {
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
     * 输出模式下的过程（Derby 触发器动作依赖 CALL 过程）。
     *
     * @throws Exception 异常
     */
    private void dumpProcedures() throws Exception {
        for (DerbyRoutine procedure : this.client.<DerbyRoutine>selectProcedures(
                new DBProcedureSelectParam(null, this.schema, null))) {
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
        DerbyTable table = this.client.selectTable(this.client.tableParam(null, this.schema, tableName));
        if (table == null) {
            throw new IllegalArgumentException("Derby table does not exist: " + tableName);
        }
        // selectTable 不加载建表语句，统一使用 showCreate 生成 DDL
        String definition = this.client.showCreate(this.schema, tableName);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Derby table definition is empty: " + tableName);
        }
        String resolvedTableName = tableName;
        this.foreignKeyScripts.addAll(DerbyColumnDefinitionParser.foreignKeys(definition).stream()
                .filter(foreignKey -> !foreignKey.isInvalid())
                .map(foreignKey -> "ALTER TABLE "
                        + DerbyGeneratorUtil.qualified(this.schema, resolvedTableName)
                        + " ADD " + foreignKey.toConstraintSql())
                .toList());
        this.fileWriter.writeLine("-- Table structure for " + tableName);
        this.writeSql(DerbyColumnDefinitionParser.withoutForeignKeys(definition));
        this.processedIncr();
        if (this.isDumpRecord()) {
            this.dumpRecords(tableName);
            this.dumpIdentityRestarts(tableName);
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
        for (DerbyIndex index : this.client.selectIndexes(this.client.indexesParam(null, this.schema, tableName))) {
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
        for (DerbyTrigger trigger : this.client.<DerbyTrigger>selectTriggers(DBTriggerSelectParam.of(null, this.schema, tableName))) {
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
    private static String triggerDefinition(DerbyTrigger trigger) {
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
        return "CREATE VIEW " + DerbyGeneratorUtil.qualified(this.schema, viewName)
                + " AS " + definition.strip();
    }

    /**
     * 输出自增列下一个值，避免恢复后插入记录与已复制数据主键冲突。
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpIdentityRestarts(String tableName) throws Exception {
        List<DerbyColumn> columns = this.client.selectColumns(
                new DBColumnSelectParam(this.dbName, this.schema, tableName));
        Map<String, Long> nextValues = this.client.identityNextValues(this.schema, tableName, columns);
        for (Map.Entry<String, Long> entry : nextValues.entrySet()) {
            String sql = "ALTER TABLE " + DerbyGeneratorUtil.qualified(this.schema, tableName)
                    + " ALTER COLUMN " + DerbyGeneratorUtil.quote(entry.getKey())
                    + " RESTART WITH " + entry.getValue();
            this.writeSql(sql);
            this.processedIncr();
        }
    }

    /**
     * 输出Records
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void dumpRecords(String tableName) throws Exception {
        List<DerbyColumn> columns = this.client.selectColumns(new DBColumnSelectParam(this.dbName, this.schema, tableName)).stream()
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
                this.fileWriter.writeLine(DerbyRecordSqlGenerator.insertWithTypes(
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
        // Derby 不支持 SQLite 的 PRAGMA 语法，仅写注释头
        this.fileWriter.writeLine("-- Derby database dump, generated by EasyShell");
        this.fileWriter.writeLine("-- EasyShell Derby source schema: "
                + DerbyGeneratorUtil.quote(this.schema));
    }

    @Override
    protected void writeTail() throws java.io.IOException {
        this.fileWriter.writeLine("-- dump finished");
    }
}
