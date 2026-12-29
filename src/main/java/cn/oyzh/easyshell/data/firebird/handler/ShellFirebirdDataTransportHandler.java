package cn.oyzh.easyshell.data.firebird.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.object.FirebirdForeignKey;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.sequence.DBSequenceBase;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.routine.DBProcedureBase;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBFunctionBase;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.view.DBViewBase;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTableBase;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.easyshell.firebird.object.FirebirdTypeDefinition;
import cn.oyzh.easyshell.db.data.ShellDataTransportSelection;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdDataUtil;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.param.DBTableIdentityParam;

/**
 * Firebird数据传输处理器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdDataTransportHandler extends DBDataTransportHandler<String> {

    /**
     * 来源客户端
     */
    protected ShellFirebirdClient sourceClient;

    /**
     * 目标客户端
     */
    protected ShellFirebirdClient targetClient;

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
     * 构造 Firebird数据传输处理器
     */
    public ShellFirebirdDataTransportHandler() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        try {
            if (this.types != null
                    || CollectionUtil.isNotEmpty(this.tables)
                    || CollectionUtil.isNotEmpty(this.views)
                    || CollectionUtil.isNotEmpty(this.functions)
                    || CollectionUtil.isNotEmpty(this.procedures)
                    || CollectionUtil.isNotEmpty(this.triggers)) {
                this.transportTypes();
            }
            if (CollectionUtil.isNotEmpty(this.tables)) {
                // 全部表
                List<FirebirdTable> allTables = new ArrayList<>();
                for (DBDataTransportObject t : this.tables) {
                    FirebirdTable table = new FirebirdTable();
                    table.setName(t.getName());
                    table.setSchema(this.sourceSchema);
                    allTables.add(table);
                }
                // 按外键依赖排序，父表在前
                this.message("sort tables");
                ShellFirebirdUtil.sortTablesInHandler(allTables, this.sourceClient, this);
                for (FirebirdTable table : allTables) {
                    this.transportTable(table.getName());
                }
                //// 传输表实际业务
                //ShellFirebirdUtil.sortTablesByCallback(this.sourceClient, allTables, (ExceptionConsumer<FirebirdTable>) t -> {
                //    this.transportTable(t.getName());
                //});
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
            if (CollectionUtil.isNotEmpty(this.sequences)) {
                for (DBDataTransportObject sequence : this.sequences) {
                    this.transportSequence(sequence.getName());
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
     * 传输用户自定义类型；类型必须先于依赖它的表、视图和存储程序创建。
     *
     * @throws Exception 异常
     */
    private void transportTypes() throws Exception {
        List<FirebirdTypeDefinition> types = this.sourceClient.selectTypes(new DBTypeSelectParam(null, this.sourceSchema));
        if (CollectionUtil.isEmpty(types)) {
            return;
        }
        for (FirebirdTypeDefinition type : types) {
            if (!this.shouldTransportType(type.getName())) {
                continue;
            }
            this.checkInterrupt();
            String createDefinition = ShellFirebirdUtil.removeSchema(
                    type.getCreateDefinition(), this.sourceSchema);
            if (StringUtil.isBlank(createDefinition)) {
                continue;
            }
            this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
            this.message("Create Type " + type.getName());
            this.processedIncr();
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
            this.targetClient.dropTableIfExists(this.targetClient.table(null, this.targetSchema, tableName));
            this.message("Drop Table " + tableName);
            this.processedIncr();

            // 创建表
            DBTable tableTarget = new DBTableBase(this.sourceClient.getDialect());
            tableTarget.setDbName(null);
            tableTarget.setSchema(this.sourceSchema);
            tableTarget.setName(tableName);
            String createDefinition = this.sourceClient.showCreateTable(tableTarget);
            // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
//            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellFirebirdUtil.removeSchema(createDefinition,this.sourceSchema);
            for (String sql : createDefinition.split(";\\s*\\n")) {
                String statement = sql.trim();
                if (!statement.isEmpty()) {
                    this.targetClient.executeSqlSimple(null, this.targetSchema, statement);
                }
            }
            this.message("Create Table " + tableName);
            this.processedIncr();

            // 传输表数据
            if (this.dataType == 0) {
                this.message("Transport Table " + tableName + " Starting");
                DBColumns<FirebirdColumn> columns = new DBColumns<>(this.sourceClient.selectColumns(new DBColumnSelectParam(this.sourceSchema, this.sourceSchema, tableName)));
                boolean hasIdentity = columns.hasAutoIncrement() && !StringUtil.containsIgnoreCase(createDefinition, " AUTO_INCREMENT ");
                // 【修复】达梦自引用外键由语句级触发器 SREF_CON_TRIG..._AS 校验：SELECT * 无 ORDER BY
                // 按索引顺序返回，子行可能先于父行落入 insertBatch，报 -2672「违反引用约束」。
                // 传输前临时禁用自引用约束，数据全部落盘后再启用（数据完整时启用校验通过）。
                // 非自引用外键由表级依赖排序保证父表先传，无需处理。
                List<FirebirdForeignKey> selfRefConstraints = ShellFirebirdUtil.selectSelfReferenceConstraints(
                        this.targetClient, this.targetSchema, tableName);
                boolean selfRefDisabled = false;
                try {
                    if (CollectionUtil.isNotEmpty(selfRefConstraints)) {
                        this.targetClient.executeSqlList(null, this.targetSchema,
                                ShellFirebirdUtil.dropForeignKeysDdl(this.targetSchema, tableName, selfRefConstraints));
                        selfRefDisabled = true;
                    }
                    if (hasIdentity) {
                        this.doBatchInsert();
                        this.targetClient.setIdentityInsert(new DBTableIdentityParam(null, this.targetSchema, tableName, true));
                    }
                    long start = 0;
                    while (true) {
                        this.checkInterrupt();
                        try {
                            DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.sourceSchema);
                            param.setStart(start);
                            param.setReadonly(true);
                            param.setTableName(tableName);
                            param.setSchema(this.sourceSchema);
                            param.setLimit((long) this.selectLimit);
                            List<FirebirdRecord> records = this.sourceClient.selectRecords(param);
                            if (CollectionUtil.isEmpty(records)) {
                                break;
                            }
                            List<String> list = ShellFirebirdDataUtil.toInsertSql(columns, records, true);
                            this.addInsert(list);
                            start += this.selectLimit;
                            // 更新状态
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
                    // 收尾批量插入：自增列必须在关闭 IDENTITY_INSERT 之前落盘
                    this.doBatchInsert();
                } finally {
                    // 无论成功失败都尝试恢复自引用约束，避免约束停留在 DISABLED 状态。
                    // 若启用失败（如源数据确有孤立引用），异常如实上抛，不吞错。
                    // 嵌套 finally 保证即使启用约束失败，IDENTITY_INSERT 也一定关闭，避免连接状态泄漏。
                    try {
                        if (selfRefDisabled) {
                            this.targetClient.executeSqlList(null, this.targetSchema,
                                    ShellFirebirdUtil.addForeignKeysDdl(this.targetSchema, tableName, selfRefConstraints));
                        }
                    } finally {
                        if (hasIdentity) {
                            this.targetClient.setIdentityInsert(new DBTableIdentityParam(null, this.targetSchema, tableName, false));
                        }
                    }
                }
                this.resetIdentityGenerators(tableName, columns);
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
     * 按目标表当前最大自增值重置 identity 生成器，避免传输显式主键后下一次自增插入主键冲突。
     *
     * @param tableName 表名称
     * @param columns   字段列表
     */
    private void resetIdentityGenerators(String tableName, DBColumns<FirebirdColumn> columns) {
        if (columns == null) {
            return;
        }
        String wrappedTable = DBUtil.wrap(tableName, DBDialect.FIREBIRD);
        for (FirebirdColumn column : columns) {
            if (!column.isAutoIncrement()) {
                continue;
            }
            String wrappedColumn = DBUtil.wrap(column.getName(), DBDialect.FIREBIRD);
            String maxValue = this.targetClient.queryString(null, this.targetSchema,
                    "SELECT MAX(" + wrappedColumn + ") FROM " + wrappedTable);
            if (StringUtil.isBlank(maxValue)) {
                continue;
            }
            String nextValue = new BigInteger(maxValue.trim()).add(BigInteger.ONE).toString();
            this.targetClient.executeSqlSimple(null, this.targetSchema,
                    "ALTER TABLE " + wrappedTable + " ALTER COLUMN " + wrappedColumn + " RESTART WITH " + nextValue);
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
            this.targetClient.dropViewIfExists(this.targetClient.view(null, this.targetSchema, viewName));
            this.message("Drop View " + viewName);
            this.processedIncr();

            // 创建视图
            DBView viewTarget = new DBViewBase(this.sourceClient.getDialect());
            viewTarget.setDbName(null);
            viewTarget.setSchema(this.sourceSchema);
            viewTarget.setName(viewName);
            String createDefinition = this.sourceClient.showCreateView(viewTarget);
            // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
//            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellFirebirdUtil.removeSchema(createDefinition,this.sourceSchema);
            for (String sql : createDefinition.split(";\\s*\\n")) {
                String statement = sql.trim();
                if (!statement.isEmpty()) {
                    this.targetClient.executeSqlSimple(null, this.targetSchema, statement);
                }
            }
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
            this.targetClient.dropFunctionIfExists(this.targetClient.function(null, this.targetSchema, functionName));
            this.message("Drop Function " + functionName);
            this.processedIncr();

            // 创建函数
            DBFunction functionTarget = new DBFunctionBase(this.sourceClient.getDialect());
            functionTarget.setDbName(null);
            functionTarget.setSchema(this.sourceSchema);
            functionTarget.setName(functionName);
            String createDefinition = this.sourceClient.showCreateFunction(functionTarget);
            // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
//            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellFirebirdUtil.removeSchema(createDefinition,this.sourceSchema);
            if (StringUtil.isNotBlank(createDefinition)) {
                // Firebird 例程体内部含分号，必须作为单条 DDL 整体执行，不能按行拆分
                this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition.trim());
            }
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
            this.targetClient.dropProcedureIfExists(this.targetClient.procedure(null, this.targetSchema, procedureName));
            this.message("Drop Procedure " + procedureName);
            this.processedIncr();

            // 创建过程
            DBProcedure procedureTarget = new DBProcedureBase(this.sourceClient.getDialect());
            procedureTarget.setDbName(null);
            procedureTarget.setSchema(this.sourceSchema);
            procedureTarget.setName(procedureName);
            String createDefinition = this.sourceClient.showCreateProcedure(procedureTarget);
            // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
//            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellFirebirdUtil.removeSchema(createDefinition,this.sourceSchema);
            if (StringUtil.isNotBlank(createDefinition)) {
                // Firebird 例程体内部含分号，必须作为单条 DDL 整体执行，不能按行拆分
                this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition.trim());
            }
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
            this.targetClient.dropTriggerIfExists(this.targetClient.trigger(null, this.targetSchema, triggerName));
            this.message("Drop Trigger " + triggerName);
            this.processedIncr();

            // 创建触发器
            DBTrigger triggerTarget = new DBTriggerBase(this.sourceClient.getDialect());
            triggerTarget.setDbName(null);
            triggerTarget.setSchema(this.sourceSchema);
            triggerTarget.setName(triggerName);
            String createDefinition = this.sourceClient.showCreateTrigger(triggerTarget);
            // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
//            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellFirebirdUtil.removeSchema(createDefinition,this.sourceSchema);
            if (StringUtil.isNotBlank(createDefinition)) {
                // Firebird 触发器体内部含分号，必须作为单条 DDL 整体执行，不能按行拆分
                this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition.trim());
            }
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
            // 删除序列
            this.targetClient.dropSequenceIfExists(this.targetClient.sequence(null, this.targetSchema, sequenceName));
            this.message("Drop Sequence " + sequenceName);
            this.processedIncr();

            // 创建触发器
            DBSequence sequenceTarget = new DBSequenceBase(this.sourceClient.getDialect());
            sequenceTarget.setDbName(null);
            sequenceTarget.setSchema(this.sourceSchema);
            sequenceTarget.setName(sequenceName);
            String createDefinition = this.sourceClient.showCreateSequence(sequenceTarget);
            // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
            //            createDefinition = createDefinition.replaceFirst(DBUtil.wrap(this.sourceSchema, this.dialect) + ".", "");
            createDefinition = ShellFirebirdUtil.removeSchema(createDefinition,this.sourceSchema);
            //【已取代】旧实现直接回放 GET_DDL 原始文本，源序列被 ALTER CURRENT VALUE/CYCLE 回绕后 START WITH
            // 与 MINVALUE/MAXVALUE 冲突，达梦报 -3605「MINVALUE 不能大于当前值/MAXVALUE不能小于当前值」。
            // this.targetClient.executeSqlSimple(null, this.targetSchema, createDefinition);
            createDefinition = ShellFirebirdUtil.normalizeSequenceCreateDdl(createDefinition);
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

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) {
        try {
            int result = this.targetClient.insertBatch(null, this.targetSchema, list, parallel);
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
    public ShellFirebirdClient getSourceClient() {
        return sourceClient;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellFirebirdClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 获取目标客户端
     *
     * @return 目标客户端
     */
    public ShellFirebirdClient getTargetClient() {
        return targetClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellFirebirdClient targetClient) {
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
