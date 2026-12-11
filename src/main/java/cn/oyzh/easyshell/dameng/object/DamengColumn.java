package cn.oyzh.easyshell.dameng.object;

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
 * @since 2025-11-06
 */
public class DamengColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<DamengColumn> {

    /**
     * 构造达梦数据库字段
     */
    public DamengColumn() {
        super(DBDialect.DAMENG);

    }

    /**
     * 构造达梦数据库字段
     *
     * @param name 字段名称
     */
    public DamengColumn(String name) {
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
    public void copy(DamengColumn column) {
        if (column != null) {
            this.copyColumn(column);
        }
    }

}
