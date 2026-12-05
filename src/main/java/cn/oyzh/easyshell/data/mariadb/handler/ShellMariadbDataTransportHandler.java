package cn.oyzh.easyshell.data.mariadb.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.DBEventBase;
import cn.oyzh.fx.db.DBEvent;
import cn.oyzh.fx.db.DBTriggerBase;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBProcedureBase;
import cn.oyzh.fx.db.DBProcedure;
import cn.oyzh.fx.db.DBFunctionBase;
import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.db.DBViewBase;
import cn.oyzh.fx.db.DBView;
import cn.oyzh.fx.db.DBTableBase;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.easyshell.mariadb.record.MariadbRecord;
import cn.oyzh.easyshell.mariadb.record.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Mariadb数据传输处理器
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellMariadbDataTransportHandler extends DBDataTransportHandler<String> {

    /**
     * 来源客户端
     */
    protected ShellMariadbClient sourceClient;

    /**
     * 目标客户端
     */
    protected ShellMariadbClient targetClient;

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
     * 构造 Mariadb数据传输处理器
     */
    public ShellMariadbDataTransportHandler() {
        super(DBDialect.MARIADB);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        try {
            this.targetClient.executeSqlSimple(this.targetDatabase, null, "SET FOREIGN_KEY_CHECKS = 0;");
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
            this.targetClient.executeSqlSimple(this.targetDatabase, null, "SET FOREIGN_KEY_CHECKS = 1;");
        } catch (Exception ex) {
            this.handleFailure(ex, true);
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
            String dropTable = "DROP TABLE IF EXISTS " + DBUtil.wrap(tableName, DBDialect.MARIADB) + ";";
            this.targetClient.executeSqlSimple(this.targetDatabase, null, dropTable);
            this.message("Drop Table " + tableName);
            this.processedIncr();

            // 创建表
            DBTable tableTarget = new DBTableBase();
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
                List<MariadbColumn> columns = this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceDatabase, this.sourceDatabase, tableName));
                DBColumns<MariadbColumn> dbColumns = new DBColumns<>(columns);
                long start = 0;
                while (true) {
                    this.checkInterrupt();
                    try {
                        DBRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> param = new DBRecordSelectParam<>(this.sourceDatabase, null);
                        param.setStart(start);
                        param.setReadonly(true);
                        param.setTableName(tableName);
                        param.setDbName(this.sourceDatabase);
                        param.setLimit((long) this.selectLimit);
                        List<MariadbRecord> records = this.sourceClient.selectRecords(param);
                        if (CollectionUtil.isEmpty(records)) {
                            break;
                        }
                        List<String> list = ShellMariadbDataUtil.toInsertSql(dbColumns, records);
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
            String dropTable = "DROP VIEW IF EXISTS " + DBUtil.wrap(viewName, DBDialect.MARIADB) + ";";
            this.targetClient.executeSqlSimple(this.targetDatabase, null, dropTable);
            this.message("Drop View " + viewName);
            this.processedIncr();

            // 创建视图
            DBView viewTarget = new DBViewBase();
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
            // 删除函数
            String dropTable = "DROP FUNCTION IF EXISTS " + DBUtil.wrap(functionName, DBDialect.MARIADB) + ";";
            this.targetClient.executeSqlSimple(this.targetDatabase, null, dropTable);
            this.message("Drop Function " + functionName);
            this.processedIncr();

            // 创建函数
            DBFunction functionTarget = new DBFunctionBase();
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
            String dropTable = "DROP PROCEDURE IF EXISTS " + DBUtil.wrap(procedureName, DBDialect.MARIADB) + ";";
            this.targetClient.executeSqlSimple(this.targetDatabase, null, dropTable);
            this.message("Drop Procedure " + procedureName);
            this.processedIncr();

            // 创建过程
            DBProcedure procedureTarget = new DBProcedureBase();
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
            String dropTable = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(triggerName, DBDialect.MARIADB) + ";";
            this.targetClient.executeSqlSimple(this.targetDatabase, null, dropTable);
            this.message("Drop Trigger " + triggerName);
            this.processedIncr();

            // 创建触发器
            DBTrigger triggerTarget = new DBTriggerBase();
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
            String dropTable = "DROP EVENT IF EXISTS " + DBUtil.wrap(eventName, DBDialect.MARIADB) + ";";
            this.targetClient.executeSqlSimple(this.targetDatabase, null, dropTable);
            this.message("Drop Event " + eventName);
            this.processedIncr();

            // 创建事件
            DBEvent eventTarget = new DBEventBase();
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
    public ShellMariadbClient getSourceClient() {
        return sourceClient;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellMariadbClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 获取目标客户端
     *
     * @return 目标客户端
     */
    public ShellMariadbClient getTargetClient() {
        return targetClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellMariadbClient targetClient) {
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
