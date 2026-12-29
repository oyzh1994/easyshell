package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Objects;
import java.util.Locale;

/**
 * 达梦数据库字段信息
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<FirebirdColumn> {

    /**
     * 构造达梦数据库字段
     */
    public FirebirdColumn() {
        super(DBDialect.FIREBIRD);

    }

    /**
     * 构造达梦数据库字段
     *
     * @param name 字段名称
     */
    public FirebirdColumn(String name) {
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
            // 达梦 ALL_TAB_COLUMNS.DATA_DEFAULT 把 CURRENT_TIMESTAMP 原样回读（无括号），
            // 而旧代码只认带括号的 CURRENT_TIMESTAMP()，裸写法会落到 wrapData 被包成
            // 'CURRENT_TIMESTAMP' 字符串字面量，ALTER ... MODIFY 时报「DEFAULT约束表达式无效」。
            // 两种写法都归一成不括引号的 CURRENT_TIMESTAMP（与 PG/SQLServer 一致）。
            if (StringUtil.equalsAnyIgnoreCase(valStr, "CURRENT_TIMESTAMP()", "CURRENT_TIMESTAMP")) {
                return "CURRENT_TIMESTAMP";
            }
        }
        return DBUtil.wrapData(defaultValue, this.getDialect());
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

    /**
     * 是否需要字符中转来修改字段类型。
     *
     * <p>达梦在「表中有数据行」时，数值类型与日期时间类型之间不允许直接 MODIFY，
     * 否则报 {@code [-6119] Invalid data type}（即使该列数据全为 NULL 也一样；空表则可以）。
     * 数值类型直接转 DATE/TIMESTAMP 会失败，CAST(... AS DATE) 又会被禁止（{@code [-6120]}
     * Type cast is forbidden}，参见 Oracle 兼容模式）。唯一可行的路径是先 MODIFY 成字符类型
     * （字符↔任意类型都允许），再 MODIFY 成目标类型。本方法只在类型发生「数值↔日期时间」
     * 跨族变更时返回 true，供 SQL 生成器插入中转语句。</p>
     *
     * <p>整数类型（INT/BIGINT/SMALLINT）与日期互转在达梦实测可直接 MODIFY，不需要中转；
     * 只有高精度数值类型（DECIMAL/NUMERIC/NUMBER/FLOAT/DOUBLE/REAL）才受此限制，
     * 因此整数↔日期不在本方法覆盖范围。</p>
     *
     * @return 是否需要 VARCHAR 中转
     */
    public boolean requiresTemporalTypeBridge() {
        if (this.isCreated() || this.isDeleted() || !this.isTypeChanged()) {
            return false;
        }
        String original = normalizeTypeName(this.getTypeOriginal());
        String target = normalizeTypeName(this.getType());
        return (isHighPrecisionNumeric(original) && isTemporalType(target))
                || (isTemporalType(original) && isHighPrecisionNumeric(target));
    }

    /**
     * 归一化类型名：去掉长度/精度括号、转大写。
     */
    private static String normalizeTypeName(String type) {
        if (StringUtil.isBlank(type)) {
            return "";
        }
        String name = type.trim().toUpperCase(Locale.ROOT);
        int paren = name.indexOf('(');
        if (paren > 0) {
            name = name.substring(0, paren).trim();
        }
        return name;
    }

    /**
     * 是否受达梦数值↔日期转换限制的高精度数值类型。
     */
    private static boolean isHighPrecisionNumeric(String type) {
        return StringUtil.equalsAny(type, "DECIMAL", "NUMERIC", "NUMBER",
                "FLOAT", "DOUBLE", "DOUBLE PRECISION", "REAL");
    }

    /**
     * 是否为达梦日期时间类型。
     */
    private static boolean isTemporalType(String type) {
        return StringUtil.equalsAny(type, "DATE", "TIMESTAMP", "DATETIME", "TIME",
                "TIME WITH TIME ZONE", "TIMESTAMP WITH TIME ZONE",
                "TIMESTAMP WITH LOCAL TIME ZONE", "DATETIME WITH TIME ZONE");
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
        return DBColumnFieldManager.fieldNames(this.getDialect()).stream()
                .noneMatch(type -> Objects.equals(type.trim().toUpperCase(Locale.ROOT),
                        this.getType().trim().toUpperCase(Locale.ROOT)));
    }

//    /**
//     * 获取推荐长度
//     *
//     * @return 推荐长度
//     */
//    public Integer suggestSize() {
//        return DBColumnFieldManager.suggestSize(this.getDialect(), this.getType());
//    }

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
    public void copy(FirebirdColumn column) {
        if (column != null) {
            this.copyColumn(column);
        }
    }

}
