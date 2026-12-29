package cn.oyzh.easyshell.data.clickhouse.handler;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.dto.Project;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;



import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordPrimaryKey;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;

import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.IOException;
import java.util.List;

/**
 * Clickhouse数据转储处理器
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseDataDumpHandler extends DBDataDumpHandler {

    /**
     * db客户端
     */
    protected ShellClickhouseClient dbClient;

    /**
     * 构造 Clickhouse数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellClickhouseDataDumpHandler(ShellClickhouseClient dbClient, String dbName) {
        super(DBDialect.CLICKHOUSE);
        this.dbName = dbName;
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
                    this.dumpTable();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpView();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            } else if (this.dumpType == 2) {
                try {
                    ClickhouseTable table = this.dbClient.selectTable(this.dbClient.tableParam(this.dbName, null, this.tableName));
                    this.dumpTable(table);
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

    /**
     * 转储所有表
     *
     * @throws Exception 异常
     */
    protected void dumpTable() throws Exception {
        List<ClickhouseTable> tables = this.dbClient.selectTables(this.dbName, null);
        if (CollectionUtil.isNotEmpty(tables)) {
            for (ClickhouseTable table : tables) {
                try {
                    this.checkInterrupt();
                    this.dumpTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 转储指定表
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void dumpTable(ClickhouseTable table) throws Exception {
        String line0 = "";
        String line1 = "-- ----------------------------";
        String line2 = "-- Table structure for " + table.getName();
        String line3 = "-- ----------------------------";
        String dropTable = "DROP TABLE IF EXISTS " + DBUtil.wrap(table.getName(), DBDialect.CLICKHOUSE) + ";";
        String createDefinition = this.withoutDatabaseQualifier(table.getCreateDefinition());
        if (!createDefinition.endsWith(";")) {
            createDefinition += ";";
        }
        this.message("Dumping Table " + table.getName());
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTable, createDefinition));
        if (this.isDumpRecord()) {
            this.message("Dumping Records of Table " + table.getName());
            this.dumpRecord(table.getName());
        }
    }

    /**
     * 转储表记录
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    protected void dumpRecord(String tableName) throws Exception {
        long start = 0;
        String line0 = "";
        String line1 = "-- ----------------------------";
        String line2 = "-- Records of " + tableName;
        String line3 = "-- ----------------------------";
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3));
        DBColumns<ClickhouseColumn> columns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.dbName, this.dbName, tableName)));
        while (true) {
            long nextStart = start + this.queryLimit;
            try {
                this.checkInterrupt();
                long start1 = System.currentTimeMillis();
                DBRecordSelectParam<ClickhouseColumn, ClickhouseRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName, null);
                param.setStart(start);
                param.setReadonly(true);
                param.setColumns(columns);
                param.setDbName(this.dbName);
                param.setTableName(tableName);
                param.setLimit((long) this.queryLimit);
                List<ClickhouseRecord> records = this.dbClient.selectRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("Query elapsed: {} ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellClickhouseDataUtil.toInsertSql(columns, records, true, false);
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
     * 转储视图
     *
     * @throws Exception 异常
     */
    protected void dumpView() throws Exception {
        List<ClickhouseView> views = this.dbClient.selectViews(this.dbName, null);
        if (CollectionUtil.isNotEmpty(views)) {
            for (ClickhouseView view : views) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping View " + view.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- View structure for " + view.getName();
                    String line3 = "-- ----------------------------";
                    String dropTable = "DROP VIEW IF EXISTS " + DBUtil.wrap(view.getName(), DBDialect.CLICKHOUSE) + ";";
                    String createDefinition = this.withoutDatabaseQualifier(view.getCreateDefinition());
                    //                String createDefinition = this.dbClient.showCreateView(this.dbName, view.getName());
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
     * 去除建表/建视图语句中的源数据库限定，使转储脚本可在任意目标数据库执行。
     *
     * @param definition 原始定义
     * @return 去除源数据库限定后的定义
     */
    private String withoutDatabaseQualifier(String definition) {
        if (definition == null || definition.isEmpty() || this.dbName == null || this.dbName.isEmpty()) {
            return definition;
        }
        String database = this.dbName;
        StringBuilder result = new StringBuilder(definition.length());
        int length = definition.length();
        int index = 0;
        boolean singleQuote = false;
        while (index < length) {
            char ch = definition.charAt(index);
            if (singleQuote) {
                result.append(ch);
                index++;
                if (ch == '\\' && index < length) {
                    result.append(definition.charAt(index++));
                } else if (ch == '\'') {
                    if (index < length && definition.charAt(index) == '\'') {
                        result.append(definition.charAt(index++));
                    } else {
                        singleQuote = false;
                    }
                }
                continue;
            }
            if (ch == '\'') {
                singleQuote = true;
                result.append(ch);
                index++;
                continue;
            }
            if (ch == '/' && index + 1 < length && definition.charAt(index + 1) == '*') {
                int end = definition.indexOf("*/", index + 2);
                if (end < 0) {
                    result.append(definition, index, length);
                    break;
                }
                result.append(definition, index, end + 2);
                index = end + 2;
                continue;
            }
            if (ch == '-' && index + 1 < length && definition.charAt(index + 1) == '-'
                    && (index + 2 == length || Character.isWhitespace(definition.charAt(index + 2)))) {
                int end = index + 2;
                while (end < length && definition.charAt(end) != '\n') {
                    end++;
                }
                result.append(definition, index, end);
                index = end;
                continue;
            }
            if (ch == '`') {
                int rawStart = index;
                int cursor = index + 1;
                boolean closed = false;
                while (cursor < length) {
                    char current = definition.charAt(cursor);
                    if (current == '`') {
                        if (cursor + 1 < length && definition.charAt(cursor + 1) == '`') {
                            cursor += 2;
                            continue;
                        }
                        cursor++;
                        closed = true;
                        break;
                    }
                    cursor++;
                }
                if (closed) {
                    String raw = definition.substring(rawStart, cursor);
                    String name = raw.substring(1, raw.length() - 1).replace("``", "`");
                    if (name.equals(database)) {
                        int next = skipDatabaseDot(definition, cursor);
                        if (next >= 0) {
                            index = next;
                            continue;
                        }
                    }
                    result.append(raw);
                    index = cursor;
                    continue;
                }
                result.append(ch);
                index++;
                continue;
            }
            if (isIdentifierChar(ch)
                    && (index == 0 || (!isIdentifierChar(definition.charAt(index - 1)) && definition.charAt(index - 1) != '.'))) {
                int cursor = index;
                while (cursor < length && isIdentifierChar(definition.charAt(cursor))) {
                    cursor++;
                }
                String name = definition.substring(index, cursor);
                if (name.equals(database)) {
                    int next = skipDatabaseDot(definition, cursor);
                    if (next >= 0) {
                        index = next;
                        continue;
                    }
                }
                result.append(name);
                index = cursor;
                continue;
            }
            result.append(ch);
            index++;
        }
        return result.toString();
    }

    private static int skipDatabaseDot(String definition, int start) {
        int index = start;
        while (index < definition.length() && Character.isWhitespace(definition.charAt(index))) {
            index++;
        }
        if (index >= definition.length() || definition.charAt(index) != '.') {
            return -1;
        }
        index++;
        while (index < definition.length() && Character.isWhitespace(definition.charAt(index))) {
            index++;
        }
        if (index >= definition.length()) {
            return -1;
        }
        char next = definition.charAt(index);
        if (isIdentifierChar(next) || next == '`' || next == '"') {
            return index;
        }
        return -1;
    }

    private static boolean isIdentifierChar(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_' || ch == '$';
    }

    @Override
    protected void writeHeader() throws IOException {
        String version = this.dbClient.selectVersion();
        String clientCharacter = this.dbClient.selectClientCharacter();
        String header = "/*\n";
        header += " " + Project.load().getName() + " Data Transfer";
        header += "\n\n";
        header += " Source Server : " + this.dbClient.getShellConnect().getName();
        header += "\n";
        header += " Source Server Type : " + this.dbClient.getDialect().name();
        header += "\n";
        header += " Source Server Version : " + version;
        header += "\n";
        header += " Source Host : " + this.dbClient.getShellConnect().getHost();
        header += "\n";
        header += " Source Database : " + this.dbName;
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

        header += "\n\n";        header += "\n";        this.fileWriter.writeLines(List.of(header));
    }

    @Override
    protected void writeTail() throws IOException {
        String tail = "\n";        this.fileWriter.appendLines(List.of(tail));
    }
}
