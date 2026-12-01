package cn.oyzh.easyshell.mariadb.column;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/**
 * MariaDB字段
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class MariadbColumn extends DBObject implements DBColumn, ObjectCopier<MariadbColumn> {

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
     * 构造字段
     */
    public MariadbColumn() {

    }

    /**
     * 构造字段
     *
     * @param name 名称
     */
    public MariadbColumn(String name) {
        this.setName(name);
    }

    /**
     * 获取修正后的默认值
     *
     * @return 修正后的默认值
     */
    public Object getDefaultValueFix() {
        Object defaultValue = this.getDefaultValue();
        if (defaultValue == null) {
            return null;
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
        if (this.supportEnum()) {
            if (StringUtil.isBlank(valStr) || StringUtil.equalsIgnoreCase(valStr, "null")) {
                return null;
            }
        }
        if (this.supportTimestamp()) {
            if (StringUtil.equalsIgnoreCase(valStr, "null")) {
                return null;
            }
            if (StringUtil.equalsIgnoreCase(valStr, "CURRENT_TIMESTAMP")) {
                return valStr;
            }
        }
        return defaultValue;
    }

    /**
     * 是否需要通过删除并新增字段来变更生成列定义。
     *
     * <p>MariaDB 当前不支持直接修改普通列和生成列的关系，
     * 也不支持直接修改 VIRTUAL/STORED 存储方式。</p>
     *
     * @return 结果
     */
    public boolean requiresGeneratedColumnRebuild() {
        if (this.isCreated() || this.isDeleted()) {
            return false;
        }
        return this.isGeneratedChanged()
                || (this.isGenerated() && this.isGeneratedStorageChanged());
    }

    @Override
    public boolean isVirtual() {
        return this.isGenerated()
                && "VIRTUAL".equalsIgnoreCase(
                StringUtil.blankToDefault(this.getGeneratedStorage(), "VIRTUAL"));
    }

    /**
     * 是否ENUM类型
     *
     * @return 结果
     */
    public boolean isEnumType() {
        return StringUtil.equalsIgnoreCase(this.getType(), "ENUM");
    }

    /**
     * 是否SET类型
     *
     * @return 结果
     */
    public boolean isSetType() {
        return StringUtil.equalsIgnoreCase(this.getType(), "SET");
    }

    /**
     * 清理普通列与生成列互斥的属性。
     */
    public void normalizeGeneratedAttributes() {
        if (this.isGenerated()) {
            this.setAutoIncrement(false);
            this.setDefaultValue(null);
            this.setUpdateOnCurrentTimestamp(false);
            if (StringUtil.isBlank(this.getGeneratedStorage())) {
                this.setGeneratedStorage("VIRTUAL");
            }
        } else {
            this.setGeneratedExpression(null);
            this.setGeneratedStorage(null);
        }
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName())
                || StringUtil.isBlank(this.getType())
                || (this.isGenerated()
                && StringUtil.isBlank(this.getGeneratedExpression()));
    }

    /**
     * 设置值
     *
     * @param value 值
     */
    public void setValue(String value) {
        this.valueProperty().setValue(value);
        super.putData("value", value);
    }

    @Override
    public boolean supportBoolean() {
        return DBColumnFieldManager.supportBoolean(DBDialect.MARIADB, this.getType())
                || (StringUtil.equalsIgnoreCase(this.getType(), "TINYINT")
                && Integer.valueOf(1).equals(this.getSize()));
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.MARIADB;
    }

    /**
     * 获取推荐长度
     *
     * @return 推荐长度
     */
    public Integer suggestSize() {
        return DBColumnFieldManager.suggestSize(DBDialect.MARIADB, this.getType());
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
    public boolean isYearType() {
        return ShellMariadbColumnUtil.isYearType(this.getType());
    }

    @Override
    public boolean isDateType() {
        return ShellMariadbColumnUtil.isDateType(this.getType());
    }

    @Override
    public boolean isDateTimeType() {
        return ShellMariadbColumnUtil.isDateTimeType(this.getType());
    }

    @Override
    public boolean isGeometryType() {
        return ShellMariadbColumnUtil.isGeometryType(this.getType());
    }

    @Override
    public boolean isTimeType() {
        return ShellMariadbColumnUtil.isTimeType(this.getType());
    }

    /**
     * 解析字段类型
     *
     * @param type 字段类型
     * @return 字段类型
     */
    private String parseType(String type) {
        if (!type.contains("(") && !type.contains(" ")) {
            return type;
        }
        type = type.toLowerCase();
        if (type.contains("unsigned")) {
            this.setUnsigned(true);
            type = type.replace("unsigned", "").trim();
        }
        if (type.contains("zerofill")) {
            this.setZeroFill(true);
            type = type.replace("zerofill", "").trim();
        }
        if (!type.contains("(")) {
            this.setType(type);
            return type;
        }

        String _type = type.substring(0, type.indexOf("("));
        String sub1 = type.substring(type.indexOf("(") + 1, type.lastIndexOf(")"));
        this.setType(_type);
        // 枚举
        if (this.supportEnum()) {
            this.setValue(sub1);
        } else if (this.supportDigits() && sub1.contains(",")) {// 小数
            String[] arr = sub1.split(",");
            this.setSize(Integer.parseInt(arr[0]));
            this.setDigits(Integer.parseInt(arr[1]));
        } else {// 整数
            this.setSize(Integer.parseInt(sub1));
        }
        return _type;
    }

    /**
     * 解析额外信息
     *
     * @param extra 额外信息
     */
    public void parseExtra(String extra) {
        if (StringUtil.isEmpty(extra)) {
            return;
        }
        if (StringUtil.containsIgnoreCase(extra, "VIRTUAL GENERATED")) {
            this.setGenerated(true);
            this.setGeneratedStorage("VIRTUAL");
        } else if (StringUtil.containsIgnoreCase(extra, "STORED GENERATED")) {
            this.setGenerated(true);
            this.setGeneratedStorage("STORED");
        }
        if (StringUtil.containsIgnoreCase(extra, "auto_increment")) {
            this.setAutoIncrement(true);
        }
        if (StringUtil.containsIgnoreCase(extra, "on update CURRENT_TIMESTAMP")) {
            this.setUpdateOnCurrentTimestamp(true);
        }
    }

    /**
     * 解析排序规则
     *
     * @param collation 排序规则
     */
    public void parseCollation(String collation) {
        if (StringUtil.isEmpty(collation)) {
            return;
        }
        this.setCollation(collation);
        this.setCharset(collation.substring(0, collation.indexOf("_")));
    }

    /**
     * 初始化字段
     *
     * @param columnType  字段类型
     * @param columnExtra 字段额外信息
     */
    public void initColumn(String columnType, String columnExtra) {
        if (!columnType.contains("(") && !columnType.contains(" ")) {
            this.setType(columnType.toUpperCase());
        } else if (!columnType.contains("(")) {
            this.setType(columnType.toUpperCase());
        } else {
            String type = columnType.substring(0, columnType.indexOf("("));
            this.setType(type.toUpperCase());
            String sub1 = columnType.substring(columnType.indexOf("(") + 1, columnType.lastIndexOf(")"));
            if (this.supportEnum()) {
                this.setValue(sub1);
            } else if (this.supportDigits() && sub1.contains(",")) {
                String[] arr = sub1.split(",");
                this.setSize(Integer.parseInt(arr[0]));
                this.setDigits(Integer.parseInt(arr[1]));
            } else {
                this.setSize(Integer.parseInt(sub1));
            }
            if (StringUtil.containsIgnoreCase(columnType, "unsigned")) {
                this.setUnsigned(true);
            }
            if (StringUtil.containsIgnoreCase(columnType, "zerofill")) {
                this.setZeroFill(true);
            }
        }
        if (StringUtil.containsIgnoreCase(columnExtra, "auto_increment")) {
            this.setAutoIncrement(true);
        }
        if (StringUtil.containsIgnoreCase(columnExtra, "VIRTUAL GENERATED")) {
            this.setGenerated(true);
            this.setGeneratedStorage("VIRTUAL");
        } else if (StringUtil.containsIgnoreCase(columnExtra, "STORED GENERATED")) {
            this.setGenerated(true);
            this.setGeneratedStorage("STORED");
        }
        if (StringUtil.containsIgnoreCase(columnExtra, "on update CURRENT_TIMESTAMP")) {
            this.setUpdateOnCurrentTimestamp(true);
        }
    }

    @Override
    public void copy(MariadbColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setValue(column.getValue());
            this.setGeneratedStorage(column.getGeneratedStorage());
        }
    }

    @Override
    public void setType(String type) {
        if (type != null) {
            type = this.parseType(type);
            type = type.toUpperCase();
        }
        this.typeProperty().set(type);
        super.putData("type", type);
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

    //    public boolean isPrimaryKeyProperty() {
    //        return primaryKeyProperty.get();
    //    }
    //
    //    public SimpleBooleanProperty primaryKeyPropertyProperty() {
    //        return primaryKeyProperty;
    //    }
    //
    //    public void setPrimaryKeyProperty(boolean primaryKeyProperty) {
    //        this.primaryKeyProperty.set(primaryKeyProperty);
    //    }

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
