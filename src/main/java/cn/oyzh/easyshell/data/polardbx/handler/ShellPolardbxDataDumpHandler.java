package cn.oyzh.easyshell.data.polardbx.handler;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.dto.Project;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxHelper;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.polardbx.object.PolardbxEvent;
import cn.oyzh.easyshell.polardbx.object.PolardbxFunction;
import cn.oyzh.easyshell.polardbx.object.PolardbxProcedure;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecord;
import cn.oyzh.easyshell.polardbx.object.PolardbxRecordPrimaryKey;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.easyshell.polardbx.object.PolardbxTrigger;
import cn.oyzh.easyshell.polardbx.object.PolardbxView;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.util.DBUtil;

import java.io.IOException;
import java.util.List;

/**
 * Polardbx数据转储处理器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPolardbxDataDumpHandler extends DBDataDumpHandler {

    /**
     * db客户端
     */
    protected ShellPolardbxClient dbClient;

    /**
     * 构造 Polardbx数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellPolardbxDataDumpHandler(ShellPolardbxClient dbClient, String dbName) {
        super(DBDialect.POLARDBX);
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
                    this.dumpEvent();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            } else if (this.dumpType == 2) {
                try {
                    PolardbxTable table = this.dbClient.selectTable(this.dbClient.tableParam(this.dbName, null, this.tableName));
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
        List<PolardbxTable> tables = this.dbClient.selectTables(this.dbName, null);
        if (CollectionUtil.isNotEmpty(tables)) {
            for (PolardbxTable table : tables) {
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
    protected void dumpTable(PolardbxTable table) throws Exception {
        String line0 = "";
        String line1 = "-- ----------------------------";
        String line2 = "-- Table structure for " + table.getName();
        String line3 = "-- ----------------------------";
        String dropTable = "DROP TABLE IF EXISTS " + DBUtil.wrap(table.getName(), DBDialect.POLARDBX) + ";";
        String createDefinition = table.getCreateDefinition();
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
        DBColumns<PolardbxColumn> columns = new DBColumns<>(this.dbClient.selectColumns(new DBColumnSelectParam(this.dbName, this.dbName, tableName)));
        while (true) {
            long nextStart = start + this.queryLimit;
            try {
                this.checkInterrupt();
                long start1 = System.currentTimeMillis();
                DBRecordSelectParam<PolardbxColumn, PolardbxRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName, null);
                param.setStart(start);
                param.setReadonly(true);
                param.setColumns(columns);
                param.setDbName(this.dbName);
                param.setTableName(tableName);
                param.setLimit((long) this.queryLimit);
                List<PolardbxRecord> records = this.dbClient.selectRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("Query elapsed: {} ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellPolardbxDataUtil.toInsertSql(columns, records);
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
        List<PolardbxView> views = this.dbClient.selectViews(this.dbName, null);
        if (CollectionUtil.isNotEmpty(views)) {
            for (PolardbxView view : views) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping View " + view.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- View structure for " + view.getName();
                    String line3 = "-- ----------------------------";
                    String dropTable = "DROP VIEW IF EXISTS " + DBUtil.wrap(view.getName(), DBDialect.POLARDBX) + ";";
                    String createDefinition = view.getCreateDefinition();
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
     * 转储函数
     *
     * @throws Exception 异常
     */
    protected void dumpFunction() throws Exception {
        List<PolardbxFunction> functions = this.dbClient.selectFunctions(this.dbName, null);
        if (CollectionUtil.isNotEmpty(functions)) {
            for (PolardbxFunction function : functions) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Function " + function.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Function structure for " + function.getName();
                    String line3 = "-- ----------------------------";
                    String dropFunction = "DROP FUNCTION IF EXISTS " + DBUtil.wrap(function.getName(), DBDialect.POLARDBX) + ";";
                    String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    // PolarDB-X 的 SHOW CREATE FUNCTION 带库限定名，去掉后才能按执行库落库
                    String createDefinition = ShellPolardbxHelper.unqualifyRoutineDdl(function.getCreateDefinition());
                    //                String createDefinition = this.dbClient.showCreateFunction(this.dbName, function.getName());
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropFunction, line4, createDefinition, line5, line6));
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
        List<PolardbxProcedure> procedures = this.dbClient.selectProcedures(this.dbName, null);
        if (CollectionUtil.isNotEmpty(procedures)) {
            for (PolardbxProcedure procedure : procedures) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Procedure " + procedure.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Procedure structure for " + procedure.getName();
                    String line3 = "-- ----------------------------";
                    String dropProcedure = "DROP PROCEDURE IF EXISTS " + DBUtil.wrap(procedure.getName(), DBDialect.POLARDBX) + ";";
                    String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    // PolarDB-X 的 SHOW CREATE PROCEDURE 带库限定名，去掉后才能按执行库落库
                    String createDefinition = ShellPolardbxHelper.unqualifyRoutineDdl(procedure.getCreateDefinition());
                    //                String createDefinition = this.dbClient.showCreateProcedure(this.dbName, procedure.getName());
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropProcedure, line4, createDefinition, line5, line6));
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
        List<PolardbxTrigger> triggers = this.dbClient.selectTriggers(DBTriggerSelectParam.of(this.dbName, null, null));
        if (CollectionUtil.isNotEmpty(triggers)) {
            for (PolardbxTrigger trigger : triggers) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Trigger " + trigger.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Trigger structure for " + trigger.getName();
                    String line3 = "-- ----------------------------";
                    String dropTrigger = "DROP TRIGGER IF EXISTS " + DBUtil.wrap(trigger.getName(), DBDialect.POLARDBX) + ";";
                    String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    String createDefinition = trigger.getCreateDefinition();
                    //                String createDefinition = this.dbClient.showCreateTrigger(this.dbName, trigger.getName());
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTrigger, line4, createDefinition, line5, line6));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 转储事件
     *
     * @throws Exception 异常
     */
    protected void dumpEvent() throws Exception {
        List<PolardbxEvent> events = this.dbClient.selectEvents(this.dbName, null);
        if (CollectionUtil.isNotEmpty(events)) {
            for (PolardbxEvent event : events) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Event " + event.getName());
                    String line0 = "";
                    String line1 = "-- ----------------------------";
                    String line2 = "-- Event structure for " + event.getName();
                    String line3 = "-- ----------------------------";
                    String dropTrigger = "DROP EVENT IF EXISTS " + DBUtil.wrap(event.getName(), DBDialect.POLARDBX) + ";";
                    String line4 = "delimiter ;;";
                    String line5 = ";;";
                    String line6 = "delimiter ;";
                    String createDefinition = event.getCreateDefinition();
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropTrigger, line4, createDefinition, line5, line6));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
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

        header += "\n\n";
        header += "SET NAMES " + clientCharacter + ";";
        header += "\n";
        header += "SET FOREIGN_KEY_CHECKS = 0;";
        this.fileWriter.writeLines(List.of(header));
    }

    @Override
    protected void writeTail() throws IOException {
        String tail = "\n";
        tail += "SET FOREIGN_KEY_CHECKS = 1;";
        this.fileWriter.appendLines(List.of(tail));
    }
}
