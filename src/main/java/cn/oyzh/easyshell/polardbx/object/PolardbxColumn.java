package cn.oyzh.easyshell.polardbx.object;
import java.util.Locale;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db.base.ShellDBColumnBase;

/**
 * PolarDB-X字段
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxColumn extends ShellDBColumnBase implements DBColumn, ObjectCopier<PolardbxColumn> {

    /**
     * 构造字段
     */
    public PolardbxColumn() {
        super(DBDialect.POLARDBX);

    }

    /**
     * 构造字段
     *
     * @param name 名称
     */
    public PolardbxColumn(String name) {
        this();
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
     * <p>PolarDB-X 当前不支持直接修改普通列和生成列的关系，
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

//    /**
//     * 获取推荐长度
//     *
//     * @return 推荐长度
//     */
//    public Integer suggestSize() {
//        return DBColumnFieldManager.suggestSize(this.getDialect(), this.getType());
//    }

    /**
     * 解析字段类型
     *
     * @param type 字段类型
     * @return 字段类型
     */
    private String parseType(String type) {
        // PolarDB-X 对部分列（如视图列）返回的类型串会在逗号/括号周围带空格，如 "decimal(18, 2)"，
        // 统一 trim 后再解析，避免 Integer.parseInt 因空白字符抛 NumberFormatException
        type = type.trim();
        if (!type.contains("(") && !type.contains(" ")) {
            return type;
        }
        type = type.toLowerCase(Locale.ROOT);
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

        String _type = type.substring(0, type.indexOf("(")).trim();
        String sub1 = type.substring(type.indexOf("(") + 1, type.lastIndexOf(")")).trim();
        this.setType(_type);
        // 枚举
        if (this.supportEnum()) {
            this.setValue(sub1);
        } else if (sub1.contains(",")) {// 小数
            String[] arr = sub1.split(",");
            this.setSize(Integer.parseInt(arr[0].trim()));
            this.setDigits(Integer.parseInt(arr[1].trim()));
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
        // PolarDB-X 对视图列返回字符串 "NULL" 作为排序规则，且排序规则不一定带 "_" 前缀
        if (StringUtil.isEmpty(collation) || "NULL".equalsIgnoreCase(collation)) {
            return;
        }
        this.setCollation(collation);
        int index = collation.indexOf("_");
        if (index > 0) {
            this.setCharset(collation.substring(0, index));
        }
    }

    /**
     * 初始化字段
     *
     * @param columnType  字段类型
     * @param columnExtra 字段额外信息
     */
    public void initColumn(String columnType, String columnExtra) {
        columnType = columnType.trim();
        if (!columnType.contains("(") && !columnType.contains(" ")) {
            this.setType(columnType.toUpperCase(Locale.ROOT));
        } else if (!columnType.contains("(")) {
            this.setType(columnType.toUpperCase(Locale.ROOT));
        } else {
            String type = columnType.substring(0, columnType.indexOf("(")).trim();
            this.setType(type.toUpperCase(Locale.ROOT));
            String sub1 = columnType.substring(columnType.indexOf("(") + 1, columnType.lastIndexOf(")")).trim();
            if (this.supportEnum()) {
                this.setValue(sub1);
            } else if (sub1.contains(",")) {
                String[] arr = sub1.split(",");
                this.setSize(Integer.parseInt(arr[0].trim()));
                this.setDigits(Integer.parseInt(arr[1].trim()));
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
    public void copy(PolardbxColumn column) {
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
        }
        super.setType(type);
    }
}
