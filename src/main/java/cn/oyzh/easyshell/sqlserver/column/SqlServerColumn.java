package cn.oyzh.easyshell.sqlserver.column;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SqlServer数据库字段信息
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerColumn extends DBObject implements DBColumn, ObjectCopier<SqlServerColumn> {

    private static final Pattern SEQUENCE_DEFAULT_PATTERN = Pattern.compile(
            "(?is)\\bNEXT\\s+VALUE\\s+FOR\\s+"
                    + "((?:\\[[^\\]]+\\]|[\\p{L}\\p{N}_$]+)"
                    + "(?:\\s*\\.\\s*(?:\\[[^\\]]+\\]|[\\p{L}\\p{N}_$]+))?)");

    /**
     * 普通列
     */
    public static final String KIND_NORMAL = "NORMAL";

    /**
     * 生成列
     */
    public static final String KIND_GENERATED = "GENERATED";

    /**
     * 构造SqlServer数据库字段
     */
    public SqlServerColumn() {

    }

    /**
     * 构造SqlServer数据库字段
     *
     * @param name 字段名称
     */
    public SqlServerColumn(String name) {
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
                return "1";
            }
            if (StringUtil.equalsAnyIgnoreCase(valStr, "false", "f", "no", "off", "0")) {
                return "0";
            }
        }
        // SQL Server系统表保存的是完整默认表达式，括号、Unicode字符串和函数都需要原样输出。
        if (StringUtil.startWithIgnoreCase(valStr, "(")
                || StringUtil.startWithIgnoreCase(valStr, "N'")
                || StringUtil.startWithIgnoreCase(valStr, "CURRENT_")
                || StringUtil.startWithAnyIgnoreCase(valStr, "GETDATE(", "GETUTCDATE(",
                "SYSDATETIME(", "SYSUTCDATETIME(", "NEWID(", "NEWSEQUENTIALID(",
                "NEXT VALUE FOR")
                || SEQUENCE_DEFAULT_PATTERN.matcher(valStr).find()) {
            return valStr;
        }
        return DBUtil.wrapData(defaultValue, DBDialect.SQLSERVER);
    }

    /**
     * 是否为SQL Server自动维护的rowversion列。
     *
     * @return 结果
     */
    public boolean isRowVersion() {
        return StringUtil.equalsAnyIgnoreCase(this.getType(), "ROWVERSION", "TIMESTAMP");
    }

    /**
     * 是否需要删除并重建生成列
     *
     * @return 结果
     */
    public boolean requiresGeneratedColumnRebuild() {
        return !this.isCreated()
                && !this.isDeleted()
                && (this.isGeneratedChanged()
                || (this.isGenerated() && this.isGeneratedExpressionChanged())
                || (this.isGenerated() && this.isGeneratedStorageChanged()));
    }

    /**
     * 是否IDENTITY自动递增类型
     *
     * @return 结果
     */
    public boolean isIdentityAutoIncrementType() {
        return StringUtil.equalsIgnoreCase(this.getAutoIncrementType(), "IDENTITY");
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

    @Override
    public boolean isDefaultValueSequence() {
        Object defaultValue = this.getDefaultValue();
        if (defaultValue instanceof CharSequence sequence) {
            return SEQUENCE_DEFAULT_PATTERN.matcher(sequence).find();
        }
        return false;
    }

    @Override
    public String getSequenceName() {
        Object defaultValue = this.getDefaultValue();
        if (!(defaultValue instanceof CharSequence sequence)) {
            return null;
        }
        Matcher matcher = SEQUENCE_DEFAULT_PATTERN.matcher(sequence);
        return matcher.find() ? matcher.group(1).trim() : null;
    }

    /**
     * 获取推荐长度
     *
     * @return 推荐长度
     */
    public Integer suggestSize() {
        return DBColumnFieldManager.suggestSize(DBDialect.SQLSERVER, this.getType());
    }

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLSERVER;
    }

    @Override
    public boolean isYearType() {
        return ShellSqlServerColumnUtil.isYearType(this.getType());
    }

    @Override
    public boolean isDateType() {
        return ShellSqlServerColumnUtil.isDateType(this.getType());
    }

    @Override
    public boolean isDateTimeType() {
        return ShellSqlServerColumnUtil.isDateTimeType(this.getType());
    }

    @Override
    public boolean isTimeType() {
        return ShellSqlServerColumnUtil.isTimeType(this.getType());
    }

    @Override
    public void copy(SqlServerColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setValue(column.getValue());
        }
    }

}
