package cn.oyzh.easyshell.db2.column;

import cn.oyzh.common.object.Destroyable;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.util.DBUtil;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Db2数据库字段信息
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Column extends DBObject implements DBColumn, ObjectCopier<Db2Column>, Destroyable {

    public static final String KIND_NORMAL = "NORMAL";

    public static final String KIND_GENERATED = "GENERATED";

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 表名称
     */
    private String tableName;

    /**
     * 字段大小
     */
    private Integer size;

    /**
     * 字段类型
     */
    private StringProperty typeProperty;

    /**
     * JDBC 类型编码
     */
    private Integer jdbcType;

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
    private Db2TypeMeta typeMeta;

    /**
     * 字段值
     */
    private StringProperty valueProperty;

    /**
     * 是否虚拟列
     */
    private boolean virtual;

    /**
     * 虚拟列表达式
     */
    private String generatedExpression;

    /**
     * 注释
     */
    private String comment;

    /**
     * 可为null
     */
    private Boolean nullable;

    /**
     * 无符号
     */
    private Boolean unsigned;

    /**
     * 填充零
     */
    private Boolean zeroFill;

    /**
     * 根据当前时间戳更新
     */
    private Boolean updateOnCurrentTimestamp;

    /**
     * 字段位置
     */
    private Integer position;

    /**
     * 主键属性
     */
    private SimpleBooleanProperty primaryKeyProperty;

    /**
     * 键长度
     */
    private Integer primaryKeySize;

    /**
     * 默认值
     */
    private Object defaultValue;

    /**
     * 小数位
     */
    private Integer digits;

    /**
     * 自动递增
     */
    private Boolean autoIncrement;

    /**
     * 自动递增类型
     */
    private String autoIncrementType;

    /**
     * 自动递增触发器名称
     */
    private String autoIncrementTriggerName;

    /**
     * 自动递增序列名称
     */
    private String autoIncrementSequenceName;

    /**
     * 名称
     */
    private String name;

    /**
     * 构造Db2数据库字段
     */
    public Db2Column() {

    }

    /**
     * 构造Db2数据库字段
     *
     * @param name 字段名称
     */
    public Db2Column(String name) {
        this.name = name;
    }

    /**
     * 名称是否变更
     *
     * @return 变更结果
     */
    public boolean isNameChanged() {
        return super.checkOriginalData("name", this.name);
    }

    /**
     * 获取原始名称
     *
     * @return 原始名称
     */
    public String originalName() {
        return (String) super.getOriginalData("name");
    }

    @Override
    public void setType(String type) {
        type = ShellDb2Helper.trimName(type);
        if (type != null) {
            type = type.toUpperCase();
        }
        this.typeProperty().set(type);
        super.putOriginalData("type", type);
    }

    /**
     * 类型是否变更
     *
     * @return 变更结果
     */
    public boolean isTypeChanged() {
        return super.checkOriginalData("type", this.getType());
    }

    /**
     * 获取原始字段类型。
     *
     * @return 字段类型
     */
    public String getTypeOriginal() {
        return (String) super.getOriginalData("type");
    }

    /**
     * 长度是否变更
     *
     * @return 变更结果
     */
    public boolean isSizeChanged() {
        return super.checkOriginalData("size", this.size);
    }

    /**
     * 获取原始字段长度。
     *
     * @return 字段长度
     */
    public Integer getSizeOriginal() {
        return (Integer) super.getOriginalData("size");
    }

    /**
     * 小数位是否变更
     *
     * @return 变更结果
     */
    public boolean isDigitsChanged() {
        return super.checkOriginalData("digits", this.digits);
    }

    /**
     * 获取原始小数位。
     *
     * @return 小数位
     */
    public Integer getDigitsOriginal() {
        return (Integer) super.getOriginalData("digits");
    }

    /**
     * 获取字段值列表
     *
     * @return 字段值列表
     */
    public List<String> getValueList() {
        List<String> valueList = new ArrayList<>();
        if (this.getValue() != null) {
            List<String> list = StringUtil.split(this.getValue(), ",");
            for (String s : list) {
                if (s.startsWith("'") && s.endsWith("'")) {
                    valueList.add(s.substring(1, s.length() - 1));
                } else {
                    valueList.add(s);
                }
            }
        }
        return valueList;
    }

    /**
     * 设置默认值
     *
     * @param defaultValue 默认值
     */
    public void setDefaultValue(Object defaultValue) {
        this.defaultValue = defaultValue;
        super.putOriginalData("defaultValue", defaultValue);
    }

    /**
     * 默认值是否变更
     *
     * @return 变更结果
     */
    public boolean isDefaultValueChanged() {
        return super.checkOriginalData("defaultValue", this.defaultValue);
    }

    /**
     * 获取默认值的字符串形式
     *
     * @return 默认值字符串
     */
    public String getDefaultValueString() {
        Object defaultValue = this.defaultValue;
        return defaultValue == null ? null : defaultValue.toString();
    }

    /**
     * 获取按字段类型修正后的默认值
     *
     * @return 修正后的默认值
     */
    public Object getDefaultValueFix() {
        Object defaultValue = this.defaultValue;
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
            // DB2 LUW 的日期时间寄存器写法：CURRENT TIMESTAMP / CURRENT DATE / CURRENT TIME
            if (StringUtil.equalsAnyIgnoreCase(valStr,
                    "CURRENT_TIMESTAMP", "CURRENT TIMESTAMP",
                    "CURRENT_DATE", "CURRENT DATE",
                    "CURRENT_TIME", "CURRENT TIME")) {
                return valStr.toUpperCase();
            }
        }
        return DBUtil.wrapData(defaultValue, DBDialect.DB2);
    }

    /**
     * 设置是否自动递增
     *
     * @param autoIncrement 是否自动递增
     */
    public void setAutoIncrement(Boolean autoIncrement) {
        this.autoIncrement = autoIncrement;
        super.putOriginalData("autoIncrement", autoIncrement);
        // // 如果是自动递增，则清除默认值
        // if (BooleanUtil.isTrue(autoIncrement)) {
        //     this.setDefaultValue(null);
        // }
    }

    @Override
    public boolean isAutoIncrement() {
        return BooleanUtil.isTrue(this.autoIncrement);
    }

    /**
     * 获取自动递增原始值
     *
     * @return 原始值
     */
    public boolean isAutoIncrementOriginal() {
        return BooleanUtil.isTrue((Boolean) super.getOriginalData("autoIncrement"));
    }

    /**
     * 自动递增是否变更
     *
     * @return 变更结果
     */
    public boolean isAutoIncrementChanged() {
        return super.checkOriginalData("autoIncrement", this.autoIncrement);
    }

    /**
     * 设置自动递增类型
     *
     * @param autoIncrementType 自动递增类型
     */
    public void setAutoIncrementType(String autoIncrementType) {
        this.autoIncrementType = autoIncrementType;
        super.putOriginalData("autoIncrementType", autoIncrementType);
    }

    /**
     * 获取自动递增类型
     *
     * @return 结果
     */
    public String getAutoIncrementType() {
        return this.autoIncrementType;
    }

    /**
     * 获取自动递增类型原始值
     *
     * @return 结果
     */
    public String getAutoIncrementTypeOriginal() {
        return (String) super.getOriginalData("autoIncrementType");
    }

    /**
     * 是否IDENTITY自动递增类型
     *
     * @return 结果
     */
    @Override
    public boolean isIdentityAutoIncrementType() {
        return StringUtil.equalsIgnoreCase(this.autoIncrementType, "IDENTITY");
    }

    /**
     * 自动递增类型是否变更
     *
     * @return 变更结果
     */
    public boolean isAutoIncrementTypeChanged() {
        return super.checkOriginalData("autoIncrementType", this.autoIncrementType);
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
     * 是否存在注释
     *
     * @return 是否存在注释
     */
    public boolean hasComment() {
        return this.getComment() != null;
    }

    /**
     * 设置字段值
     *
     * @param value 字段值
     */
    public void setValue(String value) {
        this.valueProperty().setValue(value);
        super.putOriginalData("value", value);
    }

    /**
     * 设置是否无符号
     *
     * @param unsigned 是否无符号
     */
    public void setUnsigned(Boolean unsigned) {
        this.unsigned = unsigned;
        super.putOriginalData("unsigned", unsigned);
    }

    /**
     * 是否无符号模式
     *
     * @return 无符号模式
     */
    public boolean isUnsigned() {
        return BooleanUtil.isTrue(this.unsigned);
    }

    /**
     * 设置是否随当前时间戳更新
     *
     * @param updateOnCurrentTimestamp 是否随当前时间戳更新
     */
    public void setUpdateOnCurrentTimestamp(Boolean updateOnCurrentTimestamp) {
        this.updateOnCurrentTimestamp = updateOnCurrentTimestamp;
        super.putOriginalData("updateOnCurrentTimestamp", updateOnCurrentTimestamp);
    }

    /**
     * 是否随当前时间戳更新
     *
     * @return 是否随当前时间戳更新
     */
    public boolean isUpdateOnCurrentTimestamp() {
        return BooleanUtil.isTrue(this.updateOnCurrentTimestamp);
    }

    @Override
    public boolean supportSize() {
        return DBColumnFieldManager.supportSize(DBDialect.DB2, this.getType());
    }

    /**
     * 获取推荐长度
     *
     * @return 推荐长度
     */
    public Integer suggestSize() {
        return DBColumnFieldManager.suggestSize(DBDialect.DB2, this.getType());
    }

    @Override
    public boolean supportUnsigned() {
        return DBColumnFieldManager.supportUnsigned(DBDialect.DB2, this.getType());
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.DB2;
    }

    @Override
    public Long minValue() {
        return DBColumnFieldManager.minValue(DBDialect.DB2, this.getType());
    }

    @Override
    public Long maxValue() {
        return DBColumnFieldManager.maxValue(DBDialect.DB2, this.getType());
    }

    @Override
    public Object exampleValue() {
        return DBColumnFieldManager.exampleValue(DBDialect.DB2, this.getType());
    }

    @Override
    public boolean isYearType() {
        return ShellDb2ColumnUtil.isYearType(this.getType());
    }

    @Override
    public boolean isDateType() {
        return ShellDb2ColumnUtil.isDateType(this.getType());
    }

    @Override
    public boolean isDateTimeType() {
        return ShellDb2ColumnUtil.isDateTimeType(this.getType());
    }

    @Override
    public boolean supportTimestamp() {
        return ShellDb2ColumnUtil.isDateTimeType(this.getType())
                || DBColumnFieldManager.supportTimestamp(DBDialect.DB2, this.getType());
    }

    @Override
    public boolean isTimeType() {
        return ShellDb2ColumnUtil.isTimeType(this.getType());
    }

    @Override
    public void setName(String name) {
        name = ShellDb2Helper.trimName(name);
        this.name = name;
        super.putOriginalData("name", name);
    }

    /**
     * 设置注释
     *
     * @param comment 注释
     */
    public void setComment(String comment) {
        this.comment = comment;
        super.putOriginalData("comment", comment);
    }

    /**
     * 注释是否变更
     *
     * @return 变更结果
     */
    public boolean isCommentChanged() {
        return super.checkOriginalData("comment", this.getComment());
    }

    @Override
    public void setSize(Integer size) {
        this.size = size;
        super.putOriginalData("size", size);
    }

    /**
     * 设置小数位
     *
     * @param digits 小数位
     */
    public void setDigits(Integer digits) {
        this.digits = digits;
        super.putOriginalData("digits", digits);
    }

    /**
     * 设置是否可为空
     *
     * @param nullable 是否可为空
     */
    public void setNullable(Boolean nullable) {
        this.nullable = nullable;
        super.putOriginalData("nullable", nullable);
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
     * 字段是否变更
     *
     * @return 变更结果
     */
    public boolean isColumnChanged() {
        for (Map.Entry<String, Object> entry : super.originalData().entrySet()) {
            if (!StringUtil.equalsAny(entry.getKey(), "primaryKey", "primaryKeySize")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 主键是否变更
     *
     * @return 结果
     */
    public boolean isPrimaryKeyChanged() {
        // 判断1
        boolean checked1 = super.checkOriginalData("primaryKey", this.isPrimaryKey());
        if (checked1) {
            return true;
        }
        // 判断2
        boolean checked2 = super.checkOriginalData("primaryKeySize", this.getPrimaryKeySize());
        if (checked2) {
            return true;
        }
        // 判断3
        if (this.isCreated() && this.isPrimaryKey()) {
            return true;
        }
        // 判断4
        if (this.isNameChanged() && this.isPrimaryKey()) {
            return true;
        }
        // 判断5
        if (this.isDeleted() && this.isPrimaryKey()) {
            return true;
        }
        // return this.isDeleted();
        return false;
    }

    /**
     * 设置是否填充零
     *
     * @param zeroFill 是否填充零
     */
    public void setZeroFill(Boolean zeroFill) {
        this.zeroFill = zeroFill;
        super.putOriginalData("zeroFill", zeroFill);
    }

    /**
     * 是否填充零
     *
     * @return 是否填充零
     */
    public boolean isZeroFill() {
        return BooleanUtil.isTrue(this.zeroFill);
    }

    /**
     * 设置主键长度
     *
     * @param primaryKeySize 主键长度
     */
    public void setPrimaryKeySize(Integer primaryKeySize) {
        this.primaryKeySize = primaryKeySize;
        super.putOriginalData("primaryKeySize", primaryKeySize);
    }

    /**
     * 是否可为空
     *
     * @return 是否可为空
     */
    public boolean isNullable() {
        return BooleanUtil.isTrue(this.nullable);
    }

    /**
     * 获取字段原始是否可为空。
     *
     * @return 是否可为空
     */
    public boolean isNullableOriginal() {
        Boolean original = (Boolean) super.getOriginalData("nullable");
        return original == null ? this.isNullable() : BooleanUtil.isTrue(original);
    }

    /**
     * 是否可为空是否变更
     *
     * @return 变更结果
     */
    public boolean isNullableChanged() {
        return super.checkOriginalData("nullable", this.nullable);
    }

    @Override
    public void initStatus() {
        if (this.size == null) {
            this.setSize(null);
        }
        if (this.getValue() == null) {
            this.setValue(null);
        }
        if (this.digits == null) {
            this.setDigits(null);
        }
        if (this.unsigned == null) {
            this.setUnsigned(null);
        }
        if (this.zeroFill == null) {
            this.setZeroFill(null);
        }
        if (this.autoIncrement == null) {
            this.setAutoIncrement(null);
        }
        if (this.autoIncrementType == null) {
            this.setAutoIncrementType(null);
        }
        if (this.updateOnCurrentTimestamp == null) {
            this.setUpdateOnCurrentTimestamp(null);
        }
    }

    /**
     * 解析主键标识
     *
     * @param key 主键标识
     */
    public void parseKey(String key) {
        if (StringUtil.isEmpty(key)) {
            return;
        }
        if ("pri".equalsIgnoreCase(key)) {
            this.setPrimaryKey(true);
        } else {
            this.setPrimaryKey(false);
        }
    }

    /**
     * 是否存在默认值
     *
     * @return 是否存在默认值
     */
    public boolean hasDefaultValue() {
        return this.defaultValue != null;
    }

    @Override
    public void copy(Db2Column column) {
        if (column != null) {
            this.setSize(column.size);
            this.setName(column.name);
            this.setSchema(column.schema);
            this.setVirtual(column.virtual);
            this.setGeneratedExpression(column.generatedExpression);
            this.setDigits(column.digits);
            this.setType(column.getType());
            this.setJdbcType(column.getJdbcType());
            this.setTypeOwner(column.typeOwner);
            this.setTypeCode(column.typeCode);
            this.setTypeMeta(column.typeMeta);
            this.setComment(column.comment);
            this.setValue(column.getValue());
            this.setNullable(column.nullable);
            this.setUnsigned(column.unsigned);
            this.setZeroFill(column.zeroFill);
            this.setTableName(column.tableName);
            this.setDefaultValue(column.defaultValue);
            this.setPrimaryKey(column.isPrimaryKey());
            this.setAutoIncrement(column.autoIncrement);
            this.setPrimaryKeySize(column.primaryKeySize);
            this.setAutoIncrementType(column.autoIncrementType);
            this.setAutoIncrementTriggerName(column.autoIncrementTriggerName);
            this.setAutoIncrementSequenceName(column.autoIncrementSequenceName);
            this.setUpdateOnCurrentTimestamp(column.updateOnCurrentTimestamp);
        }
    }

    @Override
    public String getSchema() {
        return schema;
    }

    /**
     * 设置模式名称
     *
     * @param schema 模式名称
     */
    public void setSchema(String schema) {
        schema = ShellDb2Helper.trimName(schema);
        this.schema = schema;
    }

    @Override
    public String getTableName() {
        return tableName;
    }

    /**
     * 设置表名称
     *
     * @param tableName 表名称
     */
    public void setTableName(String tableName) {
        tableName = ShellDb2Helper.trimName(tableName);
        this.tableName = tableName;
    }

    @Override
    public Integer getSize() {
        return size;
    }

    @Override
    public String getType() {
        return this.typeProperty == null ? null : this.typeProperty.get();
    }

    /**
     * 获取 JDBC 类型编码
     *
     * @return JDBC 类型编码
     */
    public Integer getJdbcType() {
        return this.jdbcType;
    }

    /**
     * 设置 JDBC 类型编码
     *
     * @param jdbcType JDBC 类型编码
     */
    public void setJdbcType(Integer jdbcType) {
        this.jdbcType = jdbcType;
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
     * 获取字段值
     *
     * @return 字段值
     */
    public String getValue() {
        return this.valueProperty == null ? null : this.valueProperty.getValue();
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

    /**
     * 是否为Db2元数据中的生成列标记。
     * XML列等可写类型也会被 SYSCAT.COLUMNS 标记为 GENERATED='A'，规范化判断请使用{@link #isGenerated()}。
     *
     * @return 结果
     */
    @Override
    public boolean isVirtual() {
        return virtual;
    }

    /**
     * 设置是否虚拟列
     *
     * @param virtual 是否虚拟列
     */
    public void setVirtual(boolean virtual) {
        this.virtual = virtual;
        super.putOriginalData("virtual", virtual);
    }

    /**
     * 获取虚拟列表达式。
     *
     * @return 表达式
     */
    public String getGeneratedExpression() {
        return generatedExpression;
    }

    /**
     * 设置虚拟列表达式。
     *
     * @param generatedExpression 表达式
     */
    public void setGeneratedExpression(String generatedExpression) {
        this.generatedExpression = generatedExpression;
        super.putOriginalData("generatedExpression", generatedExpression);
    }

    /**
     * 设置是否为生成列。
     *
     * @param generated 是否生成列
     */
    public void setGenerated(boolean generated) {
        this.setVirtual(generated);
        if (!generated) {
            this.setGeneratedExpression(null);
        }
    }

    /**
     * 虚拟列表达式是否变更。
     *
     * @return 结果
     */
    public boolean isGeneratedExpressionChanged() {
        return super.checkOriginalData("generatedExpression", this.generatedExpression);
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
            this.setAutoIncrement(false);
            this.setDefaultValue(null);
            this.setUpdateOnCurrentTimestamp(false);
        }
    }

    /**
     * 是否为真正的生成列。
     * SYSCAT.COLUMNS 会把 XML 列也标记为 GENERATED='A'（隐含生成），因此需要排除 XML 类型，
     * 否则重命名/改类型等场景会误判为不可写列。
     *
     * @return 结果
     */
    @Override
    public boolean isGenerated() {
        // DB2 LUW 的 XML 列是隐含生成列，但实际允许写入
        return this.virtual && !this.isXmlType() && !this.isCollectionType();
    }

    /**
     * 是否BFILE类型。
     * DB2 LUW 没有 BFILE 类型，该方法仅用于兼容公共字段能力判断。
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
        // DB2 LUW 的 XML 类型名为 XML，XMLTYPE 仅为 Oracle 兼容写法
        return StringUtil.equalsAnyIgnoreCase(this.getType(), "XML", "XMLTYPE");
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

    /**
     * 是否支持JSON编辑
     *
     * @return 结果
     */
    @Override
    public boolean supportJson() {
        return DBColumn.super.supportJson() || this.isObjectType();
    }

    /**
     * 是否支持JSON数组编辑
     *
     * @return 结果
     */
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

    /**
     * 是否允许参与新增和修改
     *
     * @return 结果
     */
    public boolean isDmlWritable() {
        return !this.isGenerated() && !this.isBfile() && !this.isAnyDataType();
    }

    /**
     * 当前类型是否允许设计为Db2生成列。
     * DB2 LUW 的生成列不支持 LOB、XML、LONG VARCHAR 等类型。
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
                "CLOB", "DBCLOB", "NCLOB", "BLOB", "LONG VARCHAR", "LONG VARGRAPHIC",
                "BINARY", "VARBINARY", "ROWID", "ROWID_TYPE");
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
        typeOwner = ShellDb2Helper.trimName(typeOwner);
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
    public Db2TypeMeta getTypeMeta() {
        return typeMeta;
    }

    /**
     * 设置类型元数据
     *
     * @param typeMeta 类型元数据
     */
    public void setTypeMeta(Db2TypeMeta typeMeta) {
        this.typeMeta = typeMeta;
    }

    /**
     * 获取注释
     *
     * @return 注释
     */
    public String getComment() {
        return comment;
    }

    /**
     * 获取是否可为空
     *
     * @return 是否可为空
     */
    public Boolean getNullable() {
        return nullable;
    }

    /**
     * 获取是否无符号
     *
     * @return 是否无符号
     */
    public Boolean getUnsigned() {
        return unsigned;
    }

    /**
     * 获取是否填充零
     *
     * @return 是否填充零
     */
    public Boolean getZeroFill() {
        return zeroFill;
    }

    /**
     * 获取是否随当前时间戳更新
     *
     * @return 是否随当前时间戳更新
     */
    public Boolean getUpdateOnCurrentTimestamp() {
        return updateOnCurrentTimestamp;
    }

    /**
     * 获取字段位置
     *
     * @return 字段位置
     */
    public Integer getPosition() {
        return position == null ? 0 : position;
    }

    /**
     * 设置字段位置
     *
     * @param position 字段位置
     */
    public void setPosition(Integer position) {
        this.position = position;
    }

    /**
     * 获取主键长度
     *
     * @return 主键长度
     */
    public Integer getPrimaryKeySize() {
        return primaryKeySize;
    }

    @Override
    public Object getDefaultValue() {
        return defaultValue;
    }

    @Override
    public Integer getDigits() {
        return digits;
    }

    /**
     * 获取是否自动递增
     *
     * @return 是否自动递增
     */
    public Boolean getAutoIncrement() {
        return autoIncrement;
    }

    @Override
    public String getName() {
        return name;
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
