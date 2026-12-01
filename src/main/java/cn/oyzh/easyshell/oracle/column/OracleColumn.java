package cn.oyzh.easyshell.oracle.column;

import cn.oyzh.common.object.Destroyable;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.util.DBUtil;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * Oracle数据库字段信息
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleColumn extends DBObject implements DBColumn, ObjectCopier<OracleColumn>, Destroyable {

    public static final String KIND_NORMAL = "NORMAL";

    public static final String KIND_GENERATED = "GENERATED";

    /**
     * 字段类型
     */
    private StringProperty typeProperty;

    /**
     * 字段类型所属模式，用户自定义对象/集合类型会有值
     */
    private String typeOwner;

    /**
     * 字段类型编码，OBJECT/COLLECTION/ANYDATA等
     */
    private String typeCode;

    /**
     * 对象/集合类型元数据
     */
    private OracleTypeMeta typeMeta;

    /**
     * 主键属性
     */
    private SimpleBooleanProperty primaryKeyProperty;

    /**
     * 自动递增触发器名称
     */
    private String autoIncrementTriggerName;

    /**
     * 自动递增序列名称
     */
    private String autoIncrementSequenceName;

    /**
     * 构造Oracle数据库字段
     */
    public OracleColumn() {

    }

    /**
     * 构造Oracle数据库字段
     *
     * @param name 字段名称
     */
    public OracleColumn(String name) {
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
            if (StringUtil.equalsAnyIgnoreCase(valStr, "CURRENT_TIMESTAMP", "SYSDATE", "SYSTIMESTAMP")) {
                return valStr.toUpperCase();
            }
        }
        return DBUtil.wrapData(defaultValue, DBDialect.ORACLE);
    }

    /**
     * 设置自动递增触发器名称
     *
     * @param triggerName 触发器名称
     */
    public void setAutoIncrementTriggerName(String triggerName) {
        this.autoIncrementTriggerName = triggerName;
    }

    /**
     * 获取自动递增触发器名称
     *
     * @return 结果
     */
    public String getAutoIncrementTriggerName() {
        return this.autoIncrementTriggerName;
    }

    /**
     * 设置自动递增序列名称
     *
     * @param sequenceName 序列名称
     */
    public void setAutoIncrementSequenceName(String sequenceName) {
        this.autoIncrementSequenceName = sequenceName;
    }

    /**
     * 获取自动递增序列名称
     *
     * @return 结果
     */
    public String getAutoIncrementSequenceName() {
        return this.autoIncrementSequenceName;
    }

    /**
     * 获取推荐长度
     *
     * @return 推荐长度
     */
    public Integer suggestSize() {
        return DBColumnFieldManager.suggestSize(DBDialect.ORACLE, this.getType());
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.ORACLE;
    }

    @Override
    public boolean isYearType() {
        return ShellOracleColumnUtil.isYearType(this.getType());
    }

    @Override
    public boolean isDateType() {
        return ShellOracleColumnUtil.isDateType(this.getType());
    }

    @Override
    public boolean isDateTimeType() {
        return ShellOracleColumnUtil.isDateTimeType(this.getType());
    }

    @Override
    public boolean supportTimestamp() {
        return ShellOracleColumnUtil.isDateTimeType(this.getType())
                || DBColumnFieldManager.supportTimestamp(DBDialect.ORACLE, this.getType());
    }

    @Override
    public boolean isTimeType() {
        return ShellOracleColumnUtil.isTimeType(this.getType());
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
        super.putData("primaryKey", primaryKey);
    }

    @Override
    public void copy(OracleColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setVirtual(column.isVirtual());
            this.setTypeOwner(column.getTypeOwner());
            this.setTypeCode(column.getTypeCode());
            this.setTypeMeta(column.getTypeMeta());
            this.setZeroFill(column.getZeroFill());
            this.setAutoIncrementTriggerName(column.getAutoIncrementTriggerName());
            this.setAutoIncrementSequenceName(column.getAutoIncrementSequenceName());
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

    @Override
    public void setGenerated(boolean generated) {
        this.setVirtual(generated);
        if (!generated) {
            this.setGeneratedExpression(null);
        }
        DBColumn.super.setGenerated(false);
    }

    /**
     * 是否为生成列状态是否变更。
     *
     * @return 结果
     */
    public boolean isGeneratedChanged() {
        return this.isGeneratedOriginal() != this.isGenerated();
    }

    /**
     * 是否为数据库中的生成列。
     *
     * @return 结果
     */
    public boolean isGeneratedOriginal() {
        return Boolean.TRUE.equals(super.getOriginalData("virtual"))
                && !this.isXmlType() && !this.isCollectionType();
    }

    /**
     * 清理生成列不适用的普通属性。
     */
    public void normalizeGeneratedAttributes() {
        if (this.isGenerated()) {
            this.setDefaultValue(null);
            this.setAutoIncrement(false);
            this.setUpdateOnCurrentTimestamp(false);
        }
    }

    /**
     * 是否为真正的生成列。
     * Oracle会把部分可写类型标记为虚拟列，因此需要排除XMLTYPE和集合类型。
     *
     * @return 结果
     */
    @Override
    public boolean isGenerated() {
        // Oracle 11g在ALL_TAB_COLS中把XMLTYPE标记为虚拟列，但它实际允许写入
        // Oracle 23c的嵌套表列同样会被标记为虚拟列
        return this.isVirtual() && !this.isXmlType() && !this.isCollectionType();
    }

    /**
     * 是否BFILE类型
     *
     * @return 结果
     */
    public boolean isBfile() {
        return StringUtil.equalsIgnoreCase(this.getType(), "BFILE");
    }

    /**
     * 是否XMLTYPE类型
     *
     * @return 结果
     */
    public boolean isXmlType() {
        return StringUtil.equalsIgnoreCase(this.getType(), "XMLTYPE");
    }

    /**
     * 是否对象类型
     *
     * @return 结果
     */
    public boolean isObjectType() {
        return StringUtil.equalsIgnoreCase(this.typeCode, "OBJECT");
    }

    /**
     * 是否集合类型
     *
     * @return 结果
     */
    public boolean isCollectionType() {
        return StringUtil.equalsIgnoreCase(this.typeCode, "COLLECTION");
    }

    /**
     * 是否ANYDATA类型
     *
     * @return 结果
     */
    public boolean isAnyDataType() {
        return StringUtil.equalsIgnoreCase(this.typeCode, "ANYDATA")
                || StringUtil.equalsIgnoreCase(this.getType(), "ANYDATA");
    }

    @Override
    public boolean supportJson() {
        return DBColumn.super.supportJson() || this.isObjectType();
    }

    @Override
    public boolean supportJsonArray() {
        return DBColumn.super.supportJsonArray() || this.isCollectionType();
    }

    /**
     * 是否用户自定义对象/集合类型
     *
     * @return 结果
     */
    public boolean isComplexType() {
        if (this.isXmlType()) {
            return false;
        }
        return this.isAnyDataType() || this.isObjectType() || this.isCollectionType();
    }

    @Override
    public boolean isDmlWritable() {
        return !this.isGenerated() && !this.isBfile() && !this.isAnyDataType();
    }

    /**
     * 当前类型是否允许设计为Oracle虚拟列。
     *
     * @return 结果
     */
    public boolean supportGenerated() {
        String type = this.getType();
        return !this.isXmlType()
                && !this.isComplexType()
                && !this.isBfile()
                && !this.isAnyDataType()
                && !StringUtil.equalsAnyIgnoreCase(type,
                "CLOB", "NCLOB", "BLOB", "LONG", "LONG RAW", "BFILE", "ROWID", "UROWID");
    }

    /**
     * 获取类型所属模式
     *
     * @return 模式
     */
    public String getTypeOwner() {
        return typeOwner;
    }

    /**
     * 设置类型所属模式
     *
     * @param typeOwner 模式
     */
    public void setTypeOwner(String typeOwner) {
        this.typeOwner = typeOwner;
    }

    /**
     * 获取类型编码
     *
     * @return 类型编码
     */
    public String getTypeCode() {
        return typeCode;
    }

    /**
     * 设置类型编码
     *
     * @param typeCode 类型编码
     */
    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
    }

    /**
     * 获取类型元数据
     *
     * @return 类型元数据
     */
    public OracleTypeMeta getTypeMeta() {
        return typeMeta;
    }

    /**
     * 设置类型元数据
     *
     * @param typeMeta 类型元数据
     */
    public void setTypeMeta(OracleTypeMeta typeMeta) {
        this.typeMeta = typeMeta;
    }

    @Override
    public void destroy() {
        if (this.typeProperty != null) {
            this.typeProperty.unbind();
        }
        if (this.primaryKeyProperty != null) {
            this.primaryKeyProperty.unbind();
        }
        super.destroy();
    }
}
