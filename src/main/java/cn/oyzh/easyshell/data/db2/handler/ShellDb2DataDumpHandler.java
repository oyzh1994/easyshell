package cn.oyzh.easyshell.data.db2.handler;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.easyshell.db2.column.Db2SelectColumnParam;
import cn.oyzh.easyshell.db2.function.Db2Function;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2SelectRecordParam;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import cn.oyzh.easyshell.db2.table.Db2SelectTableParam;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
import cn.oyzh.easyshell.db2.type.Db2TypeDefinition;
import cn.oyzh.easyshell.db2.view.Db2View;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2Util;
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
     * @param dbName   数据库名称
     */
    public ShellDb2DataDumpHandler(ShellDb2Client dbClient, String dbName) {
        super(dbName, DBDialect.DB2);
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
                    Db2Table table = this.dbClient.selectTable(this.dbName, this.tableName);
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
        header += " Source Server Type : " + this.dbClient.dialect().name();
        header += "\n";
        header += " Source Server Version : " + version;
        header += "\n";
        header += " Source Host : " + this.dbClient.getShellConnect().getHost();
        header += "\n";
        header += " Source Schema : " + this.dbName;
        header += "\n\n";
        header += " Target Server Type : " + this.dbClient.dialect().name();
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
        List<Db2TypeDefinition> types = this.dbClient.selectTypes(this.dbName);
        for (Db2TypeDefinition type : types) {
            this.checkInterrupt();
            this.message("Dumping Type " + type.getName());
            String line0 = "";
            String line1 = "-- ----------------------------";
            String line2 = "-- Type structure for " + type.getName();
            String line3 = "-- ----------------------------";
            String dropType = ShellDb2Helper.buildDropIfExistsSql("TYPE", type.getName(), "FORCE");
            String createDefinition = sqlStatement(
                    ShellDb2Util.removeSchema(type.getCreateDefinition(), this.dbName));
            this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropType, createDefinition));
            if (StringUtil.isNotBlank(type.getBodyDefinition())) {
                String body = sqlPlusBlock(
                        ShellDb2Util.removeSchema(type.getBodyDefinition(), this.dbName));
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
        Db2SelectTableParam selectTableParam = new Db2SelectTableParam();
        selectTableParam.setFull(true);
        selectTableParam.setSchema(this.dbName);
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
        String dropOptions = this.dumpType == 1 ? "CASCADE CONSTRAINTS" : "";
        String dropTable = ShellDb2Helper.buildDropIfExistsSql("TABLE", table.getName(), dropOptions);
        String createDefinition = table.getCreateDefinition();
        createDefinition = sqlStatement(createDefinition);
        //        createDefinition = createDefinition.replaceAll("CREATE\\s+TABLE\\s+\"[^\"]+\"\\.", "CREATE TABLE ");
        // TODO: 去除特定架构
        //        createDefinition = createDefinition.replaceFirst(DBUtil.wrap(table.getSchema(), this.dialect) + ".", "");
        createDefinition = ShellDb2Util.removeSchema(createDefinition, table.getSchema());
        this.message("Dumping Table " + table.getName());
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTable, createDefinition));
        // 查询字段
        Db2Columns columns = new Db2Columns(this.dbClient.selectColumns(new Db2SelectColumnParam(this.dbName, table.getName())));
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
        Map<String, BigDecimal> identityMaxValues = Map.of();
        if (this.isDumpRecord()) {
            this.message("Dumping Records of Table " + table.getName());
            identityMaxValues = this.dumpRecord(table, columns);
        }
        this.dumpIdentityRestart(table, createDefinition, columns, identityMaxValues);
        this.processedIncr();
    }

    /**
     * 转储表记录
     *
     * @param table   表
     * @param columns 字段列表
     * @throws Exception 异常
     */
    protected Map<String, BigDecimal> dumpRecord(Db2Table table, Db2Columns columns) throws Exception {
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
                Db2SelectRecordParam param = new Db2SelectRecordParam();
                param.setStart(start);
                param.setReadonly(true);
                param.setColumns(columns);
                param.setSchema(this.dbName);
                param.setTableName(tableName);
                param.setLimit((long) this.queryLimit);
                List<Db2Record> records = this.dbClient.selectRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("查询耗时: {}ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellDb2DataUtil.toInsertSql(columns, records, true);
                if (StringUtil.isNotBlank(this.dbName)) {
                    inserts = inserts.stream()
                            .map(insert -> ShellDb2Util.removeSchema(insert, this.dbName))
                            .toList();
                }
                this.fileWriter.appendLines(inserts);
                long end2 = System.currentTimeMillis();
                JulLog.info("写入耗时: {}ms", (end2 - start2));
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

    private void dumpIdentityRestart(Db2Table table, String tableDefinition, Db2Columns columns,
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
            String generation = identityGenerationClause(tableDefinition, column.getName());
            String sql = "ALTER TABLE " + DBUtil.wrap(table.getName(), DBDialect.DB2)
                    + " MODIFY (" + DBUtil.wrap(column.getName(), DBDialect.DB2)
                    + " " + generation
                    + " (START WITH " + maxValue.add(BigDecimal.ONE).toPlainString() + "));";
            this.fileWriter.appendLine(sql);
        }
    }

    private static String identityGenerationClause(String tableDefinition, String columnName) {
        String quotedColumn = Pattern.quote(DBUtil.wrap(columnName, DBDialect.DB2));
        Pattern pattern = Pattern.compile("(?is)" + quotedColumn
                + ".{0,300}?(GENERATED\\s+(?:ALWAYS|BY\\s+DEFAULT(?:\\s+ON\\s+NULL)?)\\s+AS\\s+IDENTITY)");
        Matcher matcher = pattern.matcher(tableDefinition == null ? "" : tableDefinition);
        return matcher.find() ? matcher.group(1) : "GENERATED BY DEFAULT AS IDENTITY";
    }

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
        List<Db2View> views = this.dbClient.selectViews(this.dbName);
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
                    //                String createDefinition = this.dbClient.showCreateView(this.dbName, view.getName());
                    // TODO: 去除特定架构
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
        List<Db2Function> functions = this.dbClient.selectFunctions(this.dbName);
        if (CollectionUtil.isNotEmpty(functions)) {
            for (Db2Function function : functions) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Function " + function.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Function structure for " + function.getName();
                    String line3 = "-- ----------------------------";
                    String dropFunction = ShellDb2Helper.buildDropIfExistsSql("FUNCTION", function.getName());
                    String createDefinition = function.getCreateDefinition();
                    // TODO: 去除特定架构
                    //                String createDefinition = this.dbClient.showCreateFunction(this.dbName, function.getName());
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
        List<Db2Procedure> procedures = this.dbClient.selectProcedures(this.dbName);
        if (CollectionUtil.isNotEmpty(procedures)) {
            for (Db2Procedure procedure : procedures) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Procedure " + procedure.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Procedure structure for " + procedure.getName();
                    String line3 = "-- ----------------------------";
                    String dropProcedure = ShellDb2Helper.buildDropIfExistsSql("PROCEDURE", procedure.getName());
                    String createDefinition = procedure.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateProcedure(this.dbName, procedure.getName());
                    // TODO: 去除特定架构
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
     * 转储触发器
     *
     * @throws Exception 异常
     */
    protected void dumpTrigger() throws Exception {
        List<Db2Trigger> triggers = this.dbClient.selectTriggers(this.dbName);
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
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.dbName, trigger.getName());
                    // TODO: 去除特定架构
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
        List<Db2Sequence> sequences = this.dbClient.selectSequences(this.dbName);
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
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.dbName, trigger.getName());
                    // TODO: 去除特定架构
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

    private static boolean isSystemGeneratedSequence(String sequenceName) {
        return sequenceName != null && sequenceName.startsWith("ISEQ$$_");
    }

    private static String sqlStatement(String definition) {
        String value = definition == null ? "" : definition.strip();
        return value.endsWith(";") ? value : value + ";";
    }

    private static String sqlPlusBlock(String definition) {
        String value = definition == null ? "" : definition.stripTrailing();
        return value.endsWith("/") ? value : value + "\n/";
    }
}
