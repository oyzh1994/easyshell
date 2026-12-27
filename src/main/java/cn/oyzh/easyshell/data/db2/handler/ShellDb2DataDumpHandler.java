package cn.oyzh.easyshell.data.db2.handler;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2Record;
import cn.oyzh.easyshell.db2.object.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.db2.object.Db2TypeDefinition;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2Util;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;

/**
 * Db2数据转储处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2DataDumpHandler extends DBDataDumpHandler {

    /**
     * db客户端
     */
    protected ShellDb2Client dbClient;

    /**
     * 构造 Db2数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellDb2DataDumpHandler(ShellDb2Client dbClient, String schema) {
        super(DBDialect.DB2);
        this.schema = schema;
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
                try {
                    this.dumpType();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpTable();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpSequence();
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
                    this.dumpView();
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
                    Db2Table table = this.dbClient.selectTable(this.dbClient.tableParam(null, this.schema, this.tableName));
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

    }

    /**
     * 转储用户自定义类型；类型必须先于依赖它的表和集合创建。
     *
     * @throws Exception 异常
     */
    protected void dumpType() throws Exception {
        List<Db2TypeDefinition> types = this.dbClient.selectTypes(new DBTypeSelectParam(null, this.schema));
        for (Db2TypeDefinition type : types) {
            this.checkInterrupt();
            this.message("Dumping Type " + type.getName());
            String line0 = "";
            String line1 = "-- ----------------------------";
            String line2 = "-- Type structure for " + type.getName();
            String line3 = "-- ----------------------------";
            String dropType = ShellDb2Helper.buildDropIfExistsSql("TYPE", type.getName(), "FORCE");
            String createDefinition = sqlStatement(
                    ShellDb2Util.removeSchema(type.getCreateDefinition(), this.schema));
            this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropType, createDefinition));
            if (StringUtil.isNotBlank(type.getBodyDefinition())) {
                String body = sqlPlusBlock(
                        ShellDb2Util.removeSchema(type.getBodyDefinition(), this.schema));
                this.fileWriter.appendLines(List.of(
                        "-- Type body structure for " + type.getName(), line3, body));
            }
            this.processedIncr();
        }
    }

    /**
     * 转储所有表
     *
     * @throws Exception            异常
     */
    protected void dumpTable() throws Exception {
        DBTableSelectParam selectTableParam = new DBTableSelectParam(null, this.schema);
        selectTableParam.setFull(true);
        selectTableParam.setSchema(this.schema);
        this.message("select tables");
        List<Db2Table> tables = this.dbClient.selectTables(selectTableParam);
        if (CollectionUtil.isNotEmpty(tables)) {
            // 按外键依赖排序，父表在前
            this.message("sort tables");
            ShellDb2Util.sortTablesInHandler(tables, this.dbClient, this);
            for (Db2Table table : tables) {
                try {
                    this.checkInterrupt();
                    this.dumpTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
            //// 传输表实际业务
            //ShellDb2Util.sortTablesByCallback(this.dbClient, tables, (ExceptionConsumer<Db2Table>) t -> {
            //    this.checkInterrupt();
            //    this.dumpTable(t);
            //    this.processedIncr();
            //});
        }
    }

    /**
     * 转储指定表
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void dumpTable(Db2Table table) throws Exception {
        String line0 = "";
        String line1 = "-- ----------------------------";
        String line2 = "-- Table structure for " + table.getName();
        String line3 = "-- ----------------------------";
        // DB2 LUW 的 DROP TABLE 没有 CASCADE CONSTRAINTS 选项，传入会报 SQLCODE=-104。
        String dropTable = ShellDb2Helper.buildDropIfExistsSql("TABLE", table.getName());
        String createDefinition = table.getCreateDefinition();
        createDefinition = sqlStatement(createDefinition);
        //        createDefinition = createDefinition.replaceAll("CREATE\\s+TABLE\\s+\"[^\"]+\"\\.", "CREATE TABLE ");
        // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
        //        createDefinition = createDefinition.replaceFirst(DBUtil.wrap(table.getSchema(), this.dialect) + ".", "");
        createDefinition = ShellDb2Util.removeSchema(createDefinition, table.getSchema());
        this.message("Dumping Table " + table.getName());
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTable, createDefinition));
        // 查询字段
        DBColumns<Db2Column> columns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.schema, this.schema, table.getName())));
        // 设置字段注释
        for (Db2Column column : columns) {
            String tableComment = """
                    COMMENT ON COLUMN "$1"."$2" IS $3;
                    """;
            tableComment = tableComment.replace("$1", column.getTableName());
            tableComment = tableComment.replace("$2", column.getName());
            if (StringUtil.isNotBlank(column.getComment())) {
                tableComment = tableComment.replace("$3", DBUtil.wrapData(column.getComment(), this.dialect).toString());
            } else {
                tableComment = tableComment.replace("$3", "''");
            }
            this.fileWriter.appendLine(tableComment);
        }
        // 设置表注释
        String tableComment = """
                COMMENT ON TABLE "$1" IS $2;
                """;
        tableComment = tableComment.replace("$1", table.getName());
        if (StringUtil.isNotBlank(table.getComment())) {
            tableComment = tableComment.replace("$2", DBUtil.wrapData(table.getComment(), this.dialect).toString());
        } else {
            tableComment = tableComment.replace("$2", "''");
        }
        this.fileWriter.appendLine(tableComment);
        // 表的普通索引不在建表 DDL 里，必须单独转储，否则还原后索引全丢
        this.dumpIndex(table);
        Map<String, BigDecimal> identityMaxValues = Map.of();
        if (this.isDumpRecord()) {
            this.message("Dumping Records of Table " + table.getName());
            identityMaxValues = this.dumpRecord(table, columns);
        }
        this.dumpIdentityRestart(table, columns, identityMaxValues);
        this.processedIncr();
    }

    /**
     * 转储表记录
     *
     * @param table   表
     * @param columns 字段列表
     * @throws Exception 异常
     */
    protected Map<String, BigDecimal> dumpRecord(Db2Table table, DBColumns<Db2Column> columns) throws Exception {
        String tableName = table.getName();
        long start = 0;
        List<Db2Column> identityColumns = columns.stream()
                .filter(Db2Column::isIdentityAutoIncrementType)
                .toList();
        Map<String, BigDecimal> identityMaxValues = new HashMap<>();
        String line0 = "-- ----------------------------";
        String line1 = "-- Records of " + tableName;
        String line2 = "-- ----------------------------";
        this.fileWriter.appendLines(List.of(line0, line1, line2));
        while (true) {
            long nextStart = start + this.queryLimit;
            try {
                this.checkInterrupt();
                long start1 = System.currentTimeMillis();
                DBRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.schema);
                param.setStart(start);
                param.setReadonly(true);
                param.setColumns(columns);
                param.setSchema(this.schema);
                param.setTableName(tableName);
                param.setLimit((long) this.queryLimit);
                List<Db2Record> records = this.dbClient.selectRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("Query elapsed: {} ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellDb2DataUtil.toInsertSql(columns, records, true);
                if (StringUtil.isNotBlank(this.schema)) {
                    inserts = inserts.stream()
                            .map(insert -> ShellDb2Util.removeSchema(insert, this.schema))
                            .toList();
                }
                this.fileWriter.appendLines(inserts);
                long end2 = System.currentTimeMillis();
                JulLog.info("Write elapsed: {} ms", (end2 - start2));
                this.processed(records.size());
                this.collectIdentityMaxValues(records, identityColumns, identityMaxValues);
            } catch (Exception ex) {
                this.handleDumpError(ex);
            } finally {
                start = nextStart;
            }
        }
        return identityMaxValues;
    }

    /**
     * 收集Identity最大值值列表
     *
     * @param records 参数
     * @param identityColumns identityColumns
     * @param maxValues 最大值值列表
     */
    private void collectIdentityMaxValues(List<Db2Record> records, List<Db2Column> identityColumns,
                                          Map<String, BigDecimal> maxValues) {
        if (identityColumns.isEmpty()) {
            return;
        }
        for (Db2Record record : records) {
            for (Db2Column column : identityColumns) {
                BigDecimal value = toDecimal(record.getValue(column.getName()));
                if (value != null) {
                    maxValues.merge(column.getName(), value, BigDecimal::max);
                }
            }
        }
    }

    /**
     * 输出IdentityRestart
     *
     * @param table 表
     * @param columns 参数
     * @param maxValues 最大值值列表
     * @throws IOException 异常
     */
    private void dumpIdentityRestart(Db2Table table, DBColumns<Db2Column> columns,
                                     Map<String, BigDecimal> maxValues) throws IOException {
        if (maxValues.isEmpty()) {
            return;
        }
        for (Db2Column column : columns) {
            if (!column.isIdentityAutoIncrementType()) {
                continue;
            }
            BigDecimal maxValue = maxValues.get(column.getName());
            if (maxValue == null) {
                continue;
            }
            String sql = ShellDb2Helper.buildIdentityRestartSql(
                    table.getName(), column.getName(), maxValue.add(BigDecimal.ONE));
            this.fileWriter.appendLine(sql);
        }
    }

    /**
     * 转换为Decimal
     *
     * @param value 值
     * @return 处理结果
     */
    private static BigDecimal toDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 转储表上的普通索引。
     *
     * <p>{@code ShellDb2Helper.getTableDefinition} 只按 {@code SYSCAT} 重建列、主键/唯一约束与外键，
     * 不包含普通索引，因此需要独立一段。主键与唯一约束的支撑索引已由约束子句创建，
     * 这里按约束名排除，避免目标库报「列列表已索引」。</p>
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void dumpIndex(Db2Table table) throws Exception {
        List<String> indexNames = this.dbClient.selectPlainIndexNames(null, this.schema, table.getName());
        for (String indexName : indexNames) {
            this.checkInterrupt();
            this.message("Dumping Index " + indexName);
            String definition = this.dbClient.selectIndexDefinition(this.dbClient.index(null, this.schema, indexName));
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            definition = ShellDb2Util.removeSchema(definition, this.schema);
            this.fileWriter.appendLines(List.of(
                    "-- ----------------------------",
                    "-- Index structure for " + indexName,
                    "-- ----------------------------",
                    ShellDb2Helper.buildDropIfExistsSql("INDEX", indexName),
                    sqlStatement(definition)));
            this.processedIncr();
        }
    }

    /**
     * 转储视图
     *
     * @throws Exception 异常
     */
    protected void dumpView() throws Exception {
        List<Db2View> views = this.dbClient.selectViews(null, this.schema);
        if (CollectionUtil.isNotEmpty(views)) {
            for (Db2View view : views) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping View " + view.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- View structure for " + view.getName();
                    String line3 = "-- ----------------------------";
                    String dropTable = ShellDb2Helper.buildDropIfExistsSql("VIEW", view.getName());
                    String createDefinition = view.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateView(this.schema, view.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(view.getSchema(), this.dialect) + ".", "");
                    createDefinition = ShellDb2Util.removeSchema(createDefinition, view.getSchema());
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
        List<Db2Function> functions = this.dbClient.selectFunctions(null, this.schema);
        if (CollectionUtil.isNotEmpty(functions)) {
            for (Db2Function function : functions) {
                // DB2 随库示例函数（EXPLAIN_*、操作符函数）依赖系统表，还原会失败，转储时跳过
                if (ShellDb2Helper.isSystemRoutine(function.getName())) {
                    continue;
                }
                try {
                    this.checkInterrupt();
                    this.message("Dumping Function " + function.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Function structure for " + function.getName()
                            + (StringUtil.isNotBlank(function.getSpecificName())
                            ? " (SPECIFIC " + function.getSpecificName() + ")" : "");
                    String line3 = "-- ----------------------------";
                    // 同名重载必须按 SPECIFIC NAME 删除：DROP FUNCTION name 会报 -476 歧义
                    String dropFunction = this.buildRoutineDropSql("FUNCTION", function.getName(),
                            function.getSpecificName());
                    String createDefinition = function.getCreateDefinition();
                    // 重建时保留 SPECIFIC，否则 DB2 重新生成名称，下次转储/运行无法按 Original 定位
                    createDefinition = ShellDb2Helper.ensureSpecificClause(createDefinition, function.getSpecificName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                String createDefinition = this.dbClient.showCreateFunction(this.schema, function.getName());
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(function.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlPlusBlock(ShellDb2Util.removeSchema(createDefinition, function.getSchema()));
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
        List<Db2Procedure> procedures = this.dbClient.selectProcedures(null, this.schema);
        if (CollectionUtil.isNotEmpty(procedures)) {
            for (Db2Procedure procedure : procedures) {
                // DB2 随库示例过程依赖系统表，还原会失败，转储时跳过
                if (ShellDb2Helper.isSystemRoutine(procedure.getName())) {
                    continue;
                }
                try {
                    this.checkInterrupt();
                    this.message("Dumping Procedure " + procedure.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Procedure structure for " + procedure.getName()
                            + (StringUtil.isNotBlank(procedure.getSpecificName())
                            ? " (SPECIFIC " + procedure.getSpecificName() + ")" : "");
                    String line3 = "-- ----------------------------";
                    // 同名重载必须按 SPECIFIC NAME 删除：DROP PROCEDURE name 会报 -476 歧义
                    String dropProcedure = this.buildRoutineDropSql("PROCEDURE", procedure.getName(),
                            procedure.getSpecificName());
                    String createDefinition = procedure.getCreateDefinition();
                    // 重建时保留 SPECIFIC，避免重建后名称变化导致下次定位失败
                    createDefinition = ShellDb2Helper.ensureSpecificClause(createDefinition, procedure.getSpecificName());
                    //                String createDefinition = this.dbClient.showCreateProcedure(this.schema, procedure.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(procedure.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlPlusBlock(ShellDb2Util.removeSchema(createDefinition, procedure.getSchema()));
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropProcedure, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 构造例程转储的 DROP 语句。有 SPECIFIC NAME 时按 SPECIFIC 精确定位重载，
     * 否则退化为按名称删除，由运行端忽略不存在错误。
     *
     * @param routineType  例程类型（FUNCTION/PROCEDURE）
     * @param routineName  例程名称
     * @param specificName 具体名称
     * @return DROP 语句
     */
    private String buildRoutineDropSql(String routineType, String routineName, String specificName) {
        if (StringUtil.isNotBlank(specificName)) {
            // 转储 SQL 会在目标模式执行，DROP 不能带来源模式前缀
            return ShellDb2Helper.buildDropSpecificRoutineSql(routineType, specificName) + ";";
        }
        return ShellDb2Helper.buildDropIfExistsSql(routineType, routineName);
    }

    /**
     * 转储触发器
     *
     * @throws Exception 异常
     */
    protected void dumpTrigger() throws Exception {
        List<Db2Trigger> triggers = this.dbClient.selectTriggers(DBTriggerSelectParam.of(null, this.schema, null));
        if (CollectionUtil.isNotEmpty(triggers)) {
            for (Db2Trigger trigger : triggers) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Trigger " + trigger.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Trigger structure for " + trigger.getName();
                    String line3 = "-- ----------------------------";
                    String dropTrigger = ShellDb2Helper.buildDropIfExistsSql("TRIGGER", trigger.getName());
                    String createDefinition = trigger.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.schema, trigger.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(trigger.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlPlusBlock(ShellDb2Util.removeSchema(createDefinition, trigger.getSchema()));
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
        // 必须用 full 查询：selectSequencesSimple 不填充 createDefinition，
        // 直接取定义会写出空的建序列语句，还原后序列整体丢失
        DBSequenceSelectParam param = new DBSequenceSelectParam(null, this.schema, null);
        param.setFull(true);
        List<Db2Sequence> sequences = new ArrayList<>(this.dbClient.selectSequences(param));
        if (CollectionUtil.isNotEmpty(sequences)) {
            for (Db2Sequence sequence : sequences) {
                if (isSystemGeneratedSequence(sequence.getName())) {
                    continue;
                }
                try {
                    this.checkInterrupt();
                    this.message("Dumping Sequence " + sequence.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Sequence structure for " + sequence.getName();
                    String line3 = "-- ----------------------------";
                    String dropSequence = ShellDb2Helper.buildDropIfExistsSql("SEQUENCE", sequence.getName());
                    String createDefinition = sequence.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.schema, trigger.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(trigger.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlStatement(ShellDb2Util.removeSchema(createDefinition, sequence.getSchema()));
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropSequence, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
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
     * 获取SQLStatement
     *
     * @param definition 参数
     * @return 结果字符串
     */
    private static String sqlStatement(String definition) {
        String value = definition == null ? "" : definition.strip();
        return value.endsWith(";") ? value : value + ";";
    }

    /**
     * 获取SQLPlusBlock
     *
     * @param definition 参数
     * @return 结果字符串
     */
    private static String sqlPlusBlock(String definition) {
        String value = definition == null ? "" : definition.stripTrailing();
        return value.endsWith("/") ? value : value + "\n/";
    }
}
