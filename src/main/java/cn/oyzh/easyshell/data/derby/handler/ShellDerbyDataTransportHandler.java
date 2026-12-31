package cn.oyzh.easyshell.data.derby.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.derby.util.DerbySqlSchemaRewriter;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.ShellDerbyConnConfig;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyColumnDefinitionParser;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.record.DerbyRecordSqlGenerator;
import cn.oyzh.easyshell.derby.generator.view.DerbyViewCreateSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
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
 * Derby 数据库间表、视图和数据传输处理器。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class ShellDerbyDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellDerbyClient sourceClient;

    private ShellDerbyClient targetClient;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    /**
     * 函数（Derby 别名函数）
     */
    private List<DBDataTransportObject> functions;

    /**
     * 过程（Derby Java 存储过程）
     */
    private List<DBDataTransportObject> procedures;

    /**
     * 触发器
     */
    private List<DBDataTransportObject> triggers;

    /**
     * 序列
     */
    private List<DBDataTransportObject> sequences;

    private final List<String> tablesWithDependencies = new ArrayList<>();

    private final List<String> viewsWithTriggers = new ArrayList<>();

    private final List<String> foreignKeyScripts = new ArrayList<>();

    private final List<String> identityRestartScripts = new ArrayList<>();

    /**
     * 构造DerbyDataTransportHandler实例
     */
    public ShellDerbyDataTransportHandler() {
        super(DBDialect.DERBY);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        this.foreignKeyScripts.clear();
        this.identityRestartScripts.clear();
        if (this.sameDatabase()
                && this.sourceClient.schemaName(this.sourceDatabase)
                .equalsIgnoreCase(this.targetClient.schemaName(this.targetDatabase))) {
            throw new IllegalArgumentException("Source and target Derby schemas must be different");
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
        if (this.views != null) {
            this.viewsWithTriggers.addAll(this.views.stream()
                    .map(DBDataTransportObject::getName)
                    .toList());
        }
        this.doBatchInsert();
        this.transportIdentityRestarts();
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
        this.transportDeferredDependencies();
        this.message("Transport Finished");
    }

    /**
     * 判断是否same数据库
     *
     * @return 是否满足条件
     */
    private boolean sameDatabase() {
        ShellDerbyConnConfig source = this.sourceClient.derbyConfig();
        ShellDerbyConnConfig target = this.targetClient.derbyConfig();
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
        DerbyTable source = this.sourceClient.selectTable(this.sourceClient.tableParam(null, sourceSchema, sourceTableName));
        if (source == null) {
            throw new IllegalArgumentException("Source Derby table does not exist: " + sourceTableName);
        }
        List<DerbyColumn> columns = this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceDatabase, sourceSchema, sourceTableName));
        this.targetClient.dropTableIfExists(this.targetClient.table(null, targetSchema, targetTableName));
        String definition = this.sourceClient.showCreate(sourceSchema, sourceTableName);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Source Derby table definition is empty: " + sourceTableName);
        }
        String targetDefinition = DerbyColumnDefinitionParser.requalifyTable(
                DerbyColumnDefinitionParser.withoutForeignKeys(definition),
                targetSchema, targetTableName);
        this.targetClient.executeSqlSimple(null, targetSchema, targetDefinition);
        this.foreignKeyScripts.addAll(DerbyColumnDefinitionParser.foreignKeys(definition).stream()
                .filter(foreignKey -> !foreignKey.isInvalid())
                .map(foreignKey -> "ALTER TABLE "
                        + DerbyGeneratorUtil.qualified(targetSchema, targetTableName)
                        + " ADD " + foreignKey.toConstraintSql())
                .toList());
        if (this.dataType != 1) {
            List<DerbyColumn> insertColumns = columns.stream()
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
                    this.addInsert(DerbyRecordSqlGenerator.insertWithTypes(
                            targetSchema, targetTableName, insertColumns, record));
                }
                offset += records.size();
                if (records.size() < this.selectLimit) {
                    break;
                }
            }
            Map<String, Long> identityNextValues = this.sourceClient.identityNextValues(
                    sourceSchema, sourceTableName, columns);
            for (Map.Entry<String, Long> identity : identityNextValues.entrySet()) {
                this.identityRestartScripts.add("ALTER TABLE "
                        + DerbyGeneratorUtil.qualified(targetSchema, targetTableName)
                        + " ALTER COLUMN " + DerbyGeneratorUtil.quote(identity.getKey())
                        + " RESTART WITH " + identity.getValue());
            }
        }
        this.tablesWithDependencies.add(sourceTableName);
    }

    /**
     * 恢复目标表自增列下一个值，避免传输数据后新增记录主键冲突。
     *
     * @throws Exception 异常
     */
    private void transportIdentityRestarts() throws Exception {
        String targetSchema = this.targetClient.schemaName(this.targetDatabase);
        for (String sql : this.identityRestartScripts) {
            this.targetClient.executeSqlSimple(null, targetSchema, sql);
        }
        this.identityRestartScripts.clear();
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
            throw new IllegalArgumentException("Source Derby view does not exist: " + viewName);
        }
        definition = this.requalifySchema(definition, sourceSchema, targetSchema);
        this.targetClient.dropViewIfExists(this.targetClient.view(null, targetSchema, targetViewName));
        this.targetClient.executeSqlSimple(null, targetSchema,
                DerbyViewCreateSqlGenerator.createView(targetSchema, targetViewName, definition));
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
            for (DerbyIndex index : this.sourceClient.selectIndexes(this.sourceClient.indexesParam(null, sourceSchema, objectName))) {
                this.transportDependency(sourceSchema, targetSchema, "INDEX",
                        index.getName(), index.getDefinition());
            }
            return;
        }
        for (DerbyTrigger trigger : this.sourceClient.<DerbyTrigger>selectTriggers(DBTriggerSelectParam.of(null, sourceSchema, objectName))) {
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
        String dependencySource = DerbySqlSchemaRewriter.firstQualifiedSchema(sql);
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
        return DerbySqlSchemaRewriter.rewriteStatement(sql, sourceSchema, targetSchema);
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
    public void setSourceClient(ShellDerbyClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellDerbyClient targetClient) {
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
     * 设置函数（Derby 别名函数）
     *
     * @param functions 函数列表
     */
    public void setFunctions(List<DBDataTransportObject> functions) {
        this.functions = functions;
    }

    /**
     * 设置过程
     *
     * @param procedures 过程列表
     */
    public void setProcedures(List<DBDataTransportObject> procedures) {
        this.procedures = procedures;
    }

    /**
     * 设置触发器
     *
     * @param triggers 触发器列表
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
     * 传输过程（Derby Java 存储过程）。
     *
     * @param procedureName 过程名称
     * @throws Exception 异常
     */
    private void transportProcedure(String procedureName) throws Exception {
        try {
            String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
            String targetSchema = this.targetClient.schemaName(this.targetDatabase);
            DerbyRoutine sourceProcedure = this.sourceClient.selectProcedure(
                    this.sourceClient.procedureParam(null, sourceSchema, procedureName));
            if (sourceProcedure == null) {
                throw new IllegalArgumentException("Source Derby procedure does not exist: " + procedureName);
            }
            this.targetClient.dropProcedureIfExists(this.targetClient.procedure(null, targetSchema, procedureName));
            String createDefinition = this.sourceClient.showCreateProcedure(sourceProcedure);
            if (StringUtil.isBlank(createDefinition)) {
                throw new IllegalArgumentException("Source Derby procedure definition is empty: " + procedureName);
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
     * 传输触发器。
     *
     * @param triggerName 触发器名称
     * @throws Exception 异常
     */
    private void transportTrigger(String triggerName) throws Exception {
        try {
            String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
            String targetSchema = this.targetClient.schemaName(this.targetDatabase);
            DBTriggerSelectParam triggerParam =
                    new DBTriggerSelectParam(null, sourceSchema, triggerName);
            triggerParam.setFull(true);
            DerbyTrigger sourceTrigger = this.sourceClient.selectTriggers(triggerParam).stream()
                    .filter(item -> triggerName.equalsIgnoreCase(item.getName()))
                    .findFirst().orElse(null);
            if (sourceTrigger == null) {
                throw new IllegalArgumentException("Source Derby trigger does not exist: " + triggerName);
            }
            this.targetClient.dropTriggerIfExists(this.targetClient.trigger(null, targetSchema, triggerName));
            String createDefinition = this.sourceClient.showCreateTrigger(sourceTrigger);
            if (StringUtil.isBlank(createDefinition)) {
                throw new IllegalArgumentException("Source Derby trigger definition is empty: " + triggerName);
            }
            this.targetClient.executeSqlSimple(null, targetSchema,
                    this.requalifySchema(createDefinition, sourceSchema, targetSchema));
            this.message("Create Trigger " + triggerName);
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
     * 传输函数（Derby 别名函数）。
     *
     * @param functionName 函数名称
     * @throws Exception 异常
     */
    private void transportFunction(String functionName) throws Exception {
        try {
            String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
            String targetSchema = this.targetClient.schemaName(this.targetDatabase);
            DerbyRoutine sourceFunction = this.sourceClient.selectFunction(this.sourceClient.functionParam(null, sourceSchema, functionName));
            if (sourceFunction == null) {
                throw new IllegalArgumentException("Source Derby function does not exist: " + functionName);
            }
            // 目标端先清理同名函数，避免 CREATE ALIAS 冲突
            this.targetClient.dropFunctionIfExists(this.targetClient.function(null, targetSchema, functionName));
            String createDefinition = this.sourceClient.showCreateFunction(sourceFunction);
            if (StringUtil.isBlank(createDefinition)) {
                throw new IllegalArgumentException("Source Derby function definition is empty: " + functionName);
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
     * 传输序列，并保持来源序列的下一个取值。
     *
     * @param sequenceName 序列名称
     * @throws Exception 异常
     */
    private void transportSequence(String sequenceName) throws Exception {
        try {
            String sourceSchema = this.sourceClient.schemaName(this.sourceDatabase);
            String targetSchema = this.targetClient.schemaName(this.targetDatabase);
            DerbySequence sourceSequence = this.sourceClient.selectSequence(
                    new DBSequenceSelectParam(null, sourceSchema, sequenceName));
            if (sourceSequence == null) {
                throw new IllegalArgumentException("Source Derby sequence does not exist: " + sequenceName);
            }
            this.targetClient.dropSequenceIfExists(this.targetClient.sequence(null, targetSchema, sequenceName));
            DerbySequence targetSequence = new DerbySequence();
            targetSequence.copy(sourceSequence);
            targetSequence.setSchema(targetSchema);
            DBSequenceCreateParam<DerbySequence> createParam = new DBSequenceCreateParam<>(null, targetSchema);
            createParam.setSequence(targetSequence);
            this.targetClient.createSequence(createParam);
            // Derby 的 BASE_VALUE 即下一次 nextval 返回值，直接按来源值重启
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
