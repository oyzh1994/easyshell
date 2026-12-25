package cn.oyzh.easyshell.data.polardbx.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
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
import cn.oyzh.fx.db.param.DBFunctionSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxHelper;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordPrimaryKey;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;

import java.util.List;

/**
 * Polardbx数据传输处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbxDataTransportHandler extends DBDataTransportHandler<String> {

    /**
     * 来源客户端
     */
    protected ShellPolardbxClient sourceClient;

    /**
     * 目标客户端
     */
    protected ShellPolardbxClient targetClient;

    /**
     * 视图
     */
    protected List<DBDataTransportObject> views;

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
     * 构造 Polardbx数据传输处理器
     */
    public ShellPolardbxDataTransportHandler() {
        super(DBDialect.POLARDBX);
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
            this.targetClient.setForeignKeyChecks(this.targetDatabase, true);
        } catch (Exception ex) {
            // 遵循页面「遇到错误时继续」开关，不能在处理器内部强制吞掉错误。
            this.handleFailure(ex, this.isContinueWithErrors());
        } finally {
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
                List<PolardbxColumn> columns = this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceDatabase, this.sourceDatabase, tableName));
                DBColumns<PolardbxColumn> dbColumns = new DBColumns<>(columns);
                long start = 0;
                while (true) {
                    this.checkInterrupt();
                    try {
                        DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param = new DBRecordSelectParam<>(this.sourceDatabase, null);
                        param.setStart(start);
                        param.setReadonly(true);
                        param.setTableName(tableName);
                        param.setDbName(this.sourceDatabase);
                        param.setLimit((long) this.selectLimit);
                        List<PolardbxRecord> records = this.sourceClient.selectRecords(param);
                        if (CollectionUtil.isEmpty(records)) {
                            break;
                        }
                        List<String> list = ShellPolardbxDataUtil.toInsertSql(dbColumns, records);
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
     * 传输函数
     *
     * @param functionName 函数名称
     * @throws InterruptedException 异常
     */
    private void transportFunction(String functionName) throws Exception {
        try {
            this.checkInterrupt();
            // 先读取源函数定义，再做目标端删除：PolarDB-X 的函数是实例级对象，
            // 源/目标若在同一实例，目标端的删除会直接删掉源函数，导致后续 SHOW CREATE 报 ERR_UDF_NOT_FOUND
            DBFunction functionTarget = new DBFunctionBase(this.sourceClient.getDialect());
            functionTarget.setDbName(this.sourceDatabase);
            functionTarget.setSchema(null);
            functionTarget.setName(functionName);
            String createFunction = this.sourceClient.showCreateFunction(functionTarget);
            if (StringUtil.isBlank(createFunction)) {
                this.message("Skip Function " + functionName + " (no DDL in source catalog)");
                this.processedIncr();
                return;
            }
            // PolarDB-X 的 SHOW CREATE FUNCTION 带源库限定名，去掉后才能落到目标库
            createFunction = ShellPolardbxHelper.unqualifyRoutineDdl(createFunction);
            // 目标端已存在相同定义时无需重建：同实例的 PolarDB-X 函数在源库和目标库本就是同一个对象
            if (this.sameFunctionExistsOnTarget(functionName, createFunction)) {
                this.message("Skip Function " + functionName + " (same definition exists on target)");
                this.processedIncr();
                return;
            }

            // 删除函数
            this.targetClient.dropFunctionIfExists(this.targetClient.function(this.targetDatabase, null, functionName));
            this.message("Drop Function " + functionName);
            this.processedIncr();

            // 创建函数
            this.targetClient.executeSqlSimple(this.targetDatabase, null, createFunction);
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
     * 目标端是否已存在与源端定义相同的函数
     *
     * @param functionName 函数名称
     * @param sourceDdl    已在源端读取的函数 DDL
     * @return 是否已存在相同定义
     */
    private boolean sameFunctionExistsOnTarget(String functionName, String sourceDdl) {
        try {
            DBFunctionSelectParam param = new DBFunctionSelectParam(this.targetDatabase, null, functionName);
            if (this.targetClient.selectFunction(param) == null) {
                return false;
            }
            String targetDdl = this.targetClient.showCreateFunction(
                    this.targetClient.function(this.targetDatabase, null, functionName));
            return ShellPolardbxHelper.sameRoutineDdl(sourceDdl, targetDdl);
        } catch (Exception ex) {
            // 目标端函数无法读取时按原有流程尝试删除并重建
            return false;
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
            // PolarDB-X 的 SHOW CREATE PROCEDURE 带源库限定名，去掉后才能落到目标库
            String createView = ShellPolardbxHelper.unqualifyRoutineDdl(this.sourceClient.showCreateProcedure(procedureTarget));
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
    public ShellPolardbxClient getSourceClient() {
        return sourceClient;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellPolardbxClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 获取目标客户端
     *
     * @return 目标客户端
     */
    public ShellPolardbxClient getTargetClient() {
        return targetClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellPolardbxClient targetClient) {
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
