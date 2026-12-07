package cn.oyzh.easyshell.db2.column;
import java.util.Locale;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Db2数据库字段信息
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2Column extends ShellDBColumnBase implements DBColumn, ObjectCopier<Db2Column> {

    /**
     * JDBC 类型编码
     */
    private Integer jdbcType;

//    /**
//     * 字段类型所属模式，用户自定义对象/集合类型会有值
//     */
//    private String typeOwner;
//
//    /**
//     * 字段类型编码，OBJECT/COLLECTION/ANYDATA等
//     */
//    private String typeCode;
    // 已由 DBColumn 的 getTypeOwner/setTypeOwner、getTypeCode/setTypeCode 默认方法取代，待清理

    /**
     * 对象/集合类型元数据
     */
    private Db2TypeMeta typeMeta;

//    /**
//     * 自动递增触发器名称
//     */
//    private String autoIncrementTriggerName;
//
//    /**
//     * 自动递增序列名称
//     */
//    private String autoIncrementSequenceName;

    /**
     * 构造Db2数据库字段
     */
    public Db2Column() {
        super(DBDialect.DB2);

    }

    /**
     * 构造Db2数据库字段
     *
     * @param name 字段名称
     */
    public Db2Column(String name) {
        this();
        this.setName(name);
    }

    @Override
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
            // DB2 LUW 的日期时间寄存器写法：CURRENT TIMESTAMP / CURRENT DATE / CURRENT TIME
            if (StringUtil.equalsAnyIgnoreCase(valStr,
                    "CURRENT_TIMESTAMP", "CURRENT TIMESTAMP",
                    "CURRENT_DATE", "CURRENT DATE",
                    "CURRENT_TIME", "CURRENT TIME")) {
                return valStr.toUpperCase(Locale.ROOT);
            }
        }
        return DBUtil.wrapData(defaultValue, this.getDialect());
    }

//    /**
//     * 设置自动递增触发器名称
//     *
//     * @param triggerName 触发器名称
//     */
//    public void setAutoIncrementTriggerName(String triggerName) {
//        this.autoIncrementTriggerName = triggerName;
//    }
//
//    /**
//     * 获取自动递增触发器名称
//     *
//     * @return 结果
//     */
//    public String getAutoIncrementTriggerName() {
//        return this.autoIncrementTriggerName;
//    }

//    /**
//     * 设置自动递增序列名称
//     *
//     * @param sequenceName 序列名称
//     */
//    public void setAutoIncrementSequenceName(String sequenceName) {
//        this.autoIncrementSequenceName = sequenceName;
//    }
//
//    /**
//     * 获取自动递增序列名称
//     *
//     * @return 结果
//     */
//    public String getAutoIncrementSequenceName() {
//        return this.autoIncrementSequenceName;
//    }

//    /**
//     * 获取推荐长度
//     *
//     * @return 推荐长度
//     */
//    public Integer suggestSize() {
//        return DBColumnFieldManager.suggestSize(this.getDialect(), this.getType());
//    }

    @Override
    public void copy(Db2Column column) {
        if (column != null) {
            this.copyColumn(column);
            this.setJdbcType(column.getJdbcType());
            this.setTypeCode(column.getTypeCode());
            this.setTypeMeta(column.getTypeMeta());
            this.setTypeOwner(column.getTypeOwner());
            this.setAutoIncrementTriggerName(column.getAutoIncrementTriggerName());
            this.setAutoIncrementSequenceName(column.getAutoIncrementSequenceName());
        }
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

    @Override
    public void setGenerated(boolean generated) {
        this.setVirtual(generated);
        if (!generated) {
            this.setGeneratedExpression(null);
        }
        super.setGenerated(generated);
    }

    @Override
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

    @Override
    public boolean isGenerated() {
        // DB2 LUW 的 XML 列是隐含生成列，但实际允许写入
        return this.isVirtual() && !this.isXmlType() && !this.isCollectionType();
    }

//    /**
//     * 是否对象类型
//     *
//     * @return 结果
//     */
//    public boolean isObjectType() {
//        return StringUtil.equalsIgnoreCase(this.getTypeCode(), "OBJECT");
//    }
//
//    /**
//     * 是否集合类型
//     *
//     * @return 结果
//     */
//    @Override
//    public boolean isCollectionType() {
//        return StringUtil.equalsIgnoreCase(this.getTypeCode(), "COLLECTION");
//    }
//
//    /**
//     * 是否ANYDATA类型
//     *
//     * @return 结果
//     */
//    public boolean isAnyDataType() {
//        return DBColumn.super.isAnyDataType()
//                || StringUtil.equalsIgnoreCase(this.getTypeCode(), "ANYDATA");
//    }
    // 已由 DBColumn 的 isObjectType/isCollectionType/isAnyDataType 默认方法取代，待清理

//    @Override
//    public boolean supportJson() {
//        return DBColumn.super.supportJson() || this.isObjectType();
//    }
//
//    @Override
//    public boolean supportJsonArray() {
//        return DBColumn.super.supportJsonArray() || this.isCollectionType();
//    }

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

    @Override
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

//    /**
//     * 获取类型所属模式
//     *
//     * @return 模式
//     */
//    public String getTypeOwner() {
//        return typeOwner;
//    }
//
//    /**
//     * 设置类型所属模式
//     *
//     * @param typeOwner 模式
//     */
//    public void setTypeOwner(String typeOwner) {
//        typeOwner = StringUtil.trim(typeOwner);
//        this.typeOwner = typeOwner;
//    }
//
//    /**
//     * 获取类型编码
//     *
//     * @return 类型编码
//     */
//    public String getTypeCode() {
//        return typeCode;
//    }
//
//    /**
//     * 设置类型编码
//     *
//     * @param typeCode 类型编码
//     */
//    public void setTypeCode(String typeCode) {
//        this.typeCode = typeCode;
//    }
    // 已由 DBColumn 的 getTypeOwner/setTypeOwner、getTypeCode/setTypeCode 默认方法取代，待清理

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

}
