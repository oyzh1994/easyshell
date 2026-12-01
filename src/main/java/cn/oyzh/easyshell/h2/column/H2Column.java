package cn.oyzh.easyshell.h2.column;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.util.h2.ShellH2ColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBObject;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * H2 字段。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class H2Column extends DBObject implements DBColumn, ObjectCopier<H2Column> {

    /**
     * 普通列类型。
     */
    public static final String KIND_NORMAL = "NORMAL";

    /**
     * 生成列类型。
     */
    public static final String KIND_GENERATED = "GENERATED";

    static {
        ShellH2ColumnUtil.init();
    }

    /**
     * 字段类型属性。
     */
    private StringProperty typeProperty;

    /**
     * 主键属性。
     */
    private BooleanProperty primaryKeyProperty;

    /**
     * 是否唯一。
     */
    private boolean unique;

    /**
     * 字段检查约束。
     */
    private String check;

    /**
     * 数据库中的检查约束名称。
     */
    private String checkName;

    /**
     * 是否隐藏字段。
     */
    private boolean hidden;

    /**
     * 构造 H2 字段。
     */
    public H2Column() {
    }

    /**
     * 构造 H2 字段。
     *
     * @param name 字段名称
     */
    public H2Column(String name) {
        this.setName(name);
    }

    /**
     * 获取字段类型。
     *
     * @return 字段类型
     */
    @Override
    public String getType() {
        return this.typeProperty().get();
    }

    /**
     * 设置字段类型。
     *
     * @param type 字段类型
     */
    @Override
    public void setType(String type) {
        String normalized = type == null ? null : type.trim().toUpperCase(java.util.Locale.ROOT);
        this.typeProperty().set(normalized);
        super.putData("type", normalized);
    }

    /**
     * 获取字段类型属性。
     *
     * @return 字段类型属性
     */
    public StringProperty typeProperty() {
        if (this.typeProperty == null) {
            this.typeProperty = new SimpleStringProperty();
        }
        return this.typeProperty;
    }

    /**
     * 判断字段是否为主键。
     *
     * @return 主键返回 {@code true}
     */
    @Override
    public boolean isPrimaryKey() {
        return this.primaryKeyProperty().get();
    }

    /**
     * 判断字段是否可为空。
     *
     * <p>H2 新字段在未显式声明 NOT NULL 时默认可为空。</p>
     *
     * @return 可为空返回 {@code true}
     */
    @Override
    public boolean isNullable() {
        Boolean nullable = this.getNullable();
        return nullable == null || nullable;
    }

    /**
     * 设置字段是否为主键。
     *
     * @param primaryKey 是否为主键
     */
    @Override
    public void setPrimaryKey(boolean primaryKey) {
        this.primaryKeyProperty().set(primaryKey);
        super.putData("primaryKey", primaryKey);
    }

    /**
     * 判断字段是否为 H2 IDENTITY 自增列。
     *
     * @return 自增列返回 {@code true}
     */
    public boolean isIdentity() {
        return this.isAutoIncrement();
    }

    /**
     * 设置字段是否为 H2 IDENTITY 自增列。
     *
     * @param identity 是否自增
     */
    public void setIdentity(boolean identity) {
        this.setAutoIncrement(identity);
    }

    /**
     * 获取主键属性。
     *
     * @return 主键属性
     */
    public BooleanProperty primaryKeyProperty() {
        if (this.primaryKeyProperty == null) {
            this.primaryKeyProperty = new SimpleBooleanProperty();
        }
        return this.primaryKeyProperty;
    }

    /**
     * 判断字段是否隐藏。
     *
     * @return 隐藏返回 {@code true}
     */
    public boolean isHidden() {
        return this.hidden;
    }

    /**
     * 设置字段是否隐藏。
     *
     * @param hidden 是否隐藏
     */
    public void setHidden(boolean hidden) {
        this.hidden = hidden;
        super.putOriginalData("hidden", hidden);
    }

    /**
     * 判断字段是否唯一。
     *
     * @return 唯一返回 {@code true}
     */
    public boolean isUnique() {
        return this.unique;
    }

    /**
     * 设置字段是否唯一。
     *
     * @param unique 是否唯一
     */
    public void setUnique(boolean unique) {
        this.unique = unique;
        super.putOriginalData("unique", unique);
    }

    /**
     * 获取字段检查约束。
     *
     * @return 检查约束
     */
    public String getCheck() {
        return this.check;
    }

    /**
     * 设置字段检查约束。
     *
     * @param check 检查约束
     */
    public void setCheck(String check) {
        this.check = check;
        super.putOriginalData("check", check);
    }

    /**
     * 获取数据库中的检查约束名称。
     *
     * @return 检查约束名称
     */
    public String getCheckName() {
        return this.checkName;
    }

    /**
     * 设置数据库中的检查约束名称。
     *
     * @param checkName 检查约束名称
     */
    public void setCheckName(String checkName) {
        this.checkName = checkName;
        super.putOriginalData("checkName", checkName);
    }

    /**
     * 字段检查约束是否变更。
     *
     * @return 变更结果
     */
    public boolean isCheckChanged() {
        return super.checkOriginalData("check", this.check);
    }

    /**
     * 清理当前字段类型不适用的属性。
     */
    public void normalizeGeneratedAttributes() {
        if (this.isGenerated()) {
            this.setAutoIncrement(false);
            this.setDefaultValue(null);
        } else {
            this.setGeneratedExpression(null);
        }
    }

    /**
     * 复制 H2 字段。
     *
     * @param column 源字段
     */
    @Override
    public void copy(H2Column column) {
        if (column != null) {
            this.copyColumn(column);
            this.setCheck(column.getCheck());
            this.setHidden(column.isHidden());
            this.setUnique(column.isUnique());
            this.setCheckName(column.getCheckName());
            this.setType(ShellH2ColumnUtil.normalizeType(column.getType()));
            this.setSize(column.getSize() == null ? ShellH2ColumnUtil.parseSize(column.getType()) : column.getSize());
            this.setDigits(column.getDigits() == null ? ShellH2ColumnUtil.parseDigits(column.getType()) : column.getDigits());
        }
    }

    /**
     * 获取数据库方言。
     *
     * @return H2 方言
     */
    @Override
    public DBDialect getDialect() {
        return DBDialect.H2;
    }

    /**
     * 判断字段是否为日期类型。
     *
     * @return 日期类型返回 {@code true}
     */
    @Override
    public boolean isDateType() {
        return ShellH2ColumnUtil.isDateType(this.getType());
    }

    /**
     * 判断字段是否为日期时间类型。
     *
     * @return 日期时间类型返回 {@code true}
     */
    @Override
    public boolean isDateTimeType() {
        return ShellH2ColumnUtil.isDateTimeType(this.getType());
    }

    /**
     * 判断字段是否为时间类型。
     *
     * @return 时间类型返回 {@code true}
     */
    @Override
    public boolean isTimeType() {
        return ShellH2ColumnUtil.isTimeType(this.getType());
    }
}
