package cn.oyzh.easyshell.influxdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;

/**
 * InfluxDB 字段（measurement 的 time/tag/field 列）。
 * <p>
 * InfluxDB 没有显式建表语句，列由写入的数据点隐式定义：time 固定为时间主键列，
 * tag 为带索引的字符串标签列，field 为强类型值列（float/integer/unsigned/string/boolean）。
 * 字段与标签的定义无法通过 ALTER 修改。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<InfluxdbColumn> {

    /**
     * 构造 InfluxDB 字段
     */
    public InfluxdbColumn() {
        super(DBDialect.INFLUXDB);
    }

    /**
     * 构造 InfluxDB 字段
     *
     * @param name 字段名称
     */
    public InfluxdbColumn(String name) {
        this();
        this.setName(name);
    }

    /**
     * 构造 InfluxDB 字段
     *
     * @param name    字段名称
     * @param type    字段类型
     * @param tag     是否标签列
     * @param primary 是否主键列
     */
    public InfluxdbColumn(String name, String type, boolean tag, boolean primary) {
        this(name);
        this.setType(ShellInfluxdbHelper.normalizeType(type));
        this.setTag(tag);
        this.setPrimaryKey(primary);
    }

    @Override
    protected boolean designMarkChanged() {
        return false;
    }

    @Override
    protected String defaultColumnType() {
        return "STRING";
    }

    @Override
    public boolean supportAutoIncrement() {
        return false;
    }

    @Override
    public boolean supportDefaultValue() {
        return false;
    }

    /**
     * 是否标签列
     *
     * @return 结果
     */
    public boolean isTag() {
        return Boolean.TRUE.equals(this.getData("tag"));
    }

    /**
     * 设置是否标签列
     *
     * @param tag 结果
     */
    public void setTag(boolean tag) {
        this.putData("tag", tag);
    }

    /**
     * 是否时间列
     *
     * @return 结果
     */
    public boolean isTime() {
        return ShellInfluxdbHelper.TIME_COLUMN.equalsIgnoreCase(this.getName());
    }

    @Override
    public void copy(InfluxdbColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(ShellInfluxdbHelper.normalizeType(column.getType()));
            this.setTag(column.isTag());
            this.setPrimaryKey(column.isPrimaryKey());
            this.setNullable(column.getNullable());
            this.setPosition(column.getPosition());
        }
    }
}
