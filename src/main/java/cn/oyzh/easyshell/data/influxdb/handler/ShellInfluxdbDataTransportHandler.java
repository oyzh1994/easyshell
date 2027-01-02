package cn.oyzh.easyshell.data.influxdb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.influxdb.ShellInfluxdbDataSqlUtil;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.data.handler.DBDataTransportHandler;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * InfluxDB 数据库间 measurement 与数据传输处理器。
 * <p>
 * InfluxDB 不支持视图、外键与二级索引，传输仅涉及 measurement 的点数据：
 * 目标端先删除同名 measurement，再通过行协议批量写入。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbDataTransportHandler extends DBDataTransportHandler<String> {

    private ShellInfluxdbClient sourceClient;

    private ShellInfluxdbClient targetClient;

    private List<DBDataTransportObject> tables;

    private List<DBDataTransportObject> views;

    /**
     * 构造 ShellInfluxdbDataTransportHandler 实例
     */
    public ShellInfluxdbDataTransportHandler() {
        super(DBDialect.INFLUXDB);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Transport Starting");
        String sourceUrl = ShellInfluxdbHelper.connectionUrl(
                ShellInfluxdbHelper.connConfig(this.sourceClient.getShellConnect()));
        String targetUrl = ShellInfluxdbHelper.connectionUrl(
                ShellInfluxdbHelper.connConfig(this.targetClient.getShellConnect()));
        if (StringUtil.equalsIgnoreCase(sourceUrl, targetUrl)
                && StringUtil.equalsIgnoreCase(this.sourceClient.databaseName(this.sourceDatabase),
                this.targetClient.databaseName(this.targetDatabase))) {
            throw new IllegalArgumentException("Source and target InfluxDB databases must be different");
        }
        if (this.tables != null) {
            for (DBDataTransportObject table : this.tables) {
                this.checkInterrupt();
                if (table == null || StringUtil.isBlank(table.getName())) {
                    continue;
                }
                try {
                    this.transportTable(table.getName());
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleFailure(ex, this.isContinueWithErrors());
                }
            }
        }
        this.doBatchInsert();
        this.message("Transport Finished");
    }

    /**
     * 执行transport表处理
     *
     * @param tableName 表名称
     * @throws Exception 异常
     */
    private void transportTable(String tableName) throws Exception {
        List<InfluxdbColumn> columns = this.sourceClient.selectColumns(
                new DBColumnSelectParam(this.sourceDatabase, null, tableName));
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Source InfluxDB table does not exist: " + tableName);
        }
        this.targetClient.executeSqlSimple(this.targetDatabase, null,
                "DROP MEASUREMENT " + ShellInfluxdbHelper.quote(tableName));
        if (this.dataType != 1) {
            List<InfluxdbColumn> insertColumns = new ArrayList<>(columns);
            long offset = 0;
            while (true) {
                this.checkInterrupt();
                List<Map<String, Object>> records = ShellInfluxdbDataSqlUtil.selectRecordValues(
                        this.sourceClient, this.sourceDatabase, tableName, insertColumns, offset, this.selectLimit);
                if (records.isEmpty()) {
                    break;
                }
                for (Map<String, Object> record : records) {
                    String line = ShellInfluxdbDataSqlUtil.toInsertSql(tableName, insertColumns, record);
                    if (StringUtil.isNotBlank(line)) {
                        this.addInsert(line);
                    }
                }
                offset += records.size();
                if (records.size() < this.selectLimit) {
                    break;
                }
            }
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        if (this.isContinueWithErrors()) {
            for (String line : list) {
                try {
                    int result = this.targetClient.insertBatch(this.targetDatabase, null, List.of(line), false);
                    this.processedIncr(result);
                } catch (Exception ex) {
                    this.handleFailure(ex, true);
                }
            }
        } else {
            try {
                int result = this.targetClient.insertBatch(this.targetDatabase, null, list, false);
                this.processedIncr(result);
            } catch (Exception ex) {
                this.handleFailure(ex, false);
            }
        }
    }

    @Override
    public boolean enableParallel() {
        return false;
    }

    /**
     * 设置来源客户端
     *
     * @param sourceClient 来源客户端
     */
    public void setSourceClient(ShellInfluxdbClient sourceClient) {
        this.sourceClient = sourceClient;
    }

    /**
     * 设置目标客户端
     *
     * @param targetClient 目标客户端
     */
    public void setTargetClient(ShellInfluxdbClient targetClient) {
        this.targetClient = targetClient;
    }

    /**
     * 设置Tables
     *
     * @param tables 参数
     */
    public void setTables(List<DBDataTransportObject> tables) {
        this.tables = tables;
    }

    /**
     * 设置Views
     *
     * @param views 参数
     */
    public void setViews(List<DBDataTransportObject> views) {
        this.views = views;
    }
}
