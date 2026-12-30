package cn.oyzh.easyshell.data.iris.handler;

import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.sequence.DBSequenceBase;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.routine.DBProcedureBase;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBFunctionBase;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.data.iris.file.ShellIrisDataImportHelper;
import cn.oyzh.easyshell.db.data.ShellDataTransportSelection;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.iris.object.IrisSequence;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisTypeDefinition;
import cn.oyzh.easyshell.util.iris.ShellIrisUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBSequenceRestartParam;

/**
 * Iris数据传输处理器
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisDataTransportHandler extends DBDataTransportHandler<String> {

    /**
     * 来源客户端
     */
    protected ShellIrisClient sourceClient;

    /**
     * 目标客户端
     */
    protected ShellIrisClient targetClient;

    /**
     * 来源库名称，为空时使用来源连接默认库
     */
    protected String sourceDbName;

    /**
     * 目标库名称，为空时使用目标连接默认库
     */
    protected String targetDbName;

    /**
     * 设置来源库名称
     *
     * @param sourceDbName 来源库名称
     */
    public void setSourceDbName(String sourceDbName) {
        this.sourceDbName = sourceDbName;
    }

    /**
     * 设置目标库名称
     *
     * @param targetDbName 目标库名称
     */
    public void setTargetDbName(String targetDbName) {
        this.targetDbName = targetDbName;
    }

    /**
     * 视图
     */
    protected List<DBDataTransportObject> views;

    /**
     * 表
     */
    protected List<DBDataTransportObject> tables;

    /**
     * 类型
     */
    protected List<DBDataTransportObject> types;

    /**
     * 触发器
     */
    protected List<DBDataTransportObject> triggers;

    /**
     * 函数
     */
    protected List<DBDataTransportObject> functions;

    /**
     * 过程
     */
    protected List<DBDataTransportObject> procedures;

    /**
     * 序列
     */
    protected List<DBDataTransportObject> sequences;

    /**
     * 构造 Iris数据传输处理器
     */
    public ShellIrisDataTransportHandler() {
        super(DBDialect.IRIS);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        try {
            this.transportTypes();
            this.transportSequences();
            if (CollectionUtil.isNotEmpty(this.tables)) {
                List<IrisTable> allTables = new ArrayList<>();
                for (DBDataTransportObject t : this.tables) {
                    IrisTable table = new IrisTable();
                    table.setName(t.getName());
                    table.setDbName(this.sourceDbName);
                    table.setSchema(this.sourceSchema);
                    allTables.add(table);
                }
                this.message("sort tables");
                ShellIrisUtil.sortTablesInHandler(allTables, this.sourceDbName, this.sourceClient, this);
                for (int i = allTables.size() - 1; i >= 0; i--) {
                    this.dropTargetTable(allTables.get(i).getName());
                }
                for (IrisTable table : allTables) {
                    this.transportTable(table.getName());
                }
            }
            if (CollectionUtil.isNotEmpty(this.views)) {
                for (DBDataTransportObject view : this.views) {
                    this.transportView(view.getName());
                }
            }
            if (CollectionUtil.isNotEmpty(this.functions)) {
                for (DBDataTransportObject function : this.functions) {
                    this.transportFunction(function.getName());
                }
            }
            if (CollectionUtil.isNotEmpty(this.procedures)) {
                for (DBDataTransportObject procedure : this.procedures) {
                    this.transportProcedure(procedure.getName());
                }
            }
            if (CollectionUtil.isNotEmpty(this.triggers)) {
                for (DBDataTransportObject trigger : this.triggers) {
                    this.transportTrigger(trigger.getName());
                }
            }
        } catch (Exception ex) {
            this.handleFailure(ex, this.isContinueWithErrors());
        } finally {
            this.message("Transport Finished");
        }
    }

    /**
     * 传输用户自定义别名类型和表类型。
     */
    private void transportTypes() {
        List<IrisTypeDefinition> types = this.sourceClient.selectTypes(new DBTypeSelectParam(this.sourceDbName, this.sourceSchema));
        for (int i = types.size() - 1; i >= 0; i--) {
            IrisTypeDefinition type = types.get(i);
            if (!this.shouldTransportType(type.getName())) {
                continue;
            }
            DBType dropType = this.targetClient.type(this.targetDbName, this.targetSchema, type.getName());
            dropType.setObjectType("TYPE");
            dropType.setCascade(false);
            this.targetClient.dropTypeIfExists(dropType);
        }
        for (IrisTypeDefinition type : types) {
            if (!this.shouldTransportType(type.getName())) {
                continue;
            }
            String sql = ShellIrisUtil.replaceSchemaForDdl(
                    type.getCreateDefinition(), this.sourceSchema, this.targetSchema);
            this.targetClient.executeSqlSimple(this.targetDbName, this.targetSchema, sql);
        }
        if (CollectionUtil.isNotEmpty(types)) {
            this.message("Transport custom types");
        }
    }

    /**
     * 传输独立序列，作为表默认值的依赖。
     */
    private void transportSequences() throws Exception {
        if (this.sequences != null) {
            for (DBDataTransportObject sequence : this.sequences) {
                this.transportSequence(sequence.getName());
            }
            return;
        }
        List<IrisSequence> sourceSequences = this.sourceClient.selectSequences(
                new DBSequenceSelectParam(this.sourceDbName, this.sourceSchema, null));
        if (CollectionUtil.isNotEmpty(sourceSequences)) {
            for (IrisSequence sequence : sourceSequences) {
                this.transportSequence(sequence.getName());
            }
        }
    }

    /**
     * 传输表
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void transportTable(String tableName) throws Exception {
        try {
            this.checkInterrupt();
            DBTable tableTarget = new DBTableBase(this.sourceClient.getDialect());
            tableTarget.setDbName(this.sourceDbName);
            tableTarget.setSchema(this.sourceSchema);
            tableTarget.setName(tableName);
            String createDefinition = this.sourceClient.showCreateTable(tableTarget);
            createDefinition = ShellIrisUtil.replaceSchemaForDdl(
                    createDefinition, this.sourceSchema, this.targetSchema);
            this.executeDefinition(createDefinition);
            this.message("Create Table " + tableName);
            this.processedIncr();

            if (this.dataType == 0) {
                this.message("Transport Table " + tableName + " Starting");
                DBColumns<IrisColumn> columns = new DBColumns<>(this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceDbName, this.sourceSchema, tableName)));
                List<String> selfRefConstraints = ShellIrisUtil.selectSelfReferenceConstraintNames(
                        this.targetClient, this.targetDbName, this.targetSchema, tableName);
                boolean selfRefDisabled = false;
                try {
                    if (CollectionUtil.isNotEmpty(selfRefConstraints)) {
                        this.targetClient.executeSqlList(this.targetDbName, this.targetSchema,
                                ShellIrisUtil.constraintDdl(this.targetSchema, tableName, selfRefConstraints, false));
                        selfRefDisabled = true;
                    }
                    long start = 0;
                    int pageSize = this.selectLimit > 0 ? this.selectLimit : 5000;
                    while (true) {
                        this.checkInterrupt();
                        try {
                            DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> param = new DBRecordSelectParam<>(this.sourceDbName, this.sourceSchema);
                            param.setStart(start);
                            param.setReadonly(true);
                            param.setTableName(tableName);
                            param.setDbName(this.sourceDbName);
                            param.setSchema(this.sourceSchema);
                            param.setLimit((long) pageSize);
                            List<IrisRecord> records = this.sourceClient.selectRecords(param);
                            if (CollectionUtil.isEmpty(records)) {
                                break;
                            }
                            List<String> list = ShellIrisDataImportHelper.toInsertSql(columns, records, this.targetSchema);
                            this.addInsert(list);
                            this.processed(0);
                        } catch (Exception ex) {
                            if (this.isContinueWithErrors()) {
                                this.exception(ex);
                                this.processedDecr();
                                this.getInsertList().clear();
                            } else {
                                throw ex;
                            }
                        } finally {
                            start += pageSize;
                        }
                    }
                    this.doBatchInsert();
                } finally {
                    if (selfRefDisabled) {
                        this.targetClient.executeSqlList(this.targetDbName, this.targetSchema,
                                ShellIrisUtil.constraintDdl(this.targetSchema, tableName, selfRefConstraints, true));
                    }
                }
                for (String sql : ShellIrisDataImportHelper.buildSequenceResetSql(columns, this.targetSchema)) {
                    this.targetClient.executeSqlSimple(this.targetDbName, this.targetSchema, sql);
                }
                this.message("Transport Table " + tableName + " Finished");
            }
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
                this.getInsertList().clear();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 执行drop目标表处理
     *
     * @param tableName 表名称
     */
    private void dropTargetTable(String tableName) {
        this.targetClient.dropTableIfExists(this.targetClient.table(this.targetDbName, this.targetSchema, tableName));
        this.message("Drop Table " + tableName);
        this.processedIncr();
    }

    /**
     * 传输视图
     *
     * @param viewName 视图名称
     * @throws InterruptedException 异常
     */
    private void transportView(String viewName) throws Exception {
        try {
            this.checkInterrupt();
            this.targetClient.dropViewIfExists(this.targetClient.view(this.targetDbName, this.targetSchema, viewName));
            this.message("Drop View " + viewName);
            this.processedIncr();

            DBView viewTarget = new DBViewBase(this.sourceClient.getDialect());
            viewTarget.setDbName(this.sourceDbName);
            viewTarget.setSchema(this.sourceSchema);
            viewTarget.setName(viewName);
            String createDefinition = this.sourceClient.showCreateView(viewTarget);
            createDefinition = ShellIrisUtil.replaceSchemaForDdl(
                    createDefinition, this.sourceSchema, this.targetSchema);
            this.executeDefinition(createDefinition);
            this.message("Create View " + viewName);
            this.processedIncr();
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
                this.getInsertList().clear();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 传输函数
     *
     * @param functionName 函数名称
     * @throws InterruptedException 异常
     */
    private void transportFunction(String functionName) throws Exception {
        try {
            this.checkInterrupt();
            IrisFunction sourceFunction = this.sourceClient.selectFunction(this.sourceClient.functionParam(this.sourceDbName, this.sourceSchema, functionName));
            if (sourceFunction == null || sourceFunction.getName() == null) {
                this.targetClient.dropFunctionIfExists(this.targetClient.function(this.targetDbName, this.targetSchema, functionName));
            } else {
                this.targetClient.executeSqlSimple(this.targetDbName, this.targetSchema,
                        ShellIrisUtil.dropRoutineSql(this.targetSchema, functionName, sourceFunction.getParams(), false));
            }
            this.message("Drop Function " + functionName);
            this.processedIncr();

            DBFunction functionTarget = new DBFunctionBase(this.sourceClient.getDialect());
            functionTarget.setDbName(this.sourceDbName);
            functionTarget.setSchema(this.sourceSchema);
            functionTarget.setName(functionName);
            String createDefinition = this.sourceClient.showCreateFunction(functionTarget);
            createDefinition = ShellIrisUtil.replaceSchemaForDdl(
                    createDefinition, this.sourceSchema, this.targetSchema);
            this.executeDefinition(createDefinition);
            this.message("Create Function " + functionName);
            this.processedIncr();
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
                this.getInsertList().clear();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 传输过程
     *
     * @param procedureName 过程名称
     * @throws InterruptedException 异常
     */
    private void transportProcedure(String procedureName) throws Exception {
        try {
            this.checkInterrupt();
            IrisProcedure sourceProcedure = this.sourceClient.selectProcedure(this.sourceClient.procedureParam(this.sourceDbName, this.sourceSchema, procedureName));
            if (sourceProcedure == null || sourceProcedure.getName() == null) {
                this.targetClient.dropProcedureIfExists(this.targetClient.procedure(this.targetDbName, this.targetSchema, procedureName));
            } else {
                this.targetClient.executeSqlSimple(this.targetDbName, this.targetSchema,
                        ShellIrisUtil.dropRoutineSql(this.targetSchema, procedureName, sourceProcedure.getParams(), true));
            }
            this.message("Drop Procedure " + procedureName);
            this.processedIncr();

            DBProcedure procedureTarget = new DBProcedureBase(this.sourceClient.getDialect());
            procedureTarget.setDbName(this.sourceDbName);
            procedureTarget.setSchema(this.sourceSchema);
            procedureTarget.setName(procedureName);
            String createDefinition = this.sourceClient.showCreateProcedure(procedureTarget);
            createDefinition = ShellIrisUtil.replaceSchemaForDdl(
                    createDefinition, this.sourceSchema, this.targetSchema);
            this.executeDefinition(createDefinition);
            this.message("Create Procedure " + procedureName);
            this.processedIncr();
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
                this.getInsertList().clear();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 传输触发器
     *
     * @param triggerName 触发器名称
     * @throws InterruptedException 异常
     */
    private void transportTrigger(String triggerName) throws Exception {
        try {
            this.checkInterrupt();
            DBTrigger triggerTarget = new DBTriggerBase(this.sourceClient.getDialect());
            triggerTarget.setDbName(this.sourceDbName);
            triggerTarget.setSchema(this.sourceSchema);
            triggerTarget.setName(triggerName);
            String createDefinition = this.sourceClient.showCreateTrigger(triggerTarget);
            this.targetClient.dropTriggerIfExists(this.targetClient.trigger(this.targetDbName, this.targetSchema, triggerName));
            this.message("Drop Trigger " + triggerName);
            this.processedIncr();

            createDefinition = ShellIrisUtil.replaceSchemaForDdl(
                    createDefinition, this.sourceSchema, this.targetSchema);
            this.executeDefinition(createDefinition);
            this.message("Create Trigger " + triggerName);
            this.processedIncr();
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
                this.getInsertList().clear();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 传输序列
     *
     * @param sequenceName 序列名称
     * @throws InterruptedException 异常
     */
    private void transportSequence(String sequenceName) throws Exception {
        try {
            this.checkInterrupt();
            this.targetClient.dropSequenceIfExists(this.targetClient.sequence(this.targetDbName, this.targetSchema, sequenceName));
            this.message("Drop Sequence " + sequenceName);
            this.processedIncr();

            DBSequence sequenceTarget = new DBSequenceBase(this.sourceClient.getDialect());
            sequenceTarget.setDbName(this.sourceDbName);
            sequenceTarget.setSchema(this.sourceSchema);
            sequenceTarget.setName(sequenceName);
            String createDefinition = this.sourceClient.showCreateSequence(sequenceTarget);
            createDefinition = ShellIrisUtil.replaceSchemaForDdl(
                    createDefinition, this.sourceSchema, this.targetSchema);
            this.executeDefinition(createDefinition);
            IrisSequence sourceSequence = this.sourceClient.selectSequence(new DBSequenceSelectParam(this.sourceDbName, this.sourceSchema, sequenceName));
            if (sourceSequence != null && sourceSequence.getCurrentVal() != null) {
                BigInteger next = sourceSequence.getCurrentVal();
                if (sourceSequence.getIncrementBy() != null) {
                    next = next.add(sourceSequence.getIncrementBy());
                }
                this.targetClient.restartSequence(new DBSequenceRestartParam(this.targetDbName, this.targetSchema, sequenceName, next));
            }
            this.message("Create Sequence " + sequenceName);
            this.processedIncr();
        } catch (Exception ex) {
            if (this.isContinueWithErrors()) {
                this.exception(ex);
                this.processedDecr();
                this.getInsertList().clear();
            } else {
                throw ex;
            }
        }
    }

    /**
     * 执行建对象定义，定义中可能包含建表、注释、索引等多条语句
     *
     * @param definition 创建定义
     */
    private void executeDefinition(String definition) {
        for (String sql : ShellIrisUtil.splitSqlBatches(definition)) {
            this.targetClient.executeSqlSimple(this.targetDbName, this.targetSchema, sql);
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) {
        try {
            int result = this.targetClient.insertBatch(this.targetDbName, this.targetSchema, list, parallel);
            this.processedIncr(result);
        } catch (Exception ex) {
            this.processedDecr(list.size());
            throw ex;
        }
    }

    /**
     * 获取来源客户端
     *
     * @return 来源客户端
     */
    public ShellIrisClient getSourceClient() {
        return sourceClient;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellIrisClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 获取目标客户端
     *
     * @return 目标客户端
     */
    public ShellIrisClient getTargetClient() {
        return targetClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellIrisClient targetClient) {
        this.targetClient = targetClient;
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public List<DBDataTransportObject> getViews() {
        return views;
    }

    /**
     * 设置视图列表
     *
     * @param views 视图列表
     */
    public void setViews(List<DBDataTransportObject> views) {
        this.views = views;
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public List<DBDataTransportObject> getTables() {
        return tables;
    }

    /**
     * 设置表列表
     *
     * @param tables 表列表
     */
    public void setTables(List<DBDataTransportObject> tables) {
        this.tables = tables;
    }

    /**
     * 获取Types
     *
     * @return 获取到的Types
     */
    public List<DBDataTransportObject> getTypes() {
        return types;
    }

    /**
     * 设置Types
     *
     * @param types 参数
     */
    public void setTypes(List<DBDataTransportObject> types) {
        this.types = types;
    }

    /**
     * 判断是否应当Transport类型
     *
     * @param name 名称
     * @return 是否满足条件
     */
    private boolean shouldTransportType(String name) {
        return ShellDataTransportSelection.contains(this.types, name);
    }

    /**
     * 获取触发器列表
     *
     * @return 触发器列表
     */
    public List<DBDataTransportObject> getTriggers() {
        return triggers;
    }

    /**
     * 设置触发器列表
     *
     * @param triggers 触发器列表
     */
    public void setTriggers(List<DBDataTransportObject> triggers) {
        this.triggers = triggers;
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public List<DBDataTransportObject> getFunctions() {
        return functions;
    }

    /**
     * 设置函数列表
     *
     * @param functions 函数列表
     */
    public void setFunctions(List<DBDataTransportObject> functions) {
        this.functions = functions;
    }

    /**
     * 获取过程列表
     *
     * @return 过程列表
     */
    public List<DBDataTransportObject> getProcedures() {
        return procedures;
    }

    /**
     * 设置过程列表
     *
     * @param procedures 过程列表
     */
    public void setProcedures(List<DBDataTransportObject> procedures) {
        this.procedures = procedures;
    }

    /**
     * 获取Sequences
     *
     * @return 获取到的Sequences
     */
    public List<DBDataTransportObject> getSequences() {
        return sequences;
    }

    /**
     * 设置Sequences
     *
     * @param sequences 参数
     */
    public void setSequences(List<DBDataTransportObject> sequences) {
        this.sequences = sequences;
    }

    @Override
    public boolean enableParallel() {
        return false;
    }
}
