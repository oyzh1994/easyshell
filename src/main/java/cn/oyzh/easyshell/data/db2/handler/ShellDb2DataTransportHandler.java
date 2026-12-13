package cn.oyzh.easyshell.data.db2.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataTransportSelection;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2TypeDefinition;
import cn.oyzh.easyshell.util.db2.ShellDb2Util;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBFunctionBase;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBProcedureBase;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.sequence.DBSequenceBase;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.record.DBRecordData;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBObjectParam;

/**
 * Db2数据传输处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2DataTransportHandler extends DBDataTransportHandler<String> {

    /**
     * 来源客户端
     */
    protected ShellDb2Client sourceClient;

    /**
     * 目标客户端
     */
    protected ShellDb2Client targetClient;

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
     * 构造 Db2数据传输处理器
     */
    public ShellDb2DataTransportHandler() {
        super(DBDialect.DB2);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        try {
            if (!this.targetClient.existSchema(this.targetSchema)) {
                String container = this.targetClient.selectCurrentContainer();
                this.message("Target schema \"" + this.targetSchema + "\" does not exist in the current connection"
                        + (StringUtil.isBlank(container) ? "" : " (container: " + container + ")")
                        + ". Please check the connection Service Name (PDB) and reconnect before transporting.");
                return;
            }
            // 目标用户可能已被删除重建，丢弃缓存会话，避免 ORA-23362/ORA-01129
            this.targetClient.resetSchemaConnection(this.targetSchema);
            if (this.needTransportTypes() && !this.transportTypes()) {
                return;
            }
            if (CollectionUtil.isNotEmpty(this.tables)) {
                // 全部表
                List<Db2Table> allTables = new ArrayList<>();
                for (DBDataTransportObject t : this.tables) {
                    Db2Table table = new Db2Table();
                    table.setName(t.getName());
                    table.setSchema(this.sourceSchema);
                    allTables.add(table);
                }
                // 按外键依赖排序，父表在前
                this.message("sort tables");
                ShellDb2Util.sortTablesInHandler(allTables, this.sourceClient, this);
                for (Db2Table table : allTables) {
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
            if (CollectionUtil.isNotEmpty(this.sequences)) {
                for (DBDataTransportObject sequence : this.sequences) {
                    if (isSystemGeneratedSequence(sequence.getName())) {
                        this.message("Skip System Sequence " + sequence.getName());
                        continue;
                    }
                    this.transportSequence(sequence.getName());
                }
            }
            if (CollectionUtil.isNotEmpty(this.triggers)) {
                for (DBDataTransportObject trigger : this.triggers) {
                    this.transportTrigger(trigger.getName());
                }
            }
        } catch (Exception ex) {
            // 遵循页面「遇到错误时继续」开关，不能在处理器内部强制吞掉错误。
            this.handleFailure(ex, this.isContinueWithErrors());
        } finally {
            this.message("Transport Finished");
        }
    }

    /**
     * 判断是否needTransportTypes
     *
     * @return 是否满足条件
     * @throws Exception 异常
     */
    private boolean needTransportTypes() throws Exception {
        if (this.types != null) {
            return !this.types.isEmpty();
        }
        if (CollectionUtil.isEmpty(this.tables)) {
            return CollectionUtil.isNotEmpty(this.views)
                    || CollectionUtil.isNotEmpty(this.functions)
                    || CollectionUtil.isNotEmpty(this.procedures)
                    || CollectionUtil.isNotEmpty(this.triggers);
        }
        for (DBDataTransportObject table : this.tables) {
            try {
                List<Db2Column> columns = this.sourceClient.selectColumns(
                        new DBColumnSelectParam(this.sourceSchema, this.sourceSchema, table.getName()));
                for (Db2Column column : columns) {
                    if (column.isObjectType() || column.isCollectionType()) {
                        return true;
                    }
                }
            } catch (Exception ex) {
                this.handleFailure(ex, true);
            }
        }
        return false;
    }

    /**
     * 传输用户自定义类型；类型必须先于依赖它的表、视图和存储程序创建。
     *
     * @throws Exception 异常
     */
    private boolean transportTypes() throws Exception {
        List<Db2TypeDefinition> types = this.sourceClient.selectTypes(new DBTypeSelectParam(null, this.sourceSchema));
        if (CollectionUtil.isEmpty(types)) {
            return true;
        }
        if (!this.targetClient.hasCreateTypePrivilege()) {
            this.message("Target schema \"" + this.targetSchema + "\" needs the CREATE TYPE privilege."
                    + " Please ask a DBA to run: GRANT CREATE TYPE TO \"" + this.targetSchema + "\";");
            return false;
        }
        for (Db2TypeDefinition type : types) {
            if (!this.shouldTransportType(type.getName())) {
                continue;
            }
            this.checkInterrupt();
            this.dropTargetType(type.getName());
            String createDefinition = ShellDb2Util.removeSchema(
                    type.getCreateDefinition(), this.sourceSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
            this.message("Create Type " + type.getName());
            if (StringUtil.isNotBlank(type.getBodyDefinition())) {
                String bodyDefinition = ShellDb2Util.removeSchema(
                        type.getBodyDefinition(), this.sourceSchema);
                this.targetClient.executeSqlSimple(null, this.targetSchema, bodyDefinition);
                this.message("Create Type Body " + type.getName());
            }
            this.processedIncr();
        }
        return true;
    }

    /**
     * 执行drop目标类型处理
     *
     * @param typeName 类型名称
     * @throws Exception 异常
     */
    private void dropTargetType(String typeName) throws Exception {
        if (this.targetClient.existObject(this.targetSchema, typeName, "TYPE")) {
            var dropType = this.targetClient.type(null, this.targetSchema, typeName);
            dropType.setObjectType("TYPE");
            dropType.setCascade(false);
            this.targetClient.dropTypeIfExists(dropType);
            this.message("Drop Type " + typeName);
        } else {
            this.message("Skip Drop Type " + typeName);
        }
        this.processedIncr();
    }

    /**
     * 判断是否为SystemGeneratedSequence
     *
     * @param sequenceName sequence名称
     * @return 是否满足条件
     */
    private static boolean isSystemGeneratedSequence(String sequenceName) {
        return sequenceName != null && sequenceName.startsWith("ISEQ$$_");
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
            // 删除表
            this.dropTargetObject("TABLE", tableName, "Table");

            // 创建表
            DBTable tableTarget = new DBTableBase(this.sourceClient.getDialect());
            tableTarget.setDbName(null);
            tableTarget.setSchema(this.sourceSchema);
            tableTarget.setName(tableName);
            String createDefinition = this.sourceClient.showCreateTable(tableTarget);
            // TODO: 去除特定架构
            //            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellDb2Util.removeSchema(createDefinition, this.sourceSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
            this.message("Create Table " + tableName);
            this.processedIncr();

            // 建表 DDL 不含普通索引，必须单独搬运，否则目标表丢索引
            this.transportIndexes(tableName);

            // 传输表数据
            if (this.dataType == 0) {
                this.message("Transport Table " + tableName + " Starting");
                DBColumns<Db2Column> columns = new DBColumns<>(this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceSchema, this.sourceSchema, tableName)));
                DBColumns<Db2Column> targetColumns = new DBColumns<>(this.targetClient.selectColumns(
                        new DBColumnSelectParam(this.targetSchema, this.targetSchema, tableName)));
                long start = 0;
                while (true) {
                    this.checkInterrupt();
                    try {
                        DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.sourceSchema);
                        param.setStart(start);
                        param.setReadonly(true);
                        param.setTableName(tableName);
                        param.setSchema(this.sourceSchema);
                        param.setLimit((long) this.selectLimit);
                        param.setColumns(columns);
                        List<Db2Record> records = this.sourceClient.selectRecords(param);
                        if (CollectionUtil.isEmpty(records)) {
                            break;
                        }
                        for (Db2Record record : records) {
                            try {
                                this.transportRecord(tableName, targetColumns, record);
                            } catch (Exception ex) {
                                this.handleFailure(ex, this.isContinueWithErrors());
                            }
                        }
                        start += this.selectLimit;
                    } catch (Exception ex) {
                        this.handleFailure(ex, this.isContinueWithErrors());
                        break;
                    }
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
     * 传输表上的普通索引。
     *
     * <p>主键与唯一约束的支撑索引已经由建表 DDL 的约束子句创建，
     * 因此只搬运 {@code selectPlainIndexNames} 返回的用户索引。</p>
     *
     * @param tableName 表名称
     * @throws InterruptedException 异常
     */
    private void transportIndexes(String tableName) throws InterruptedException {
        for (String indexName : this.sourceClient.selectPlainIndexNames(null, this.sourceSchema, tableName)) {
            this.checkInterrupt();
            String definition = this.sourceClient.selectIndexDefinition(this.sourceClient.index(null, this.sourceSchema, indexName));
            if (StringUtil.isBlank(definition)) {
                this.message("Skip Index " + indexName + " without definition");
                continue;
            }
            definition = ShellDb2Util.removeSchema(definition, this.sourceSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, definition);
            this.message("Create Index " + indexName);
            this.processedIncr();
        }
    }

    /**
     * 通过客户端新增入口传输单条记录，确保LOB、复杂类型和特殊标量使用真实参数绑定。
     *
     * @param tableName 表名称
     * @param targetColumns 目标Columns
     * @param sourceRecord 来源记录
     */
    private void transportRecord(String tableName, DBColumns<Db2Column> targetColumns,
                                 Db2Record sourceRecord) {
        DBRecordData data = new DBRecordData();
        for (Db2Column column : targetColumns) {
            if (column.isDmlWritable()) {
                data.put(column, sourceRecord.getValue(column.getName()));
            }
        }
        DBRecordInsertParam<?> param = new DBRecordInsertParam<>(this.dbName, this.targetSchema);
        param.setSchema(this.targetSchema);
        param.setTableName(tableName);
        param.setRecord(data);
        this.targetClient.insertRecord(param);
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
            // 删除视图
            this.dropTargetObject("VIEW", viewName, "View");

            // 创建视图
            DBView viewTarget = new DBViewBase(this.sourceClient.getDialect());
            viewTarget.setDbName(null);
            viewTarget.setSchema(this.sourceSchema);
            viewTarget.setName(viewName);
            String createDefinition = this.sourceClient.showCreateView(viewTarget);
            // TODO: 去除特定架构
            //            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellDb2Util.removeSchema(createDefinition, this.sourceSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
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
            // 创建函数
            DBFunction functionTarget = new DBFunctionBase(this.sourceClient.getDialect());
            functionTarget.setDbName(null);
            functionTarget.setSchema(this.sourceSchema);
            functionTarget.setName(functionName);
            String createDefinition = this.sourceClient.showCreateFunction(functionTarget);
            // TODO: 去除特定架构
            //            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellDb2Util.removeSchema(createDefinition, this.sourceSchema);

            // 删除函数
            this.dropTargetObject("FUNCTION", functionName, "Function");

            // 创建函数
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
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
            // 删除过程
            this.dropTargetObject("PROCEDURE", procedureName, "Procedure");

            // 创建过程
            DBProcedure procedureTarget = new DBProcedureBase(this.sourceClient.getDialect());
            procedureTarget.setDbName(null);
            procedureTarget.setSchema(this.sourceSchema);
            procedureTarget.setName(procedureName);
            String createDefinition = this.sourceClient.showCreateProcedure(procedureTarget);
            // TODO: 去除特定架构
            //            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellDb2Util.removeSchema(createDefinition, this.sourceSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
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
            // 删除触发器
            this.dropTargetObject("TRIGGER", triggerName, "Trigger");

            // 创建触发器
            DBTrigger triggerTarget = new DBTriggerBase(this.sourceClient.getDialect());
            triggerTarget.setDbName(null);
            triggerTarget.setSchema(this.sourceSchema);
            triggerTarget.setName(triggerName);
            String createDefinition = this.sourceClient.showCreateTrigger(triggerTarget);
            // TODO: 去除特定架构
            //            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellDb2Util.removeSchema(createDefinition, this.sourceSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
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
            // 删除触发器
            this.dropTargetObject("SEQUENCE", sequenceName, "Sequence");

            // 创建触发器
            DBSequence sequenceTarget = new DBSequenceBase(this.sourceClient.getDialect());
            sequenceTarget.setDbName(null);
            sequenceTarget.setSchema(this.sourceSchema);
            sequenceTarget.setName(sequenceName);
            String createDefinition = this.sourceClient.showCreateSequence(sequenceTarget);
            // TODO: 去除特定架构
            //            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellDb2Util.removeSchema(createDefinition, this.sourceSchema);
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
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
     * 执行drop目标对象处理
     *
     * @param objectType 对象类型
     * @param objectName 对象名称
     * @param objectLabel 对象Label
     * @throws Exception 异常
     */
    private void dropTargetObject(String objectType, String objectName, String objectLabel) throws Exception {
        if (this.targetClient.existObject(this.targetSchema, objectName, objectType)) {
            this.targetClient.dropObjectIfExists(new DBObjectParam(null, this.targetSchema, objectName, objectType, false));
            this.message("Drop " + objectLabel + " " + objectName);
        } else {
            this.message("Skip Drop " + objectLabel + " " + objectName);
        }
        // 删除只是创建前的准备步骤，不能计入传输成功，否则创建失败时进度仍会显示成功
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) {
        try {
            int result = this.targetClient.insertBatch(this.getTargetDatabase(), this.getTargetSchema(), list, parallel);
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
    public ShellDb2Client getSourceClient() {
        return sourceClient;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellDb2Client sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 获取目标客户端
     *
     * @return 目标客户端
     */
    public ShellDb2Client getTargetClient() {
        return targetClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellDb2Client targetClient) {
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

