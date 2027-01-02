package cn.oyzh.easyshell.influxdb.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.table.DBTableBase;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * InfluxDB 表（measurement）。
 * <p>
 * InfluxDB 的 measurement 等价于关系库中的表，但结构由写入的数据点隐式确定，
 * 没有 CREATE/ALTER/DROP COLUMN 的 DDL 能力；这里仅承载名称、所属库与列定义。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbTable extends DBTableBase implements ObjectCopier<InfluxdbTable>, ObjectComparator<InfluxdbTable> {

    /**
     * 构造 InfluxdbTable 实例
     */
    public InfluxdbTable() {
        super(DBDialect.INFLUXDB);
        this.setType("measurement");
    }

    /**
     * 构造 InfluxdbTable 实例
     *
     * @param name 名称
     */
    public InfluxdbTable(String name) {
        this();
        this.setName(name);
    }

    /**
     * 获取对象类型
     *
     * @return 类型
     */
    public String getType() {
        Object value = this.getData("type");
        return value == null ? "measurement" : String.valueOf(value);
    }

    /**
     * 设置对象类型
     *
     * @param type 类型
     */
    public void setType(String type) {
        this.putData("type", type);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    @SuppressWarnings("unchecked")
    public DBColumns<InfluxdbColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<InfluxdbColumn>) columns : null;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<InfluxdbColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(List<InfluxdbColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 获取行数
     *
     * @return 行数
     */
    public Long getRowCount() {
        Object value = this.getData("rowCount");
        return value instanceof Number number ? number.longValue() : null;
    }

    /**
     * 设置行数
     *
     * @param rowCount 行数
     */
    public void setRowCount(Long rowCount) {
        this.putData("rowCount", rowCount);
    }

    @Override
    public void copy(InfluxdbTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setRowCount(table.getRowCount());
        DBColumns<InfluxdbColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(InfluxdbTable table) {
        return table != null && Objects.equals(table.getName(), this.getName());
    }
}
