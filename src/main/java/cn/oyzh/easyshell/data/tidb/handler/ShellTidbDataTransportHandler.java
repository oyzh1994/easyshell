package cn.oyzh.easyshell.data.tidb.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.event.DBEventBase;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.routine.DBProcedureBase;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBFunctionBase;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.tidb.object.TidbRecord;
import cn.oyzh.easyshell.tidb.object.TidbRecordPrimaryKey;
import cn.oyzh.easyshell.util.tidb.ShellTidbDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.sequence.DBSequenceBase;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;

import java.util.List;

/**
 * Tidb数据传输处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellTidbDataTransportHandler extends DBDataTransportHandler<String> {

    /**
     * 来源客户端
     */
    protected ShellTidbClient sourceClient;

    /**
     * 目标客户端
     */
    protected ShellTidbClient targetClient;

    /**
     * 视图
     */
    protected List<DBDataTransportObject> views;

    /**
     * 序列
     */
    protected List<DBDataTransportObject> sequences;

    /**
     * 表
     */
    protected List<DBDataTransportObject> tables;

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
     * 事件
     */
    protected List<DBDataTransportObject> events;

    /**
     * 构造 Tidb数据传输处理器
     */
    public ShellTidbDataTransportHandler() {
        super(DBDialect.TIDB);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        try {
            // 传输期间关闭外键检查，避免父子表顺序造成约束冲突
            this.targetClient.setForeignKeyChecks(this.targetDatabase, false);
            if (CollectionUtil.isNotEmpty(this.tables)) {
                for (DBDataTransportObject table : this.tables) {
                    this.transportTable(table.getName());
                }
            }
            if (CollectionUtil.isNotEmpty(this.views)) {
                for (DBDataTransportObject view : this.views) {
                    this.transportView(view.getName());
                }
            }
            if (CollectionUtil.isNotEmpty(this.sequences)) {
                for (DBDataTransportObject sequence : this.sequences) {
                    this.transportSequence(sequence.getName());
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
            if (CollectionUtil.isNotEmpty(this.events)) {
                for (DBDataTransportObject event : this.events) {
                    this.transportEvent(event.getName());
                }
            }
        } catch (Exception ex) {
            // 遵循页面「遇到错误时继续」开关，不能在处理器内部强制吞掉错误。
            this.handleFailure(ex, this.isContinueWithErrors());
        } finally {
            try {
                this.targetClient.setForeignKeyChecks(this.targetDatabase, true);
            } catch (Exception ignored) {
            }
            this.message("Transport Finished");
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
            // 删除表
            this.targetClient.dropTableIfExists(this.targetClient.table(this.targetDatabase, null, tableName));
            this.message("Drop Table " + tableName);
            this.processedIncr();

            // 创建表
            DBTable tableTarget = new DBTableBase(this.sourceClient.getDialect());
            tableTarget.setDbName(this.sourceDatabase);
            tableTarget.setSchema(null);
            tableTarget.setName(tableName);
            String createTable = this.sourceClient.showCreateTable(tableTarget);
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createTable);
            this.message("Create Table " + tableName);
            this.processedIncr();

            // 传输表数据
            if (this.dataType == 0) {
                this.message("Transport Table " + tableName + " Starting");
                List<TidbColumn> columns = this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceDatabase, this.sourceDatabase, tableName));
                DBColumns<TidbColumn> dbColumns = new DBColumns<>(columns);
                long start = 0;
                while (true) {
                    this.checkInterrupt();
                    try {
                        DBRecordSelectParam<TidbColumn, TidbRecordPrimaryKey> param = new DBRecordSelectParam<>(this.sourceDatabase, null);
                        param.setStart(start);
                        param.setReadonly(true);
                        param.setTableName(tableName);
                        param.setDbName(this.sourceDatabase);
                        param.setLimit((long) this.selectLimit);
                        List<TidbRecord> records = this.sourceClient.selectRecords(param);
                        if (CollectionUtil.isEmpty(records)) {
                            break;
                        }
                        List<String> list = ShellTidbDataUtil.toInsertSql(dbColumns, records);
                        this.addInsert(list);
                        start += this.selectLimit;
                        this.processed(0);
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
                // 收尾批量插入
                this.doBatchInsert();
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
     * 传输视图
     *
     * @param viewName 视图名称
     * @throws InterruptedException 异常
     */
    private void transportView(String viewName) throws Exception {
        try {
            this.checkInterrupt();
            // 删除视图
            this.targetClient.dropViewIfExists(this.targetClient.view(this.targetDatabase, null, viewName));
            this.message("Drop View " + viewName);
            this.processedIncr();

            // 创建视图
            DBView viewTarget = new DBViewBase(this.sourceClient.getDialect());
            viewTarget.setDbName(this.sourceDatabase);
            viewTarget.setSchema(null);
            viewTarget.setName(viewName);
            String createView = this.sourceClient.showCreateView(viewTarget);
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createView);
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
     * 传输序列
     *
     * @param sequenceName 序列名称
     * @throws Exception 异常
     */
    private void transportSequence(String sequenceName) throws Exception {
        try {
            this.checkInterrupt();
            this.targetClient.dropSequenceIfExists(
                    this.targetClient.sequence(this.targetDatabase, null, sequenceName));
            this.message("Drop Sequence " + sequenceName);
            this.processedIncr();
            DBSequence sequence = new DBSequenceBase(this.sourceClient.getDialect());
            sequence.setDbName(this.sourceDatabase);
            sequence.setSchema(null);
            sequence.setName(sequenceName);
            String createSql = this.sourceClient.showCreateSequence(sequence);
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createSql);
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
     * 传输函数
     *
     * @param functionName 函数名称
     * @throws InterruptedException 异常
     */
    private void transportFunction(String functionName) throws Exception {
        try {
            this.checkInterrupt();
            // 删除函数
            this.targetClient.dropFunctionIfExists(this.targetClient.function(this.targetDatabase, null, functionName));
            this.message("Drop Function " + functionName);
            this.processedIncr();

            // 创建函数
            DBFunction functionTarget = new DBFunctionBase(this.sourceClient.getDialect());
            functionTarget.setDbName(this.sourceDatabase);
            functionTarget.setSchema(null);
            functionTarget.setName(functionName);
            String createView = this.sourceClient.showCreateFunction(functionTarget);
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createView);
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
            this.targetClient.dropProcedureIfExists(this.targetClient.procedure(this.targetDatabase, null, procedureName));
            this.message("Drop Procedure " + procedureName);
            this.processedIncr();

            // 创建过程
            DBProcedure procedureTarget = new DBProcedureBase(this.sourceClient.getDialect());
            procedureTarget.setDbName(this.sourceDatabase);
            procedureTarget.setSchema(null);
            procedureTarget.setName(procedureName);
            String createView = this.sourceClient.showCreateProcedure(procedureTarget);
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createView);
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
            this.targetClient.dropTriggerIfExists(this.targetClient.trigger(this.targetDatabase, null, triggerName));
            this.message("Drop Trigger " + triggerName);
            this.processedIncr();

            // 创建触发器
            DBTrigger triggerTarget = new DBTriggerBase(this.sourceClient.getDialect());
            triggerTarget.setDbName(this.sourceDatabase);
            triggerTarget.setSchema(null);
            triggerTarget.setName(triggerName);
            String createView = this.sourceClient.showCreateTrigger(triggerTarget);
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createView);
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
     * 传输事件
     *
     * @param eventName 事件名称
     * @throws InterruptedException 异常
     */
    private void transportEvent(String eventName) throws Exception {
        try {
            this.checkInterrupt();
            // 删除事件
            this.targetClient.dropEventIfExists(this.targetClient.event(this.targetDatabase, null, eventName));
            this.message("Drop Event " + eventName);
            this.processedIncr();

            // 创建事件
            DBEvent eventTarget = new DBEventBase(this.sourceClient.getDialect());
            eventTarget.setDbName(this.sourceDatabase);
            eventTarget.setSchema(null);
            eventTarget.setName(eventName);
            String createEvent = this.sourceClient.showCreateEvent(eventTarget);
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createEvent);
            this.message("Create Event " + eventName);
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

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) {
        try {
            int result = this.targetClient.insertBatch(this.targetDatabase, null, list, parallel);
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
    public ShellTidbClient getSourceClient() {
        return sourceClient;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellTidbClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 获取目标客户端
     *
     * @return 目标客户端
     */
    public ShellTidbClient getTargetClient() {
        return targetClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellTidbClient targetClient) {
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
     * 获取序列列表
     *
     * @return 序列列表
     */
    public List<DBDataTransportObject> getSequences() {
        return sequences;
    }

    /**
     * 设置序列列表
     *
     * @param sequences 序列列表
     */
    public void setSequences(List<DBDataTransportObject> sequences) {
        this.sequences = sequences;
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
     * 获取事件列表
     *
     * @return 事件列表
     */
    public List<DBDataTransportObject> getEvents() {
        return events;
    }

    /**
     * 设置事件列表
     *
     * @param events 事件列表
     */
    public void setEvents(List<DBDataTransportObject> events) {
        this.events = events;
    }
}
