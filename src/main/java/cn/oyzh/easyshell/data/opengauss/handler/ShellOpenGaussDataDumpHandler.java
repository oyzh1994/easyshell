package cn.oyzh.easyshell.data.opengauss.handler;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.opengauss.file.ShellOpenGaussDataImportHelper;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.opengauss.object.OpenGaussFunction;
import cn.oyzh.easyshell.opengauss.object.OpenGaussProcedure;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecord;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRecordPrimaryKey;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSequence;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTrigger;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTypeDefinition;
import cn.oyzh.easyshell.opengauss.object.OpenGaussView;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBTypeSelectParam;

/**
 * OpenGauss数据转储处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOpenGaussDataDumpHandler extends DBDataDumpHandler {

    /**
     * db客户端
     */
    protected ShellOpenGaussClient dbClient;

    /**
     * 序列值重置sql，待所有对象转储完成后统一写入
     */
    private final List<String> sequenceResetList = new ArrayList<>();

    /**
     * 转储前缓存的视图，避免 DROP TABLE ... CASCADE 后视图已被删除
     */
    private List<OpenGaussView> views;

    /**
     * 转储前缓存的触发器，避免 DROP TABLE ... CASCADE 后触发器已被删除
     */
    private List<OpenGaussTrigger> triggers;

    /**
     * 构造 OpenGauss数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellOpenGaussDataDumpHandler(ShellOpenGaussClient dbClient, String schema) {
        this(dbClient, null, schema);
    }

    /**
     * 构造 OpenGauss数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param database 库名称
     * @param schema   模式名称
     */
    public ShellOpenGaussDataDumpHandler(ShellOpenGaussClient dbClient, String database, String schema) {
        super(DBDialect.OPENGAUSS);
        this.schema = schema;
        this.dbName = database;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        if (this.fileWriter == null || this.dumpType == null || this.dataType == null) {
            throw new RuntimeException("parameter invalid!");
        }
        this.message("Dump Starting");
        try {
            this.writeHeader();
            if (this.dumpType == 1) {
                // 表使用 CASCADE 删除，会级联删除视图和触发器，必须先缓存它们的定义
                this.views = this.dbClient.selectViews(this.dbName, this.schema);
                this.triggers = this.selectTriggers();
                try {
                    this.dumpType();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpSequence();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpTable();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpView();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpFunction();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpProcedure();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpTrigger();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            } else if (this.dumpType == 2) {
                try {
                    this.dumpType();
                    OpenGaussTable table = this.dbClient.selectTable(this.dbClient.tableParam(this.dbName, this.schema, this.tableName));
                    this.dumpTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        } catch (Exception ex) {
            this.handleDumpError(ex);
        } finally {
            try {
                this.writeTail();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            } finally {
                try {
                    this.fileWriter.close();
                } finally {
                    this.message("Dump Finished");
                    this.message("Dump File To -> " + this.dumpFile.getPath());
                }
            }
        }
    }

    @Override
    protected void writeHeader() throws IOException {
        String version = this.dbClient.selectVersion();
        String clientCharacter = this.dbClient.selectClientCharacter();
        String header = "/*\n";
        header += " EasyShell Data Transfer";
        header += "\n\n";
        header += " Source Server : " + this.dbClient.getShellConnect().getName();
        header += "\n";
        header += " Source Server Type : " + this.dbClient.getDialect().name();
        header += "\n";
        header += " Source Server Version : " + version;
        header += "\n";
        header += " Source Host : " + this.dbClient.getShellConnect().getHost();
        header += "\n";
        header += " Source Schema : " + this.schema;
        header += "\n\n";
        header += " Target Server Type : " + this.dbClient.getDialect().name();
        header += "\n";
        header += " Target Server Version : " + version;
        header += "\n";
        header += " File Encoding : " + clientCharacter;
        header += "\n\n";
        header += " Date : " + DateHelper.formatDateTimeSimple();
        header += "\n";
        header += "*/";

        header += "\n\n";
        this.fileWriter.writeLines(List.of(header));
    }

    @Override
    protected void writeTail() throws IOException {
        // 写入序列值重置sql
        if (CollectionUtil.isNotEmpty(this.sequenceResetList)) {
            this.fileWriter.appendLines(List.of("-- ----------------------------", "-- Sequence values", "-- ----------------------------"));
            this.fileWriter.appendLines(this.sequenceResetList);
            this.sequenceResetList.clear();
        }
    }

    /**
     * 转储所有表
     *
     * @throws Exception            异常
     */
    protected void dumpTable() throws Exception {
        DBTableSelectParam selectTableParam = new DBTableSelectParam(this.dbName, this.schema);
        selectTableParam.setFull(true);
        selectTableParam.setDbName(this.dbName);
        selectTableParam.setSchema(this.schema);
        this.message("select tables");
        List<OpenGaussTable> tables = this.dbClient.selectTables(selectTableParam);
        if (CollectionUtil.isNotEmpty(tables)) {
            // 按外键依赖排序，父表在前
            this.message("sort tables");
            ShellOpenGaussUtil.sortTablesInHandler(tables, this.dbClient, this);
            for (OpenGaussTable table : tables) {
                try {
                    this.checkInterrupt();
                    this.dumpTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
            //// 传输表实际业务
            //ShellOpenGaussUtil.sortTablesByCallback(this.dbClient, tables, (ExceptionConsumer<OpenGaussTable>) t -> {
            //    this.checkInterrupt();
            //    this.dumpTable(t);
            //    this.processedIncr();
            //});
        }
    }

    /**
     * 转储自定义枚举、域、复合类型和范围类型。
     *
     * @throws Exception 异常
     */
    protected void dumpType() throws Exception {
        List<OpenGaussTypeDefinition> types = this.dbClient.selectTypes(new DBTypeSelectParam(this.dbName, this.schema));
        if (CollectionUtil.isNotEmpty(types)) {
            this.message("Dumping custom types");
            this.fileWriter.appendLines(List.of(
                    "",
                    "-- ----------------------------",
                    "-- Custom types",
                    "-- ----------------------------"
            ));
            for (int i = types.size() - 1; i >= 0; i--) {
                OpenGaussTypeDefinition type = types.get(i);
                // openGauss内核尚未支持 DROP DOMAIN（报 DOMAIN is not yet supported），
                // 而 DROP TYPE 可以同时删除域、枚举、复合类型和范围类型
                this.fileWriter.appendLine("DROP TYPE IF EXISTS "
                        + DBUtil.wrap(this.schema, type.getName(), DBDialect.OPENGAUSS) + " CASCADE;");
            }
            for (OpenGaussTypeDefinition type : types) {
                String createDefinition = type.getCreateDefinition();
                if (!createDefinition.endsWith(";")) {
                    createDefinition += ";";
                }
                this.fileWriter.appendLine(createDefinition);
            }
        }
    }

    /**
     * 转储指定表
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void dumpTable(OpenGaussTable table) throws Exception {
        String line0 = "";
        String line1 = "-- ----------------------------";
        String line2 = "-- Table structure for " + table.getName();
        String line3 = "-- ----------------------------";
        String dropTable = "DROP TABLE IF EXISTS " + DBUtil.wrap(this.schema, table.getName(), DBDialect.OPENGAUSS) + " CASCADE;";
        String createDefinition = table.getCreateDefinition();
        if (!createDefinition.endsWith(";")) {
            createDefinition += ";";
        }
        this.message("Dumping Table " + table.getName());
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTable, createDefinition));
        // 查询字段
        DBColumns<OpenGaussColumn> columns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.dbName, this.schema, table.getName())));
        // 设置字段注释
        for (OpenGaussColumn column : columns) {
            String tableComment = """
                    COMMENT ON COLUMN "$1"."$2"."$3" IS $4;
                    """;
            tableComment = tableComment.replace("$1", this.schema);
            tableComment = tableComment.replace("$2", column.getTableName());
            tableComment = tableComment.replace("$3", column.getName());
            if (StringUtil.isNotBlank(column.getComment())) {
                tableComment = tableComment.replace("$4", DBUtil.wrapData(column.getComment(), this.dialect).toString());
            } else {
                tableComment = tableComment.replace("$4", "NULL");
            }
            this.fileWriter.appendLine(tableComment);
        }
        // 设置表注释
        String tableComment = """
                COMMENT ON TABLE "$1"."$2" IS $3;
                """;
        tableComment = tableComment.replace("$1", this.schema);
        tableComment = tableComment.replace("$2", table.getName());
        if (StringUtil.isNotBlank(table.getComment())) {
            tableComment = tableComment.replace("$3", ShellOpenGaussDataImportHelper.sqlStringLiteral(table.getComment()));
        } else {
            tableComment = tableComment.replace("$3", "NULL");
        }
        this.fileWriter.appendLine(tableComment);
        if (this.isDumpRecord()) {
            this.message("Dumping Records of Table " + table.getName());
            this.dumpRecord(table, columns);
            // 收集序列重置sql，待转储完成后写入，避免序列定义被后续语句覆盖
            this.sequenceResetList.addAll(ShellOpenGaussDataImportHelper.buildSequenceResetSql(columns, this.schema));
        }
        this.processedIncr();
    }

    /**
     * 转储表记录
     *
     * @param table   表
     * @param columns 字段列表
     * @throws Exception 异常
     */
    protected void dumpRecord(OpenGaussTable table, DBColumns<OpenGaussColumn> columns) throws Exception {
        String tableName = table.getName();
        long start = 0;
        String line0 = "-- ----------------------------";
        String line1 = "-- Records of " + tableName;
        String line2 = "-- ----------------------------";
        this.fileWriter.appendLines(List.of(line0, line1, line2));
        while (true) {
            long nextStart = start + this.queryLimit;
            try {
                this.checkInterrupt();
                long start1 = System.currentTimeMillis();
                DBRecordSelectParam<OpenGaussColumn, OpenGaussRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName, this.schema);
                param.setStart(start);
                param.setReadonly(true);
                param.setColumns(columns);
                param.setDbName(this.dbName);
                param.setSchema(this.schema);
                param.setTableName(tableName);
                param.setLimit((long) this.queryLimit);
                List<OpenGaussRecord> records = this.dbClient.selectRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("Query elapsed: {} ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellOpenGaussDataImportHelper.toInsertSql(columns, records, this.schema);
                this.fileWriter.appendLines(inserts);
                long end2 = System.currentTimeMillis();
                JulLog.info("Write elapsed: {} ms", (end2 - start2));
                this.processed(records.size());
            } catch (Exception ex) {
                this.handleDumpError(ex);
            } finally {
                start = nextStart;
            }
        }
    }

    /**
     * 补全sql定义结尾的分号
     *
     * @param definition sql定义
     * @return 补全后的sql定义
     */
    private String sqlDefinition(String definition) {
        if (StringUtil.isBlank(definition)) {
            return "";
        }
        definition = definition.stripTrailing();
        return definition.endsWith(";") ? definition : definition + ";";
    }

    /**
     * 规范化存储过程定义
     *
     * <p>openGauss的pg_get_functiondef会给过程定义追加gsql结束符“/”，
     * 统一规范为过程体以分号结束、再以单独一行的“/”结束，避免拼出“/;”导致执行时语法错误。</p>
     *
     * @param definition 过程定义
     * @return 规范化后的过程定义
     */
    private String procedureDefinition(String definition) {
        if (StringUtil.isBlank(definition)) {
            return "";
        }
        String text = definition.strip();
        if (text.endsWith("/")) {
            text = text.substring(0, text.length() - 1).stripTrailing();
        }
        if (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).stripTrailing();
        }
        return text + ";\n/";
    }

    /**
     * 转储视图
     *
     * @throws Exception 异常
     */
    protected void dumpView() throws Exception {
        List<OpenGaussView> views = this.views != null ? this.views : this.dbClient.selectViews(this.dbName, this.schema);
        if (CollectionUtil.isNotEmpty(views)) {
            for (OpenGaussView view : views) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping View " + view.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- View structure for " + view.getName();
                    String line3 = "-- ----------------------------";
                    String dropTable = "DROP VIEW IF EXISTS " + DBUtil.wrap(this.schema, view.getName(), DBDialect.OPENGAUSS) + " CASCADE;";
                    String createDefinition = view.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateView(this.schema, view.getName());
                    if (!createDefinition.endsWith(";")) {
                        createDefinition += ";";
                    }
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTable, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 转储函数
     *
     * @throws Exception 异常
     */
    protected void dumpFunction() throws Exception {
        List<OpenGaussFunction> functions = this.dbClient.selectFunctions(this.dbName, this.schema);
        if (CollectionUtil.isNotEmpty(functions)) {
            for (OpenGaussFunction function : functions) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Function " + function.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Function structure for " + function.getName();
                    String line3 = "-- ----------------------------";
                    String dropFunction = ShellOpenGaussUtil.dropRoutineSql(this.schema, function.getName(), function.getParams(), false);
                    String createDefinition = function.getCreateDefinition();
                    // 旧实现直接查询 showCreateFunction，当前改用模型回读定义并经 sqlDefinition 处理
                    //                String createDefinition = this.dbClient.showCreateFunction(this.schema, function.getName());
                    createDefinition = this.sqlDefinition(createDefinition);
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropFunction, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 转储过程
     *
     * @throws Exception 异常
     */
    protected void dumpProcedure() throws Exception {
        List<OpenGaussProcedure> procedures = this.dbClient.selectProcedures(this.dbName, this.schema);
        if (CollectionUtil.isNotEmpty(procedures)) {
            for (OpenGaussProcedure procedure : procedures) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Procedure " + procedure.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Procedure structure for " + procedure.getName();
                    String line3 = "-- ----------------------------";
                    String dropProcedure = ShellOpenGaussUtil.dropRoutineSql(this.schema, procedure.getName(), procedure.getParams(), true);
                    String createDefinition = procedure.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateProcedure(this.schema, procedure.getName());
                    createDefinition = this.procedureDefinition(createDefinition);
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropProcedure, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 查询当前库、模式下的全部触发器
     *
     * @return 触发器列表
     */
    protected List<OpenGaussTrigger> selectTriggers() {
        DBTriggerSelectParam param = new DBTriggerSelectParam(this.dbName, this.schema, null);
        param.setFull(true);
        this.dbClient.applyScope(param, this.dbName, this.schema);
        return this.dbClient.selectTriggers(param);
    }

    /**
     * 转储触发器
     *
     * @throws Exception 异常
     */
    protected void dumpTrigger() throws Exception {
        List<OpenGaussTrigger> triggers = this.triggers != null ? this.triggers : this.selectTriggers();
        if (CollectionUtil.isNotEmpty(triggers)) {
            for (OpenGaussTrigger trigger : triggers) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Trigger " + trigger.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Trigger structure for " + trigger.getName();
                    String line3 = "-- ----------------------------";
                    // OpenGauss删除触发器必须指定所属表
                    String triggerTable = trigger.getTableName();
                    // OpenGauss触发器名不能带模式前缀，模式由 ON 后的表决定
                    String dropTrigger = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(trigger.getName(), DBDialect.OPENGAUSS)
                            + (StringUtil.isBlank(triggerTable) ? "" : " ON " + DBUtil.wrap(this.schema, triggerTable, DBDialect.OPENGAUSS)) + ";";
                    String createDefinition = trigger.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.schema, trigger.getName());
                    createDefinition = this.sqlDefinition(createDefinition);
                    // 触发器函数不在普通函数列表中，必须一并转储，否则目标库创建触发器会找不到函数
                    String functionDefinition = trigger.getFunctionDefinition();
                    if (StringUtil.isNotBlank(functionDefinition)) {
                        this.fileWriter.appendLine(this.sqlDefinition(functionDefinition));
                    }
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTrigger, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 转储序列
     *
     * @throws Exception 异常
     */
    protected void dumpSequence() throws Exception {
        List<OpenGaussSequence> sequences = this.dbClient.selectSequences(
                new DBSequenceSelectParam(this.dbName, this.schema, null));
        if (CollectionUtil.isNotEmpty(sequences)) {
            for (OpenGaussSequence sequence : sequences) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Sequence " + sequence.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Sequence structure for " + sequence.getName();
                    String line3 = "-- ----------------------------";
                    String dropSequence = "DROP SEQUENCE IF EXISTS " + DBUtil.wrap(this.schema, sequence.getName(), DBDialect.OPENGAUSS) + " CASCADE;";
                    String createDefinition = sequence.getCreateDefinition();
                    //                createDefinition = this.dbClient.showCreateSequence(this.schema, sequence.getName());
                    createDefinition = this.sqlDefinition(createDefinition);
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropSequence, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }
}
