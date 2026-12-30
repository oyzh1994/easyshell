package cn.oyzh.easyshell.data.tdengine.handler;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineDataUtil;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.generator.TdengineDdlUtil;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineRecord;
import cn.oyzh.easyshell.tdengine.object.TdengineRecordPrimaryKey;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TDengine 数据库间表/超级表与数据传输处理器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellTdengineClient sourceClient;

    private ShellTdengineClient targetClient;

    private List<DBDataTransportObject> tables;

    public ShellTdengineDataTransportHandler() {
        super(DBDialect.TDENGINE);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        if (CollectionUtil.isNotEmpty(this.tables)) {
            List<TdengineTable> targets = new ArrayList<>();
            for (DBDataTransportObject object : this.tables) {
                if (object == null || StringUtil.isBlank(object.getName())) {
                    continue;
                }
                DBTableSelectParam selectParam = new DBTableSelectParam(this.sourceDatabase, null);
                selectParam.setTableName(object.getName());
                TdengineTable table = this.sourceClient.selectTable(selectParam);
                if (table == null) {
                    this.handleFailure(new IllegalArgumentException("Source TDengine table does not exist: " + object.getName()),
                            this.isContinueWithErrors());
                    continue;
                }
                targets.add(table);
            }
            // 超级表必须先于子表创建，普通表与子表按名称稳定排序
            targets.sort(Comparator.comparingInt(ShellTdengineDataTransportHandler::transferOrder)
                    .thenComparing(TdengineTable::getName));
            for (TdengineTable table : targets) {
                this.checkInterrupt();
                try {
                    this.transportTable(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleFailure(ex, this.isContinueWithErrors());
                }
            }
        }
        this.message("Transport Finished");
    }

    private static int transferOrder(TdengineTable table) {
        if (table.isStable()) {
            return 0;
        }
        if (table.isChild()) {
            return 2;
        }
        return 1;
    }

    private void transportTable(TdengineTable table) throws Exception {
        String tableName = table.getName();
        String createTable = this.sourceClient.showCreateTable(table);
        if (StringUtil.isBlank(createTable)) {
            throw new IllegalArgumentException("Source TDengine table definition is empty: " + tableName);
        }
        TdengineTable targetTable = new TdengineTable(tableName);
        targetTable.setType(table.getType());
        targetTable.setStableName(table.getStableName());
        targetTable.setDbName(this.targetDatabase);
        this.targetClient.dropTableIfExists(targetTable);
        this.message("Drop Table " + tableName);
        this.targetClient.executeSqlSimple(this.targetDatabase, null,
                TdengineDdlUtil.stripSemicolon(this.rewriteDatabase(createTable)));
        this.message("Create Table " + tableName);
        // 超级表自身的行分布在其子表中，数据传输由子表对象负责复制数据
        if (this.dataType != 1 && !table.isStable()) {
            this.message("Transport Table " + tableName + " Starting");
            List<TdengineColumn> columns = this.sourceClient.selectColumns(
                    new DBColumnSelectParam(this.sourceDatabase, null, tableName));
            if (!columns.isEmpty()) {
                for (TdengineColumn column : columns) {
                    column.setDbName(this.targetDatabase);
                }
                DBColumns<TdengineColumn> dbColumns = new DBColumns<>(columns);
                long start = 0;
                while (true) {
                    this.checkInterrupt();
                    DBRecordSelectParam<TdengineColumn, TdengineRecordPrimaryKey> param =
                            new DBRecordSelectParam<>(this.sourceDatabase, null);
                    param.setStart(start);
                    param.setReadonly(true);
                    param.setTableName(tableName);
                    param.setDbName(this.sourceDatabase);
                    param.setLimit((long) this.selectLimit);
                    List<TdengineRecord> records = this.sourceClient.selectRecords(param);
                    if (CollectionUtil.isEmpty(records)) {
                        break;
                    }
                    this.addInsert(ShellTdengineDataUtil.toInsertSql(dbColumns, records));
                    start += records.size();
                    this.processed(0);
                    if (records.size() < this.selectLimit) {
                        break;
                    }
                }
                this.doBatchInsert();
            }
            this.message("Transport Table " + tableName + " Finished");
        }
    }

    private String rewriteDatabase(String sql) {
        if (StringUtil.isBlank(sql) || StringUtil.equalsIgnoreCase(this.sourceDatabase, this.targetDatabase)) {
            return sql;
        }
        String source = this.sourceDatabase;
        String target = this.targetDatabase;
        String rewritten = sql.replace("`" + source + "`.", "`" + target + "`.");
        return rewritten.replaceAll("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(source) + "\\.",
                Matcher.quoteReplacement(target + "."));
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        try {
            int result = this.targetClient.insertBatch(this.targetDatabase, null, list, parallel);
            this.processedIncr(result);
        } catch (Exception ex) {
            this.processedDecr(list.size());
            throw ex;
        }
    }

    public ShellTdengineClient getSourceClient() {
        return sourceClient;
    }

    public void setSourceClient(ShellTdengineClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    public ShellTdengineClient getTargetClient() {
        return targetClient;
    }

    public void setTargetClient(ShellTdengineClient targetClient) {
        this.targetClient = targetClient;
    }

    public List<DBDataTransportObject> getTables() {
        return tables;
    }

    public void setTables(List<DBDataTransportObject> tables) {
        this.tables = tables;
    }
}