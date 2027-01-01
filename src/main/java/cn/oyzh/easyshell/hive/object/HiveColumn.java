package cn.oyzh.easyshell.hive.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hive 字段。
 * <p>
 * 支持标量类型（TINYINT/SMALLINT/INT/BIGINT/FLOAT/DOUBLE/DECIMAL/BOOLEAN/STRING/VARCHAR/CHAR/
 * DATE/TIMESTAMP/BINARY）与复杂类型（ARRAY/MAP/STRUCT/UNIONTYPE）。复杂类型的完整定义保存在
 * {@code fullType} 中（如 {@code array<string>}），{@code type} 只保存基础类型名；
 * 支持列注释、默认值（Hive 4 DEFAULT 约束）与分区列（PARTITIONED BY）。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<HiveColumn> {

    /**
     * 构造 Hive 字段
     */
    public HiveColumn() {
        super(DBDialect.HIVE);
    }

    /**
     * 构造 Hive 字段
     *
     * @param name 字段名称
     */
    public HiveColumn(String name) {
        this();
        this.setName(name);
    }

    @Override
    protected boolean designMarkChanged() {
        return true;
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
        return true;
    }

    /**
     * 获取完整类型定义（复杂类型如 {@code array<string>}）
     *
     * @return 完整类型定义
     */
    public String getFullType() {
        return this.getDataString("fullType");
    }

    /**
     * 设置完整类型定义
     *
     * @param fullType 完整类型定义
     */
    public void setFullType(String fullType) {
        this.putContextData("fullType", fullType);
    }

    /**
     * 是否为分区列（PARTITIONED BY）
     *
     * @return 结果
     */
    public boolean isPartition() {
        return Boolean.TRUE.equals(this.getData("partition"));
    }

    /**
     * 设置是否为分区列
     *
     * @param partition 结果
     */
    public void setPartition(boolean partition) {
        this.putData("partition", partition);
    }

    /**
     * 分区标记是否变更
     *
     * @return 结果
     */
    public boolean isPartitionChanged() {
        return Boolean.TRUE.equals(this.changedFlag().get("partition"));
    }

    /**
     * 是否支持勾选为分区列
     *
     * @return 结果
     */
    public boolean supportPartition() {
        return ShellHiveColumnUtil.supportPartitionType(this.getType());
    }

    @Override
    public void copy(HiveColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setType(column.getType());
            this.setFullType(column.getFullType());
            this.setPartition(column.isPartition());
        }
    }

    /**
     * 转换为字段集合
     *
     * @param columns 字段列表
     * @return 字段集合
     */
    public static DBColumns<HiveColumn> toColumns(List<HiveColumn> columns) {
        return columns == null ? null : new DBColumns<>(new ArrayList<>(columns));
    }

    /**
     * 获取用于 DDL 的完整类型名
     *
     * @return 类型名
     */
    public String typeName() {
        return ShellHiveColumnUtil.toDdlType(this);
    }

    /**
     * 获取带数据库限定的字段引用
     *
     * @return 字段引用
     */
    public String qualifiedName() {
        return ShellHiveHelper.quote(this.getName());
    }

    /**
     * 获取规范化基础类型
     *
     * @return 基础类型
     */
    public String baseType() {
        return ShellHiveColumnUtil.normalizeType(this.getType());
    }

    /**
     * 是否复杂类型
     *
     * @return 结果
     */
    public boolean isComplexType() {
        return ShellHiveColumnUtil.isComplexType(this.getType());
    }

    /**
     * 是否字符串类型
     *
     * @return 结果
     */
    public boolean isStringType() {
        return ShellHiveColumnUtil.isTextType(this.getType());
    }

    /**
     * 获取大写基础类型
     *
     * @return 基础类型
     */
    public String upperType() {
        return this.baseType().toUpperCase(Locale.ROOT);
    }
}
