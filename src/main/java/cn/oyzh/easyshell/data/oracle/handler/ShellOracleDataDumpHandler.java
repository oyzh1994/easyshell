package cn.oyzh.easyshell.data.oracle.handler;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.ShellOracleHelper;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleProcedure;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.oracle.object.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.oracle.object.OracleTypeDefinition;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.util.oracle.ShellOracleDataUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import cn.oyzh.fx.db.param.DBTypeSelectParam;

/**
 * Oracle数据转储处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleDataDumpHandler extends DBDataDumpHandler {

    /**
     * db客户端
     */
    protected ShellOracleClient dbClient;

    /**
     * 构造 Oracle数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellOracleDataDumpHandler(ShellOracleClient dbClient, String schema) {
        super(DBDialect.ORACLE);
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
                    OracleTable table = this.dbClient.selectTable(this.dbClient.tableParam(null, this.schema, this.tableName));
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
        List<OracleTypeDefinition> types = this.dbClient.selectTypes(new DBTypeSelectParam(null, this.schema));
        for (OracleTypeDefinition type : types) {
            this.checkInterrupt();
            this.message("Dumping Type " + type.getName());
            String line0 = "";
            String line1 = "-- ----------------------------";
            String line2 = "-- Type structure for " + type.getName();
            String line3 = "-- ----------------------------";
            String dropType = ShellOracleHelper.buildDropIfExistsSql("TYPE", type.getName(), "FORCE");
            String createDefinition = sqlStatement(
                    ShellOracleUtil.removeSchema(type.getCreateDefinition(), this.schema));
            this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropType, createDefinition));
            if (StringUtil.isNotBlank(type.getBodyDefinition())) {
                String body = sqlPlusBlock(
                        ShellOracleUtil.removeSchema(type.getBodyDefinition(), this.schema));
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
        List<OracleTable> tables = this.dbClient.selectTables(selectTableParam);
        if (CollectionUtil.isNotEmpty(tables)) {
            // 按外键依赖排序，父表在前
            this.message("sort tables");
            ShellOracleUtil.sortTablesInHandler(tables, this.dbClient, this);
            for (OracleTable table : tables) {
                try {
                    this.checkInterrupt();
                    this.dumpTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
            //// 传输表实际业务
            //ShellOracleUtil.sortTablesByCallback(this.dbClient, tables, (ExceptionConsumer<OracleTable>) t -> {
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
    protected void dumpTable(OracleTable table) throws Exception {
        String line0 = "";
        String line1 = "-- ----------------------------";
        String line2 = "-- Table structure for " + table.getName();
        String line3 = "-- ----------------------------";
        String dropOptions = this.dumpType == 1 ? "CASCADE CONSTRAINTS" : "";
        String dropTable = ShellOracleHelper.buildDropIfExistsSql("TABLE", table.getName(), dropOptions);
        String createDefinition = table.getCreateDefinition();
        createDefinition = sqlStatement(createDefinition);
        //        createDefinition = createDefinition.replaceAll("CREATE\\s+TABLE\\s+\"[^\"]+\"\\.", "CREATE TABLE ");
        // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
        //        createDefinition = createDefinition.replaceFirst(DBUtil.wrap(table.getSchema(), this.dialect) + ".", "");
        createDefinition = ShellOracleUtil.removeSchema(createDefinition, table.getSchema());
        this.message("Dumping Table " + table.getName());
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTable, createDefinition));
        // 查询字段
        DBColumns<OracleColumn> columns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.schema, this.schema, table.getName())));
        // 设置字段注释
        for (OracleColumn column : columns) {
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
        // 普通索引不属于建表语句（DBMS_METADATA.GET_DDL('TABLE', ...) 只给表定义），必须单独写出
        this.dumpIndex(table);
        Map<String, BigDecimal> identityMaxValues = Map.of();
        if (this.isDumpRecord()) {
            this.message("Dumping Records of Table " + table.getName());
            identityMaxValues = this.dumpRecord(table, columns);
        }
        this.dumpIdentityRestart(table, createDefinition, columns, identityMaxValues);
        this.processedIncr();
    }

    /**
     * 转储表的普通索引。
     * <p>
     * Oracle 的表定义取自 {@code DBMS_METADATA.GET_DDL('TABLE', ...)}，其中不含普通索引；
     * {@code selectIndexes} 已经排除了主键/唯一约束自带的索引，所以这里直接写即可，
     * 不会与建表语句重复。
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void dumpIndex(OracleTable table) throws Exception {
        DBIndexSelectParam param = new DBIndexSelectParam(null, this.schema, null);
        param.setTableName(table.getName());
        List<OracleIndex> indexes = this.dbClient.selectIndexes(param);
        if (CollectionUtil.isEmpty(indexes)) {
            return;
        }
        this.message("Dumping Indexes of Table " + table.getName());
        for (OracleIndex index : indexes) {
            try {
                this.checkInterrupt();
                String definition = this.dbClient.selectIndexDefinition(this.dbClient.index(null, this.schema, index.getName()));
                if (StringUtil.isBlank(definition)) {
                    continue;
                }
                // 转储产物统一剥掉模式限定，靠运行文件所在用户的默认模式落库
                definition = ShellOracleUtil.removeSchema(definition, this.schema);
                String line0 = "";
                String line1 = "-- ----------------------------";
                String line2 = "-- Index structure for " + index.getName();
                String line3 = "-- ----------------------------";
                String dropIndex = ShellOracleHelper.buildDropIfExistsSql("INDEX", index.getName(), "");
                this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropIndex, sqlStatement(definition)));
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 转储表记录
     *
     * @param table   表
     * @param columns 字段列表
     * @throws Exception 异常
     */
    protected Map<String, BigDecimal> dumpRecord(OracleTable table, DBColumns<OracleColumn> columns) throws Exception {
        String tableName = table.getName();
        long start = 0;
        List<OracleColumn> identityColumns = columns.stream()
                .filter(OracleColumn::isIdentityAutoIncrementType)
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
                DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.schema);
                param.setStart(start);
                param.setReadonly(true);
                param.setColumns(columns);
                param.setSchema(this.schema);
                param.setTableName(tableName);
                param.setLimit((long) this.queryLimit);
                List<OracleRecord> records = this.dbClient.selectRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("Query elapsed: {} ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellOracleDataUtil.toInsertSql(columns, records, true);
                if (StringUtil.isNotBlank(this.schema)) {
                    inserts = inserts.stream()
                            .map(insert -> ShellOracleUtil.removeSchema(insert, this.schema))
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
    private void collectIdentityMaxValues(List<OracleRecord> records, List<OracleColumn> identityColumns,
                                          Map<String, BigDecimal> maxValues) {
        if (identityColumns.isEmpty()) {
            return;
        }
        for (OracleRecord record : records) {
            for (OracleColumn column : identityColumns) {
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
     * @param tableDefinition 表Definition
     * @param columns 参数
     * @param maxValues 最大值值列表
     * @throws IOException 异常
     */
    private void dumpIdentityRestart(OracleTable table, String tableDefinition, DBColumns<OracleColumn> columns,
                                     Map<String, BigDecimal> maxValues) throws IOException {
        if (maxValues.isEmpty()) {
            return;
        }
        for (OracleColumn column : columns) {
            if (!column.isIdentityAutoIncrementType()) {
                continue;
            }
            BigDecimal maxValue = maxValues.get(column.getName());
            if (maxValue == null) {
                continue;
            }
            String generation = identityGenerationClause(tableDefinition, column.getName());
            String sql = "ALTER TABLE " + DBUtil.wrap(table.getName(), DBDialect.ORACLE)
                    + " MODIFY (" + DBUtil.wrap(column.getName(), DBDialect.ORACLE)
                    + " " + generation
                    + " (START WITH " + maxValue.add(BigDecimal.ONE).toPlainString() + "));";
            this.fileWriter.appendLine(sql);
        }
    }

    /**
     * 获取identityGenerationClause
     *
     * @param tableDefinition 表Definition
     * @param columnName 列名称
     * @return 结果字符串
     */
    private static String identityGenerationClause(String tableDefinition, String columnName) {
        String quotedColumn = Pattern.quote(DBUtil.wrap(columnName, DBDialect.ORACLE));
        Pattern pattern = Pattern.compile("(?is)" + quotedColumn
                + ".{0,300}?(GENERATED\\s+(?:ALWAYS|BY\\s+DEFAULT(?:\\s+ON\\s+NULL)?)\\s+AS\\s+IDENTITY)");
        Matcher matcher = pattern.matcher(tableDefinition == null ? "" : tableDefinition);
        return matcher.find() ? matcher.group(1) : "GENERATED BY DEFAULT AS IDENTITY";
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
     * 转储视图
     *
     * @throws Exception 异常
     */
    protected void dumpView() throws Exception {
        List<OracleView> views = this.dbClient.selectViews(null, this.schema);
        if (CollectionUtil.isNotEmpty(views)) {
            for (OracleView view : views) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping View " + view.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- View structure for " + view.getName();
                    String line3 = "-- ----------------------------";
                    String dropTable = ShellOracleHelper.buildDropIfExistsSql("VIEW", view.getName());
                    String createDefinition = view.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateView(this.schema, view.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(view.getSchema(), this.dialect) + ".", "");
                    createDefinition = ShellOracleUtil.removeSchema(createDefinition, view.getSchema());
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
        List<OracleFunction> functions = this.dbClient.selectFunctions(null, this.schema);
        if (CollectionUtil.isNotEmpty(functions)) {
            for (OracleFunction function : functions) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Function " + function.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Function structure for " + function.getName();
                    String line3 = "-- ----------------------------";
                    String dropFunction = ShellOracleHelper.buildDropIfExistsSql("FUNCTION", function.getName());
                    String createDefinition = function.getCreateDefinition();
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                String createDefinition = this.dbClient.showCreateFunction(this.schema, function.getName());
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(function.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlPlusBlock(ShellOracleUtil.removeSchema(createDefinition, function.getSchema()));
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
        List<OracleProcedure> procedures = this.dbClient.selectProcedures(null, this.schema);
        if (CollectionUtil.isNotEmpty(procedures)) {
            for (OracleProcedure procedure : procedures) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Procedure " + procedure.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Procedure structure for " + procedure.getName();
                    String line3 = "-- ----------------------------";
                    String dropProcedure = ShellOracleHelper.buildDropIfExistsSql("PROCEDURE", procedure.getName());
                    String createDefinition = procedure.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateProcedure(this.schema, procedure.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(procedure.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlPlusBlock(ShellOracleUtil.removeSchema(createDefinition, procedure.getSchema()));
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropProcedure, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 转储触发器
     *
     * @throws Exception 异常
     */
    protected void dumpTrigger() throws Exception {
        List<OracleTrigger> triggers = this.dbClient.selectTriggers(DBTriggerSelectParam.of(null, this.schema, null));
        if (CollectionUtil.isNotEmpty(triggers)) {
            for (OracleTrigger trigger : triggers) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Trigger " + trigger.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Trigger structure for " + trigger.getName();
                    String line3 = "-- ----------------------------";
                    String dropTrigger = ShellOracleHelper.buildDropIfExistsSql("TRIGGER", trigger.getName());
                    String createDefinition = trigger.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.schema, trigger.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(trigger.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlPlusBlock(ShellOracleUtil.removeSchema(createDefinition, trigger.getSchema()));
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
        DBSequenceSelectParam sequenceParam = new DBSequenceSelectParam(null, this.schema, null);
        sequenceParam.setFull(true);
        List<OracleSequence> sequences = this.dbClient.selectSequences(sequenceParam);
        if (CollectionUtil.isNotEmpty(sequences)) {
            for (OracleSequence sequence : sequences) {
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
                    String dropSequence = ShellOracleHelper.buildDropIfExistsSql("SEQUENCE", sequence.getName());
                    String createDefinition = sequence.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.schema, trigger.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(trigger.getSchema(), this.dialect) + ".", "");
                    createDefinition = sqlStatement(ShellOracleUtil.removeSchema(createDefinition, sequence.getSchema()));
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
