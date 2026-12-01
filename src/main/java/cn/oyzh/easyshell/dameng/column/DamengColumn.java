package cn.oyzh.easyshell.dameng.column;

import cn.oyzh.common.object.Destroyable;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.util.DBUtil;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.Objects;

/**
 * 达梦数据库字段信息
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengColumn extends DBObject implements DBColumn, ObjectCopier<DamengColumn>, Destroyable {

    public static final String KIND_NORMAL = "NORMAL";

    public static final String KIND_GENERATED = "GENERATED";

    /**
     * 字段类型
     */
    private StringProperty typeProperty;

    /**
     * 字段值
     */
    private StringProperty valueProperty;

    /**
     * 主键属性
     */
    private SimpleBooleanProperty primaryKeyProperty;

    /**
     * 构造达梦数据库字段
     */
    public DamengColumn() {

    }

    /**
     * 构造达梦数据库字段
     *
     * @param name 字段名称
     */
    public DamengColumn(String name) {
        this.setName(name);
    }

    @Override
    public void setType(String type) {
        if (type != null) {
            type = type.toUpperCase();
        }
        this.typeProperty().set(type);
        super.putData("type", type);
    }

    /**
     * 获取按字段类型修正后的默认值
     *
     * @return 修正后的默认值
     */
    public Object getDefaultValueFix() {
        Object defaultValue = this.getDefaultValue();
        if (defaultValue == null) {
            return null;
        }
        // 序列
        if (this.isDefaultValueSequence()) {
            return defaultValue;
        }
        String valStr = defaultValue.toString();
        if (this.supportInteger()) {
            if (StringUtil.isBlank(valStr) || StringUtil.equalsIgnoreCase(valStr, "null")) {
                return null;
            }
            if (RegexUtil.isNumber(valStr)) {
                return NumberUtil.toLong(valStr);
            }
        }
        if (this.supportDigits()) {
            if (StringUtil.isBlank(valStr) || StringUtil.equalsIgnoreCase(valStr, "null")) {
                return null;
            }
            if (RegexUtil.isDecimal(valStr)) {
                return NumberUtil.toDouble(valStr);
            }
        }
        if (this.supportTimestamp()) {
            if (StringUtil.equalsIgnoreCase(valStr, "null")) {
                return null;
            }
            if (StringUtil.equalsIgnoreCase(valStr, "CURRENT_TIMESTAMP()")) {
                return valStr;
            }
        }
        return DBUtil.wrapData(defaultValue, DBDialect.DAMENG);
    }

    /**
     * 是否需要重建字段。
     *
     * <p>达梦的 MODIFY 不会移除虚列表达式，因此普通列和虚列互换都需要重建。</p>
     *
     * @return 结果
     */
    public boolean requiresGeneratedColumnRebuild() {
        return !this.isCreated() && !this.isDeleted() && this.isGeneratedChanged();
    }

    @Override
    public boolean isVirtual() {
        return this.isGenerated();
    }

    /**
     * 是否为用户自定义复杂类型。
     *
     * @return 结果
     */
    public boolean isUserDefinedType() {
        if (StringUtil.isBlank(this.getType())) {
            return false;
        }
        return DBColumnFieldManager.fieldNames(DBDialect.DAMENG).stream()
                .noneMatch(type -> Objects.equals(type.trim().toUpperCase(),
                        this.getType().trim().toUpperCase()));
    }


    /**
     * 设置字段值
     *
     * @param value 字段值
     */
    public void setValue(String value) {
        this.valueProperty().setValue(value);
        super.putData("value", value);
    }

    /**
     * 获取推荐长度
     *
     * @return 推荐长度
     */
    public Integer suggestSize() {
        return DBColumnFieldManager.suggestSize(DBDialect.DAMENG, this.getType());
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.DAMENG;
    }

    @Override
    public boolean isYearType() {
        return ShellDamengColumnUtil.isYearType(this.getType());
    }

    @Override
    public boolean isDateType() {
        return ShellDamengColumnUtil.isDateType(this.getType());
    }

    @Override
    public boolean isDateTimeType() {
        return ShellDamengColumnUtil.isDateTimeType(this.getType());
    }

    @Override
    public boolean isTimeType() {
        return ShellDamengColumnUtil.isTimeType(this.getType());
    }

    /**
     * 获取主键属性
     *
     * @return 主键属性
     */
    public SimpleBooleanProperty primaryKeyProperty() {
        if (this.primaryKeyProperty == null) {
            this.primaryKeyProperty = new SimpleBooleanProperty();
        }
        return this.primaryKeyProperty;
    }

    @Override
    public boolean isPrimaryKey() {
        return this.primaryKeyProperty != null && this.primaryKeyProperty.get();
    }

    @Override
    public void setPrimaryKey(boolean primaryKey) {
        this.primaryKeyProperty().set(primaryKey);
        super.putOriginalData("primaryKey", primaryKey);
    }

    /**
     * 清理普通列和生成列互斥属性。
     */
    public void normalizeGeneratedAttributes() {
        if (this.isGenerated()) {
            this.setAutoIncrement(false);
            this.setAutoIncrementType(null);
            this.setDefaultValue(null);
            this.setUpdateOnCurrentTimestamp(false);
        } else {
            this.setGeneratedExpression(null);
            if (this.isGeneratedChanged()) {
                // 虚列表达式存放在数据字典 DATA_DEFAULT 中，转回普通列时必须移除。
                this.setDefaultValue(null);
            }
        }
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName())
                || StringUtil.isBlank(this.getType())
                || (this.isGenerated() && StringUtil.isBlank(this.getGeneratedExpression()));
    }

    /**
     * 复制达梦字段。
     *
     * @param column 源字段
     */
    @Override
    public void copy(DamengColumn column) {
        if (column != null) {
            this.copyColumn(column);
        }
    }

    @Override
    public String getType() {
        return this.typeProperty == null ? null : this.typeProperty.get();
    }

    /**
     * 获取字段类型属性
     *
     * @return 字段类型属性
     */
    public StringProperty typeProperty() {
        if (this.typeProperty == null) {
            this.typeProperty = new SimpleStringProperty();
        }
        return typeProperty;
    }

    /**
     * 获取字段值属性
     *
     * @return 字段值属性
     */
    public StringProperty valueProperty() {
        if (this.valueProperty == null) {
            this.valueProperty = new SimpleStringProperty();
        }
        return valueProperty;
    }

    @Override
    public void destroy() {
        if (this.typeProperty != null) {
            this.typeProperty.unbind();
        }
        if (this.valueProperty != null) {
            this.valueProperty.unbind();
        }
        if (this.primaryKeyProperty != null) {
            this.primaryKeyProperty.unbind();
        }
        super.destroy();
    }
}
