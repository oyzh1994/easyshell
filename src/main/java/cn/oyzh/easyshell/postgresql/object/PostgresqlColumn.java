package cn.oyzh.easyshell.postgresql.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.postgresql.util.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * PostgreSQL数据库字段信息
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<PostgresqlColumn> {

    /**
     * 生成列存储方式：落盘存储
     */
    public static final String STORAGE_STORED = "STORED";

    /**
     * 生成列存储方式：读取时计算（PostgreSQL 18 起支持）
     */
    public static final String STORAGE_VIRTUAL = "VIRTUAL";

    /**
     * 构造PostgreSQL数据库字段
     */
    public PostgresqlColumn() {
        super(DBDialect.POSTGRESQL);

    }

    /**
     * 构造PostgreSQL数据库字段
     *
     * @param name 字段名称
     */
    public PostgresqlColumn(String name) {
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
        return DBUtil.wrapData(defaultValue, this.getDialect());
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
     * PostgreSQL 12 起支持生成列（{@code GENERATED ALWAYS AS (...) STORED}），
     * 18 起支持虚生成列，因此设计页需要提供生成列相关属性。
     *
     * @return 支持返回 {@code true}
     */
    @Override
    public boolean supportGenerated() {
        return true;
    }

    /**
     * 是否需要删除并重建生成列。
     * <p>
     * PostgreSQL 的 {@code SET EXPRESSION} 只能作用于已经是生成列的字段，普通列无法原地转成生成列；
     * STORED/VIRTUAL 存储方式也不能通过 ALTER 修改。因此这两类变更只能删除后重建。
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

    /**
     * 清理普通列与生成列互斥的属性。
     * <p>
     * 生成列不允许默认值、自增与「按当前时间戳更新」，存储方式缺省为 STORED；
     * 普通列则必须清掉生成列表达式与存储方式，否则建表/改表时会带上残留的生成子句。
     */
    public void normalizeGeneratedAttributes() {
        if (this.isGenerated()) {
            this.setAutoIncrement(false);
            this.setDefaultValue(null);
            this.setUpdateOnCurrentTimestamp(false);
            if (StringUtil.isBlank(this.getGeneratedStorage())) {
                this.setGeneratedStorage(STORAGE_STORED);
            }
            this.setVirtual(StringUtil.equalsIgnoreCase(this.getGeneratedStorage(), STORAGE_VIRTUAL));
        } else {
            this.setGeneratedExpression(null);
            this.setGeneratedStorage(null);
            this.setVirtual(false);
        }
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

//    /**
//     * 获取推荐长度
//     *
//     * @return 推荐长度
//     */
//    public Integer suggestSize() {
//        return DBColumnFieldManager.suggestSize(this.getDialect(), this.getType());
//    }

    @Override
    public void copy(PostgresqlColumn column) {
        if (column != null) {
            this.copyColumn(column);
            this.setValue(column.getValue());
        }
    }

}
