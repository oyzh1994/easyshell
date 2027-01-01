package cn.oyzh.easyshell.query.influxdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.influxdb.object.InfluxdbColumn;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;

import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * InfluxDB 查询结果。
 * <p>
 * InfluxDB 通过 HTTP API 返回 JSON（series/columns/values），没有 JDBC ResultSet，
 * 结果列与记录由客户端解析后直接填充；空结果集（如 SELECT 不存在的 measurement）也视为成功。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbQueryResult extends DBExecuteResult<DBColumn, InfluxdbRecord> {

    /**
     * 可写入的基础 measurement 名（仅完整字段的单表 SELECT 支持）
     */
    private String updatableTable;

    /**
     * 查询影响的 series 名称
     */
    private String seriesName;

    /**
     * 是否完整字段查询
     */
    private boolean fullColumn;

    /**
     * 构造 InfluxDB 查询结果
     */
    public ShellInfluxdbQueryResult() {
    }

    /**
     * 构造 InfluxDB 查询结果
     *
     * @param success 是否成功
     * @param msg     错误信息
     */
    public ShellInfluxdbQueryResult(boolean success, String msg) {
        this.success = success;
        this.msg = msg;
    }

    @Override
    protected DBColumns<DBColumn> parseColumns(ResultSet resultSet) throws Exception {
        throw new UnsupportedOperationException("InfluxDB query results are parsed from HTTP JSON");
    }

    @Override
    protected InfluxdbRecord createRecord(DBColumns<DBColumn> columns, boolean readonly) {
        return new InfluxdbRecord(columns, readonly);
    }

    /**
     * 设置查询结果列
     *
     * @param columns 列定义
     */
    public void setResultColumns(List<InfluxdbColumn> columns) {
        List<DBColumn> list = new ArrayList<>();
        if (columns != null) {
            for (InfluxdbColumn column : columns) {
                list.add(column);
            }
        }
        this.columns = new DBColumns<>(list);
    }

    /**
     * 设置查询结果记录
     *
     * @param records 记录列表
     */
    public void setResultRecords(List<InfluxdbRecord> records) {
        this.records = records == null ? List.of() : records;
    }

    /**
     * 设置可写入的基础 measurement
     *
     * @param updatableTable measurement 名称
     */
    public void setUpdatableTable(String updatableTable) {
        this.updatableTable = updatableTable;
    }

    /**
     * 获取可写入的基础 measurement
     *
     * @return measurement 名称，不可写入时为 null
     */
    public String getUpdatableTable() {
        return this.updatableTable;
    }

    /**
     * 获取 series 名称
     *
     * @return series 名称
     */
    public String getSeriesName() {
        return this.seriesName;
    }

    /**
     * 设置 series 名称
     *
     * @param seriesName series 名称
     */
    public void setSeriesName(String seriesName) {
        this.seriesName = seriesName;
    }

    /**
     * 设置只读标记
     *
     * @param readonly 是否只读
     */
    public void setReadonly(boolean readonly) {
        this.readonly = readonly;
    }

    @Override
    public boolean isFullColumn() {
        return this.fullColumn;
    }

    @Override
    public void setFullColumn(boolean fullColumn) {
        this.fullColumn = fullColumn;
    }

    @Override
    public boolean isUpdatable() {
        return !this.readonly && this.fullColumn
                && StringUtil.isNotBlank(this.tableName())
                && StringUtil.isNotBlank(this.updatableTable);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public List<InfluxdbColumn> getColumnList() {
        List<InfluxdbColumn> list = new ArrayList<>();
        if (this.columns != null) {
            for (DBColumn column : this.columns) {
                if (column instanceof InfluxdbColumn influxdbColumn) {
                    list.add(influxdbColumn);
                }
            }
        }
        return list;
    }

    /**
     * 获取记录列表
     *
     * @return 记录列表
     */
    @SuppressWarnings("unchecked")
    public List<InfluxdbRecord> getRecordList() {
        return this.records == null ? List.of() : (List<InfluxdbRecord>) this.records;
    }

    /**
     * 附加错误信息
     *
     * @param message 错误信息
     */
    public void appendMessage(String message) {
        if (StringUtil.isBlank(message)) {
            return;
        }
        if (StringUtil.isBlank(this.msg)) {
            this.msg = message;
        } else {
            this.msg = this.msg + "\n" + message;
        }
    }

    /**
     * 构造时间列
     *
     * @param tableName measurement 名称
     * @param dbName    数据库名称
     * @return 时间列
     */
    public static InfluxdbColumn timeColumn(String tableName, String dbName) {
        InfluxdbColumn column = new InfluxdbColumn("time", "TIMESTAMP", false, true);
        column.setDbName(dbName);
        column.setSchema(dbName);
        column.setTableName(tableName);
        column.setPosition(0);
        return column;
    }

    /**
     * 构造普通列
     *
     * @param name      列名
     * @param type      类型
     * @param tableName measurement 名称
     * @param dbName    数据库名称
     * @param position  位置
     * @return 列
     */
    public static InfluxdbColumn column(String name, String type, String tableName, String dbName, int position) {
        InfluxdbColumn column = new InfluxdbColumn(name, type,
                "TAG".equalsIgnoreCase(type),
                "time".equalsIgnoreCase(name));
        column.setDbName(dbName);
        column.setSchema(dbName);
        column.setTableName(tableName);
        column.setPosition(position);
        return column;
    }

    /**
     * 标记方言
     *
     * @return 方言
     */
    public DBDialect dialect() {
        return DBDialect.INFLUXDB;
    }
}
