package cn.oyzh.easyshell.postgresql.column;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * PostgreSQL数据库字段信息
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlColumn extends DBObject implements DBColumn, ObjectCopier<PostgresqlColumn> {

    /**
     * 构造PostgreSQL数据库字段
     */
    public PostgresqlColumn() {

    }

    /**
     * 构造PostgreSQL数据库字段
     *
     * @param name 字段名称
     */
    public PostgresqlColumn(String name) {
        this.setName(name);
    }

    @Override
    public void setType(String type) {
        if (type != null) {
            type = type.toUpperCase();
        }
        DBColumn.super.setType(type);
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
            if (StringUtil.equalsIgnoreCase(valStr, "CURRENT_TIMESTAMP()")
                    || StringUtil.equalsIgnoreCase(valStr, "CURRENT_TIMESTAMP")) {
                return "CURRENT_TIMESTAMP";
            }
        }
        if (this.supportBoolean()) {
            if (StringUtil.equalsAnyIgnoreCase(valStr, "true", "t", "yes", "on", "1")) {
                return "TRUE";
            }
            if (StringUtil.equalsAnyIgnoreCase(valStr, "false", "f", "no", "off", "0")) {
                return "FALSE";
            }
        }
        // PostgreSQL 从系统表读取的默认值通常带有类型转换或函数表达式，直接使用
        if (StringUtil.contains(valStr, "::")
                || StringUtil.startWithIgnoreCase(valStr, "nextval(")
                || StringUtil.startWithIgnoreCase(valStr, "now(")
                || StringUtil.startWithIgnoreCase(valStr, "CURRENT_")
                || StringUtil.startWithIgnoreCase(valStr, "timezone(")
                || StringUtil.startWithIgnoreCase(valStr, "('")) {
            return valStr;
        }
        return DBUtil.wrapData(defaultValue, DBDialect.POSTGRESQL);
    }

    /**
     * 获取SERIAL系列类型
     *
     * @return SERIAL类型，非SERIAL自增返回null
     */
    public String getSerialType() {
        if (ShellPostgresqlColumnUtil.isSerialType(this.getType())) {
            return ShellPostgresqlColumnUtil.serialTypeFor(this.getType());
        }
        if (!this.isAutoIncrement()) {
            return null;
        }
        if (ShellPostgresqlColumnUtil.isSerialType(this.getAutoIncrementType())) {
            return ShellPostgresqlColumnUtil.serialTypeFor(this.getAutoIncrementType());
        }
        return this.isDefaultValueSequence() ? ShellPostgresqlColumnUtil.serialTypeFor(this.getType()) : null;
    }

    /**
     * 获取原SERIAL系列类型
     *
     * @return SERIAL类型，非SERIAL自增返回null
     */
    public String getSerialTypeOriginal() {
        if (ShellPostgresqlColumnUtil.isSerialType(this.getTypeOriginal())) {
            return ShellPostgresqlColumnUtil.serialTypeFor(this.getTypeOriginal());
        }
        if (!this.isAutoIncrementOriginal()) {
            return null;
        }
        return ShellPostgresqlColumnUtil.isSerialType(this.getAutoIncrementTypeOriginal())
                ? ShellPostgresqlColumnUtil.serialTypeFor(this.getAutoIncrementTypeOriginal())
                : null;
    }

    /**
     * 是否为SERIAL系列自增
     *
     * @return 结果
     */
    public boolean isSerialAutoIncrement() {
        return this.getSerialType() != null;
    }

    /**
     * 原字段是否为自动递增
     *
     * @return 结果
     */
    public boolean wasAutoIncrement() {
        return BooleanUtil.isTrue(this.getAutoIncrementOriginal());
    }

    /**
     * 原字段是否为SERIAL系列自增
     *
     * @return 结果
     */
    public boolean wasSerialAutoIncrement() {
        return this.getSerialTypeOriginal() != null;
    }

    /**
     * 是否为GENERATED ALWAYS AS IDENTITY
     *
     * @return 结果
     */
    public boolean isGeneratedAlwaysIdentity() {
        return this.isAutoIncrement()
                && !this.isSerialAutoIncrement()
                && StringUtil.containsIgnoreCase(StringUtil.blankToDefault(this.getAutoIncrementType(), ""), "ALWAYS");
    }

    /**
     * 是否IDENTITY自动递增类型
     *
     * @return 结果
     */
    public boolean isIdentityAutoIncrementType() {
        return StringUtil.equalsAnyIgnoreCase(this.getAutoIncrementType(),
                "IDENTITY", "SERIAL", "BIGSERIAL", "SMALLSERIAL", "GENERATED");
    }

    @Override
    public boolean isDefaultValueSequence() {
        Object defaultValue = this.getDefaultValue();
        if (defaultValue instanceof CharSequence sequence) {
            String def = sequence.toString();
            return StringUtil.startWithIgnoreCase(def, "nextval(")
                    || StringUtil.endsWithIgnoreCase(def, ".NEXTVAL");
        }
        return false;
    }

    @Override
    public String getSequenceName() {
        Object defaultValue = this.getDefaultValue();
        if (!(defaultValue instanceof CharSequence sequence)) {
            return null;
        }
        String def = sequence.toString().trim();
        if (StringUtil.startWithIgnoreCase(def, "nextval(")) {
            def = def.substring("nextval(".length());
            int idx = def.indexOf("::");
            if (idx > 0) {
                def = def.substring(0, idx);
            }
            def = def.replace("'", "").replace(")", "").trim();
            return def;
        }
        if (StringUtil.endsWithIgnoreCase(def, ".NEXTVAL")) {
            return def.substring(0, def.lastIndexOf("."));
        }
        return null;
    }

    /**
     * 获取推荐长度
     *
     * @return 推荐长度
     */
    public Integer suggestSize() {
        return DBColumnFieldManager.suggestSize(DBDialect.POSTGRESQL, this.getType());
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.POSTGRESQL;
    }

    @Override
    public boolean isYearType() {
        return ShellPostgresqlColumnUtil.isYearType(this.getType());
    }

    @Override
    public boolean isDateType() {
        return ShellPostgresqlColumnUtil.isDateType(this.getType());
    }

    @Override
    public boolean isDateTimeType() {
        return ShellPostgresqlColumnUtil.isDateTimeType(this.getType());
    }

    @Override
    public boolean isTimeType() {
        return ShellPostgresqlColumnUtil.isTimeType(this.getType());
    }

    @Override
    public void copy(PostgresqlColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setValue(column.getValue());
        }
    }

}
