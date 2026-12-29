package cn.oyzh.easyshell.data.firebird.handler;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.firebird.object.FirebirdForeignKey;
import cn.oyzh.easyshell.firebird.object.FirebirdFunction;
import cn.oyzh.easyshell.firebird.object.FirebirdIndex;
import cn.oyzh.easyshell.firebird.object.FirebirdProcedure;
import cn.oyzh.easyshell.firebird.object.FirebirdRecord;
import cn.oyzh.easyshell.firebird.object.FirebirdRecordPrimaryKey;
import cn.oyzh.easyshell.firebird.object.FirebirdSequence;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.easyshell.firebird.object.FirebirdTrigger;
import cn.oyzh.easyshell.firebird.object.FirebirdTypeDefinition;
import cn.oyzh.easyshell.firebird.object.FirebirdView;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdDataUtil;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import cn.oyzh.fx.db.index.DBIndexColumn;

/**
 * Firebird数据转储处理器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdDataDumpHandler extends DBDataDumpHandler {

    /**
     * db客户端
     */
    protected ShellFirebirdClient dbClient;

    /**
     * 构造 Firebird数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellFirebirdDataDumpHandler(ShellFirebirdClient dbClient, String schema) {
        super(DBDialect.FIREBIRD);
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
                try {
                    this.dumpSequence();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            } else if (this.dumpType == 2) {
                try {
                    this.dumpType();
                    FirebirdTable table = this.dbClient.selectTable(this.dbClient.tableParam(null, this.schema, this.tableName));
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
     * 转储用户自定义类型；类型必须先于依赖它的表创建。
     *
     * @throws Exception 异常
     */
    protected void dumpType() throws Exception {
        List<FirebirdTypeDefinition> types = this.dbClient.selectTypes(new DBTypeSelectParam(null, this.schema));
        if (CollectionUtil.isEmpty(types)) {
            return;
        }
        for (FirebirdTypeDefinition type : types) {
            this.checkInterrupt();
            this.message("Dumping Type " + type.getName());
            String createDefinition = ShellFirebirdUtil.removeSchema(
                    type.getCreateDefinition(), this.schema);
            if (StringUtil.isBlank(createDefinition)) {
                continue;
            }
            if (!createDefinition.endsWith(";")) {
                createDefinition += ";";
            }
            String line0 = "";
            String line1 = "-- ----------------------------";
            String line2 = "-- Type structure for " + type.getName();
            String line3 = "-- ----------------------------";
            this.fileWriter.appendLines(List.of(line0, line1, line2, line3, createDefinition));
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
        List<FirebirdTable> tables = this.dbClient.selectTables(selectTableParam);
        if (CollectionUtil.isNotEmpty(tables)) {
            // 按外键依赖排序，父表在前
            this.message("sort tables");
            ShellFirebirdUtil.sortTablesInHandler(tables, this.dbClient, this);
            for (FirebirdTable table : tables) {
                try {
                    this.checkInterrupt();
                    this.dumpTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
            //// 传输表实际业务
            //ShellFirebirdUtil.sortTablesByCallback(this.dbClient, tables, (ExceptionConsumer<FirebirdTable>) t -> {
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
    protected void dumpTable(FirebirdTable table) throws Exception {
        String line0 = "";
        String line1 = "-- ----------------------------";
        String line2 = "-- Table structure for " + table.getName();
        String line3 = "-- ----------------------------";
        String createDefinition = table.getCreateDefinition();
        createDefinition = ShellFirebirdUtil.removeSchema(createDefinition, table.getSchema());
        this.message("Dumping Table " + table.getName());
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3));
        for (String statement : createDefinition.split(";\\s*\\n")) {
            String sql = statement.trim();
            if (!sql.isEmpty()) {
                this.fileWriter.appendLine(withTerminator(sql));
            }
        }
        DBColumns<FirebirdColumn> columns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.schema, this.schema, table.getName())));
        if (this.isDumpRecord()) {
            this.message("Dumping Records of Table " + table.getName());
            this.dumpRecord(table, columns);
        }
        this.processedIncr();
    }
    /**
     * 转储表的普通索引。     * <p>
     * 达梦的表定义取自 {@code DBMS_METADATA.GET_DDL('TABLE', ...)}，其中不含普通索引，
     * 而索引定义在建表语句之外。若不再单独写出，整库/单表转储存到目标库后索引会静默丢失。
     *
     * @param table 表
     * @throws Exception 异常
     */
    protected void dumpIndex(FirebirdTable table) throws Exception {
        DBIndexSelectParam param = new DBIndexSelectParam(null, this.schema, null);
        param.setTableName(table.getName());
        List<FirebirdIndex> indexes = this.dbClient.selectIndexes(param);
        if (CollectionUtil.isEmpty(indexes)) {
            return;
        }
        // 主键、唯一约束自带的索引已随建表语句创建，再写一次会因「此列列表已索引」失败
        List<String> constraintIndexes = this.dbClient.selectConstraintIndexNames(null, this.schema, table.getName());
        // 外键约束会自动在外键列上建系统命名索引（INDEX+数字，如 INDEX33596821），
        // 它随建表语句里的 FK 约束一起生成，且达梦禁止用 CREATE OR REPLACE INDEX
        // 重建/替换这种系统索引（报「无效的索引名」）。转储必须跳过它，
        // 否则目标库运行文件到这一段必然报错；用户显式建的普通索引不受影响。
        List<Set<String>> fkColumnSets = this.foreignKeyColumnSets(table);
        this.message("Dumping Indexes of Table " + table.getName());
        for (FirebirdIndex index : indexes) {
            try {
                this.checkInterrupt();
                // 【修复】主键/唯一/外键约束自动创建的系统索引随建表语句生成，名字形如 INDEX+数字，
                // 目标库重建后名称变化且禁止按旧名 DROP/CREATE OR REPLACE（报「无效的索引名」）。
                // 必须跳过，否则运行转储 SQL 失败，并与用户显式索引产生「此列列表已索引」冲突。
                if (constraintIndexes.contains(index.getName())
                        || ShellFirebirdUtil.isSystemGeneratedIndexName(index.getName())
                        || isForeignKeyAutoIndex(index, fkColumnSets)) {
                    continue;
                }
                String definition = this.dbClient.selectIndexDefinition(this.dbClient.index(null, this.schema, index.getName()));
                if (StringUtil.isBlank(definition)) {
                    continue;
                }
                // 转储文件按「剥模式 + 运行文件切模式」落库，索引定义同样要剥掉模式限定
                definition = ShellFirebirdUtil.removeSchema(definition, this.schema);
                String line0 = "";
                String line1 = "-- ----------------------------";
                String line2 = "-- Index structure for " + index.getName();
                String line3 = "-- ----------------------------";
                        this.fileWriter.appendLines(List.of(line0, line1, line2, line3, withTerminator(definition)));
                this.processedIncr();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            }
        }
    }

    /**
     * 查询表上所有外键的列集合（大写），用于识别外键自动索引。
     *
     * @param table 表
     * @return 每个外键一列集合
     */
    private List<Set<String>> foreignKeyColumnSets(FirebirdTable table) {
        List<FirebirdForeignKey> foreignKeys = this.dbClient.selectForeignKeys(
                new DBForeignKeySelectParam(null, this.schema, table.getName()));
        List<Set<String>> sets = new ArrayList<>();
        if (CollectionUtil.isEmpty(foreignKeys)) {
            return sets;
        }
        for (FirebirdForeignKey fk : foreignKeys) {
            List<String> columns = fk.getColumns();
            if (CollectionUtil.isEmpty(columns)) {
                continue;
            }
            Set<String> set = new HashSet<>();
            for (String column : columns) {
                set.add(column.toUpperCase(Locale.ROOT));
            }
            sets.add(set);
        }
        return sets;
    }

    /**
     * 判定索引是否为达梦为外键自动创建的系统索引。
     * <p>
     * 同时满足两个条件才认定：索引名是 {@code INDEX+数字} 的系统命名，
     * 且其列集合恰好等于某个外键的列集合。用户显式创建的普通索引即使建在外键列上，
     * 只要名字不是系统命名格式，就不会被误判。
     *
     * @param index         索引
     * @param fkColumnSets  外键列集合
     * @return 是否外键自动索引
     */
    public static boolean isForeignKeyAutoIndex(FirebirdIndex index, List<Set<String>> fkColumnSets) {
        String name = index.getName();
        if (StringUtil.isBlank(name) || !name.toUpperCase(Locale.ROOT).matches("INDEX\\d+")) {
            return false;
        }
        if (CollectionUtil.isEmpty(fkColumnSets)) {
            return false;
        }
        List<DBIndexColumn> indexColumns = index.getColumns();
        if (CollectionUtil.isEmpty(indexColumns)) {
            return false;
        }
        Set<String> indexSet = new HashSet<>();
        for (DBIndexColumn column : indexColumns) {
            indexSet.add(column.getColumnName().toUpperCase(Locale.ROOT));
        }
        for (Set<String> fkColumns : fkColumnSets) {
            if (fkColumns.equals(indexSet)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 转储表记录
     *
     * @param table   表
     * @param columns 字段列表
     * @throws Exception 异常
     */
    protected void dumpRecord(FirebirdTable table, DBColumns<FirebirdColumn> columns) throws Exception {        String tableName = table.getName();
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
                DBRecordSelectParam<FirebirdColumn, FirebirdRecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.schema);
                param.setStart(start);
                param.setReadonly(true);
                param.setColumns(columns);
                param.setSchema(this.schema);
                param.setTableName(tableName);
                param.setLimit((long) this.queryLimit);
                List<FirebirdRecord> records = this.dbClient.selectRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("Query elapsed: {} ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellFirebirdDataUtil.toInsertSql(columns, records, true);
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
        List<FirebirdView> views = this.dbClient.selectViews(null, this.schema);
        if (CollectionUtil.isNotEmpty(views)) {
            for (FirebirdView view : views) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping View " + view.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- View structure for " + view.getName();
                    String line3 = "-- ----------------------------";
                                String createDefinition = view.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateView(this.schema, view.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(view.getSchema(), this.dialect) + ".", "");
                    createDefinition = ShellFirebirdUtil.removeSchema(createDefinition, view.getSchema());
                    if (!createDefinition.endsWith(";")) {
                        createDefinition += ";";
                    }
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, createDefinition));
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
        List<FirebirdFunction> functions = this.dbClient.selectFunctions(null, this.schema);
        if (CollectionUtil.isNotEmpty(functions)) {
            for (FirebirdFunction function : functions) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Function " + function.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Function structure for " + function.getName();
                    String line3 = "-- ----------------------------";
                                String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    String createDefinition = function.getCreateDefinition();
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                String createDefinition = this.dbClient.showCreateFunction(this.schema, function.getName());
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(function.getSchema(), this.dialect) + ".", "");
                    createDefinition = ShellFirebirdUtil.removeSchema(createDefinition, function.getSchema());
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, line4, createDefinition, line5, line6));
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
        List<FirebirdProcedure> procedures = this.dbClient.selectProcedures(null, this.schema);
        if (CollectionUtil.isNotEmpty(procedures)) {
            for (FirebirdProcedure procedure : procedures) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Procedure " + procedure.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Procedure structure for " + procedure.getName();
                    String line3 = "-- ----------------------------";
                                String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    String createDefinition = procedure.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateProcedure(this.schema, procedure.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(procedure.getSchema(), this.dialect) + ".", "");
                    createDefinition = ShellFirebirdUtil.removeSchema(createDefinition, procedure.getSchema());
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, line4, createDefinition, line5, line6));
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
        List<FirebirdTrigger> triggers = this.dbClient.selectTriggers(DBTriggerSelectParam.of(null, this.schema, null));
        if (CollectionUtil.isNotEmpty(triggers)) {
            for (FirebirdTrigger trigger : triggers) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Trigger " + trigger.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Trigger structure for " + trigger.getName();
                    String line3 = "-- ----------------------------";
                                String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    String createDefinition = trigger.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.schema, trigger.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(trigger.getSchema(), this.dialect) + ".", "");
                    createDefinition = ShellFirebirdUtil.removeSchema(createDefinition, trigger.getSchema());
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, line4, createDefinition, line5, line6));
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
        List<FirebirdSequence> sequences = this.dbClient.selectSequences(
                new DBSequenceSelectParam(null, this.schema, null));
        if (CollectionUtil.isNotEmpty(sequences)) {
            for (FirebirdSequence trigger : sequences) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Sequence " + trigger.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Sequence structure for " + trigger.getName();
                    String line3 = "-- ----------------------------";
                                String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    String createDefinition = trigger.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.schema, trigger.getName());
                    // 旧实现按特定架构正则处理模式名，已由当前 Schema 处理逻辑取代
                    //                createDefinition = createDefinition.replaceFirst(DBUtil.wrap(trigger.getSchema(), this.dialect) + ".", "");
                    createDefinition = ShellFirebirdUtil.removeSchema(createDefinition, trigger.getSchema());
                    // 【修复】与数据传输对齐：GET_DDL 回读的 START WITH 与 MINVALUE/MAXVALUE
                    // 在序列值推进后可能冲突，原样写出运行报 -3605「MINVALUE 不能大于当前值」。
                    createDefinition = ShellFirebirdUtil.normalizeSequenceCreateDdl(createDefinition);
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, line4, createDefinition, line5, line6));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 补全sql定义结尾的分号
     *
     * @param definition sql定义
     * @return 补全后的sql定义
     */
    private static String withTerminator(String definition) {
        if (StringUtil.isBlank(definition)) {
            return "";
        }
        definition = definition.stripTrailing();
        return definition.endsWith(";") ? definition : definition + ";";
    }
}
