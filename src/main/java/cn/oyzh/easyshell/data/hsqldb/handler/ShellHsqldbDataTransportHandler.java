package cn.oyzh.easyshell.data.hsqldb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.hsqldb.util.HsqldbSqlSchemaRewriter;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbConnConfig;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumnDefinitionParser;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.generator.record.HsqldbRecordSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.view.HsqldbViewCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbIndex;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBObjectParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;

/**
 * Hsqldb 数据库间表、视图和数据传输处理器。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class ShellHsqldbDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellHsqldbClient sourceClient;

    private ShellHsqldbClient targetClient;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    /**
     * 函数（Hsqldb 别名函数）
     */
    private List<DBDataTransportObject> functions;

    private List<DBDataTransportObject> procedures;

    private List<DBDataTransportObject> triggers;

    /**
     * 序列
     */
    private List<DBDataTransportObject> sequences;

    private final List<String> tablesWithDependencies = new ArrayList<>();

    private final List<String> viewsWithTriggers = new ArrayList<>();

    private final List<String> foreignKeyScripts = new ArrayList<>();

    /**
     * 构造HsqldbDataTransportHandler实例
     */
    public ShellHsqldbDataTransportHandler() {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        this.foreignKeyScripts.clear();
        if (this.sameDatabase()
                && this.sourceClient.schemaName(this.sourceDatabase)
                .equalsIgnoreCase(this.targetClient.schemaName(this.targetDatabase))) {
            throw new IllegalArgumentException("Source and target Hsqldb schemas must be different");
        }
        // 序列与函数可能被表定义、生成列或视图引用，先于表传输
        if (this.sequences != null) {
            for (DBDataTransportObject sequence : this.sequences) {
                this.checkInterrupt();
                try {
                    this.transportSequence(sequence.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        if (this.tables != null) {
            for (DBDataTransportObject table : this.tables) {
                this.checkInterrupt();
                try {
                    this.transportTable(table.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        // 函数/过程在表之后传输：SQL/PSM 例程体可能读取表，视图后续再建
        if (this.functions != null) {
            for (DBDataTransportObject function : this.functions) {
                this.checkInterrupt();
                try {
                    this.transportFunction(function.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        if (this.procedures != null) {
            for (DBDataTransportObject procedure : this.procedures) {
                this.checkInterrupt();
                try {
                    this.transportProcedure(procedure.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        if (this.views != null) {
            this.viewsWithTriggers.addAll(this.views.stream()
                    .map(DBDataTransportObject::getName)
                    .toList());
        }
        this.doBatchInsert();
        this.transportForeignKeys();
        for (String viewName : this.viewsWithTriggers) {
            this.checkInterrupt();
            try {
                this.transportView(viewName);
                this.processedIncr();
            } catch (Exception ex) {
                this.handleTransportError(ex);
            }
        }
        this.transportDeferredDependencies();
        if (this.triggers != null) {
            for (DBDataTransportObject trigger : this.triggers) {
                this.checkInterrupt();
                try {
                    this.transportTrigger(trigger.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleTransportError(ex);
                }
            }
        }
        this.message("Transport Finished");
    }

    /**
     * 判断是否same数据库
     *
     * @return 是否满足条件
     */
    private boolean sameDatabase() {
        ShellHsqldbConnConfig source = this.sourceClient.hsqldbConfig();
        ShellHsqldbConnConfig target = this.targetClient.hsqldbConfig();
        if (source.isFileMode() && target.isFileMode()) {
            return source.resolveFilePath().equals(target.resolveFilePath());
        }
        if (source.isMemMode() && target.isMemMode()) {
            return Objects.equals(source.getHost(), target.getHost());
        }
        return source.isTcpMode() && target.isTcpMode()
                && Objects.equals(source.getHost(), target.getHost())
                && Objects.equals(source.getPort(), target.getPort())
                && Objects.equals(source.getDatabase(), target.getDatabase());
    }

    /**
     * 执行transport表处理
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void transportTable(String tableName) throws Exception {
        String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
        String targetSchema = this.targetClient.schemaName(this.targetDatabase);
        String sourceTableName = this.sourceClient.canonicalObjectName(sourceSchema, tableName);
        // 目标端沿用来源库中的实际存储名，避免引号化后与来源 DDL/视图定义中的标识符大小写不一致
        String targetTableName = this.targetClient.canonicalObjectName(targetSchema, sourceTableName);
        HsqldbTable source = this.sourceClient.selectTable(this.sourceClient.tableParam(null, sourceSchema, sourceTableName));
        if (source == null) {
            throw new IllegalArgumentException("Source Hsqldb table does not exist: " + sourceTableName);
        }
        List<HsqldbColumn> columns = this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceDatabase, sourceSchema, sourceTableName));
        this.targetClient.dropTableIfExists(this.targetClient.table(null, targetSchema, targetTableName));
        String definition = this.sourceClient.showCreate(sourceSchema, sourceTableName);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Source Hsqldb table definition is empty: " + sourceTableName);
        }
        String targetDefinition = HsqldbColumnDefinitionParser.requalifyTable(
                HsqldbColumnDefinitionParser.withoutForeignKeys(definition),
                targetSchema, targetTableName);
        this.targetClient.executeSqlSimple(null, targetSchema, targetDefinition);
        this.foreignKeyScripts.addAll(HsqldbColumnDefinitionParser.foreignKeys(definition).stream()
                .filter(foreignKey -> !foreignKey.isInvalid())
                .map(foreignKey -> "ALTER TABLE "
                        + HsqldbGeneratorUtil.qualified(targetSchema, targetTableName)
                        + " ADD " + foreignKey.toConstraintSql())
                .toList());
        if (this.dataType != 1) {
            List<HsqldbColumn> insertColumns = columns.stream()
                    .filter(column -> !column.isGenerated())
                    .toList();
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = this.sourceClient.selectRecords(
                        null, sourceSchema, sourceTableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    this.addInsert(HsqldbRecordSqlGenerator.insertWithTypes(
                            targetSchema, targetTableName, insertColumns, record));
                }
                offset += records.size();
                if (records.size() < this.selectLimit) {
                    break;
                }
            }
        }
        this.tablesWithDependencies.add(sourceTableName);
    }

    /**
     * 执行transportForeignKeys处理
     *
     * @throws Exception 异常
     */
    private void transportForeignKeys() throws Exception {
        for (String sql : this.foreignKeyScripts) {
            this.targetClient.executeSqlSimple(null, this.targetClient.schemaName(this.targetDatabase), sql);
        }
        this.foreignKeyScripts.clear();
    }

    /**
     * 执行transport视图处理
     *
     * @param viewName 视图名称
     * @throws Exception 异常
     */
    private void transportView(String viewName) throws Exception {
        String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
        String targetSchema = this.targetClient.schemaName(this.targetDatabase);
        String sourceViewName = this.sourceClient.canonicalObjectName(sourceSchema, viewName);
        // 目标端沿用来源库中的实际存储名，保持视图定义中的标识符可解析
        String targetViewName = this.targetClient.canonicalObjectName(targetSchema, sourceViewName);
        String definition = this.sourceClient.viewDefinition(sourceSchema, sourceViewName);
        if (definition == null) {
            throw new IllegalArgumentException("Source Hsqldb view does not exist: " + viewName);
        }
        definition = this.requalifySchema(definition, sourceSchema, targetSchema);
        this.targetClient.dropViewIfExists(this.targetClient.view(null, targetSchema, targetViewName));
        this.targetClient.executeSqlSimple(null, targetSchema,
                HsqldbViewCreateSqlGenerator.createView(targetSchema, targetViewName, definition));
    }

    /**
     * 执行transportDeferredDependencies处理
     *
     * @throws Exception 异常
     */
    private void transportDeferredDependencies() throws Exception {
        String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
        String targetSchema = this.targetClient.schemaName(this.targetDatabase);
        for (String tableName : this.tablesWithDependencies) {
            this.checkInterrupt();
            try {
                this.transportDependencies(sourceSchema, targetSchema, tableName, "index");
                this.transportDependencies(sourceSchema, targetSchema, tableName, "trigger");
            } catch (Exception ex) {
                this.handleTransportError(ex);
            }
        }
        for (String viewName : this.viewsWithTriggers) {
            this.checkInterrupt();
            try {
                this.transportDependencies(sourceSchema, targetSchema, viewName, "trigger");
            } catch (Exception ex) {
                this.handleTransportError(ex);
            }
        }
    }

    /**
     * 传输指定表的依赖对象（索引或触发器）
     *
     * @param sourceSchema 来源模式
     * @param targetSchema 目标模式
     * @param objectName   表或视图名称
     * @param type         依赖类型，index 或 trigger
     */
    private void transportDependencies(String sourceSchema, String targetSchema,
                                       String objectName, String type) throws Exception {
        if (StringUtil.equalsIgnoreCase(type, "index")) {
            for (HsqldbIndex index : this.sourceClient.selectIndexes(this.sourceClient.indexesParam(null, sourceSchema, objectName))) {
                this.transportDependency(sourceSchema, targetSchema, "INDEX",
                        index.getName(), index.getDefinition());
            }
            return;
        }
        for (HsqldbTrigger trigger : this.sourceClient.<HsqldbTrigger>selectTriggers(DBTriggerSelectParam.of(null, sourceSchema, objectName))) {
            // definition 只是触发动作主体，重建触发器必须用完整 CREATE TRIGGER
            String definition = trigger.getCreateDefinition();
            this.transportDependency(sourceSchema, targetSchema, "TRIGGER",
                    trigger.getName(),
                    StringUtil.isBlank(definition) ? trigger.getDefinition() : definition);
        }
    }

    /**
     * 传输单个依赖对象
     *
     * @param sourceSchema 来源模式
     * @param targetSchema 目标模式
     * @param type         对象类型
     * @param name         对象名称
     * @param sql          对象定义
     */
    private void transportDependency(String sourceSchema, String targetSchema,
                                     String type, String name, String sql) throws Exception {
        if (StringUtil.isBlank(sql)) {
            return;
        }
        this.targetClient.dropObjectIfExists(new DBObjectParam(null, targetSchema, name, type, false));
        String dependencySource = HsqldbSqlSchemaRewriter.firstQualifiedSchema(sql);
        if (dependencySource == null) {
            dependencySource = sourceSchema;
        }
        this.targetClient.executeSqlSimple(null, targetSchema,
                this.requalifySchema(sql, dependencySource, targetSchema));
    }

    /**
     * 将对象 SQL 中显式限定的来源模式替换为目标模式。
     *
     * @param sql          来源 SQL
     * @param sourceSchema 来源模式
     * @param targetSchema 目标模式
     * @return 目标 SQL
     */
    private String requalifySchema(String sql, String sourceSchema, String targetSchema) {
        if (sql == null || sourceSchema.equalsIgnoreCase(targetSchema)) {
            return sql;
        }
        return HsqldbSqlSchemaRewriter.rewriteStatement(sql, sourceSchema, targetSchema);
    }

    /**
     * 处理Transport错误
     *
     * @param ex 异常
     * @throws Exception 异常
     */
    private void handleTransportError(Exception ex) throws Exception {
        this.handleFailure(ex, this.isContinueWithErrors());
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        if (this.isContinueWithErrors()) {
            for (String sql : list) {
                try {
                    int result = this.targetClient.insertBatch(
                            this.targetDatabase, null, List.of(sql), false);
                    this.processedIncr(result);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            try {
                int result = this.targetClient.insertBatch(this.targetDatabase, null, list, false);
                this.processedIncr(result);
            } catch (Exception ex) {
                this.handleFailure(ex, false);
            }
        }
    }

    @Override
    public boolean enableParallel() {
        return false;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellHsqldbClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellHsqldbClient targetClient) {
        this.targetClient = targetClient;
    }

    /**
     * 设置Tables
     *
     * @param tables 参数
     */
    public void setTables(List<DBDataTransportObject> tables) {
        this.tables = tables;
    }

    /**
     * 设置Views
     *
     * @param views 参数
     */
    public void setViews(List<DBDataTransportObject> views) {
        this.views = views;
    }

    /**
     * 设置函数（Hsqldb 别名函数）
     *
     * @param functions 函数列表
     */
    public void setFunctions(List<DBDataTransportObject> functions) {
        this.functions = functions;
    }

    /**
     * 设置Procedures
     *
     * @param procedures 参数
     */
    public void setProcedures(List<DBDataTransportObject> procedures) {
        this.procedures = procedures;
    }

    /**
     * 设置Triggers
     *
     * @param triggers 参数
     */
    public void setTriggers(List<DBDataTransportObject> triggers) {
        this.triggers = triggers;
    }

    /**
     * 设置序列
     *
     * @param sequences 序列列表
     */
    public void setSequences(List<DBDataTransportObject> sequences) {
        this.sequences = sequences;
    }

    /**
     * 传输函数（Hsqldb 别名函数）。
     *
     * @param functionName 函数名称
     * @throws Exception 异常
     */
    private void transportFunction(String functionName) throws Exception {
        try {
            String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
            String targetSchema = this.targetClient.schemaName(this.targetDatabase);
            HsqldbRoutine sourceFunction = this.sourceClient.selectFunction(this.sourceClient.functionParam(null, sourceSchema, functionName));
            if (sourceFunction == null) {
                throw new IllegalArgumentException("Source Hsqldb function does not exist: " + functionName);
            }
            // 目标端先清理同名函数，避免函数冲突
            this.targetClient.dropFunctionIfExists(this.targetClient.function(null, targetSchema, functionName));
            String createDefinition = this.sourceClient.showCreateFunction(sourceFunction);
            if (StringUtil.isBlank(createDefinition)) {
                throw new IllegalArgumentException("Source Hsqldb function definition is empty: " + functionName);
            }
            this.targetClient.executeSqlSimple(null, targetSchema,
                    this.requalifySchema(createDefinition, sourceSchema, targetSchema));
            this.message("Create Function " + functionName);
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 传输存储过程。
     *
     * @param procedureName 过程名称
     * @throws Exception 异常
     */
    private void transportProcedure(String procedureName) throws Exception {
        try {
            String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
            String targetSchema = this.targetClient.schemaName(this.targetDatabase);
            HsqldbRoutine sourceProcedure = this.sourceClient.selectProcedure(
                    this.sourceClient.procedureParam(null, sourceSchema, procedureName));
            if (sourceProcedure == null) {
                throw new IllegalArgumentException("Source Hsqldb procedure does not exist: " + procedureName);
            }
            this.targetClient.dropProcedureIfExists(this.targetClient.procedure(null, targetSchema, procedureName));
            String createDefinition = this.sourceClient.showCreateProcedure(sourceProcedure);
            if (StringUtil.isBlank(createDefinition)) {
                throw new IllegalArgumentException("Source Hsqldb procedure definition is empty: " + procedureName);
            }
            this.targetClient.executeSqlSimple(null, targetSchema,
                    this.requalifySchema(createDefinition, sourceSchema, targetSchema));
            this.message("Create Procedure " + procedureName);
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 传输触发器（独立选择的触发器对象）。
     *
     * @param triggerName 触发器名称
     * @throws Exception 异常
     */
    private void transportTrigger(String triggerName) throws Exception {
        String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
        String targetSchema = this.targetClient.schemaName(this.targetDatabase);
        HsqldbTrigger sourceTrigger = this.sourceClient.<HsqldbTrigger>selectTriggers(
                        DBTriggerSelectParam.of(null, sourceSchema, null)).stream()
                .filter(trigger -> StringUtil.equalsIgnoreCase(trigger.getName(), triggerName))
                .findFirst().orElse(null);
        if (sourceTrigger == null) {
            throw new IllegalArgumentException("Source Hsqldb trigger does not exist: " + triggerName);
        }
        String definition = StringUtil.isBlank(sourceTrigger.getCreateDefinition())
                ? sourceTrigger.getDefinition() : sourceTrigger.getCreateDefinition();
        this.transportDependency(sourceSchema, targetSchema, "TRIGGER", triggerName, definition);
        this.message("Create Trigger " + triggerName);
    }

    /**
     * 传输序列，并保持来源序列的下一个取值。
     *
     * @param sequenceName 序列名称
     * @throws Exception 异常
     */
    private void transportSequence(String sequenceName) throws Exception {
        try {
            String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
            String targetSchema = this.targetClient.schemaName(this.targetDatabase);
            HsqldbSequence sourceSequence = this.sourceClient.selectSequence(
                    new DBSequenceSelectParam(null, sourceSchema, sequenceName));
            if (sourceSequence == null) {
                throw new IllegalArgumentException("Source Hsqldb sequence does not exist: " + sequenceName);
            }
            this.targetClient.dropSequenceIfExists(this.targetClient.sequence(null, targetSchema, sequenceName));
            HsqldbSequence targetSequence = new HsqldbSequence();
            targetSequence.copy(sourceSequence);
            targetSequence.setSchema(targetSchema);
            DBSequenceCreateParam<HsqldbSequence> createParam = new DBSequenceCreateParam<>(null, targetSchema);
            createParam.setSequence(targetSequence);
            this.targetClient.createSequence(createParam);
            // Hsqldb 序列 currentVal 来自 NEXT_VALUE，即下一次 NEXT VALUE FOR 返回值，直接按来源值重启
            if (sourceSequence.getCurrentVal() != null) {
                this.targetClient.restartSequence(new DBSequenceRestartParam(null, targetSchema, sequenceName, sourceSequence.getCurrentVal()));
            }
            this.message("Create Sequence " + sequenceName);
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
            } else {
                throw ex;
            }
        }
    }
}
