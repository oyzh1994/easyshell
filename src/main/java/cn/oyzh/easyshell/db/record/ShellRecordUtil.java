package cn.oyzh.easyshell.db.record;

import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDefaultValueUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussDefaultValueUtil;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseDefaultValueUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBDefaultValueUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.util.DBUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 统一记录页公共工具。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellRecordUtil {

    /**
     * SQL 数值字面量（整数、小数、科学计数法）
     */
    private static final Pattern NUMERIC_LITERAL = Pattern.compile(
            "[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?");

    /**
     * 构造ShellRecordUtil实例
     */
    private ShellRecordUtil() {
    }

    /**
     * 将回查记录的值复制回当前记录。
     *
     * @param target 目标记录
     * @param source 回查记录
     */
    public static void copyValues(DBRecord target, DBRecord source) {
        if (target == null || source == null) {
            return;
        }
        for (String column : source.columns()) {
            Object value = source.getValue(column);
            if (value != null) {
                target.putValue(column, value);
            }
        }
    }

    /**
     * 判断字段集合是否具备可用的主键或序列默认值。
     *
     * @param columns 字段集合
     * @return 具备返回 true
     */
    public static boolean hasPrimaryKey(List<? extends DBColumn> columns) {
        if (columns == null) {
            return false;
        }
        for (DBColumn column : columns) {
            if (column.isPrimaryKey() || column.isAutoIncrement() || column.isDefaultValueSequence()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 归一化新建行填入的字段默认值。
     *
     * <p>达梦/Oracle 等方言的数据字典（DATA_DEFAULT）会把字符型默认值回读成带引号的 SQL 字面量，
     * 例如用户在设计页填的 {@code aaa} 会回读成 {@code 'aaa'}。设计页回显保留原文无妨（DDL 生成时
     * wrapData 能兼容首尾引号），但新建数据行填入单元格后，INSERT 用绑定参数会把带引号的字符串
     * 原样写进库，导致真实值变成含引号的 {@code 'aaa'}。因此仅在“新增行填默认值”这一处按方言
     * 去掉成对首尾引号，还原为实际数据值；数字、函数、普通字符串不受影响。
     * SQL Server 数据字典保存的是完整默认表达式（如 {@code ((0))}、{@code (N'NEW')}、
     * {@code (SYSUTCDATETIME())}），需还原字面量，无法客户端求值的返回 null 交由数据库计算。</p>
     *
     * @param defaultValue 字段默认值（可能来自数据字典的 SQL 字面量文本）
     * @param dialect      方言
     * @return 归一化后的默认值
     */
    public static Object normalizeNewRecordDefault(Object defaultValue, DBDialect dialect) {
        if (dialect == DBDialect.SQLSERVER) {
            return ShellSqlServerDataUtil.defaultValueData(defaultValue);
        }
        if (dialect == DBDialect.POSTGRESQL) {
            return ShellPostgresqlDefaultValueUtil.defaultValueData(defaultValue);
        }
        if (dialect == DBDialect.OPENGAUSS) {
            return ShellOpenGaussDefaultValueUtil.defaultValueData(defaultValue);
        }
        if (dialect == DBDialect.KINGBASE) {
            return ShellKingbaseDefaultValueUtil.defaultValueData(defaultValue);
        }
        if (dialect == DBDialect.COCKROACHDB) {
            return ShellCockroachDBDefaultValueUtil.defaultValueData(defaultValue);
        }
        return DBUtil.unwrapData(defaultValue, dialect);
    }

    /**
     * 判断字段当前值是否为尚未求值的默认值表达式。
     *
     * <p>SQLite 的 {@code dflt_value}、其它方言的数据字典会把 {@code DEFAULT CURRENT_TIMESTAMP}、
     * {@code DEFAULT (datetime('now'))} 等表达式回读为不带引号的 SQL 文本。新建行把这个文本填入
     * 单元格后，如果 INSERT 仍以绑定参数写入，数据库只会把它当成普通字符串，SQLite 会静默存成
     * 字面量 {@code CURRENT_TIMESTAMP}，MySQL 等严格方言则直接报错。因此当字段值就是该列声明的
     * 非字面量默认值表达式时，应把该列从 INSERT 中省略，交给数据库按 DEFAULT 求值。</p>
     *
     * @param column 字段
     * @param value  当前值
     * @return 是未求值的默认值表达式返回 true
     */
    public static boolean isUnresolvedDefaultExpression(DBColumn column, Object value) {
        if (column == null || !(value instanceof CharSequence valueText)) {
            return false;
        }
        Object defaultValue = column.getDefaultValue();
        if (!(defaultValue instanceof CharSequence defaultText)) {
            return false;
        }
        String valueExpr = stripOuterParentheses(valueText.toString());
        String defaultExpr = stripOuterParentheses(defaultText.toString());
        if (valueExpr.isEmpty() || defaultExpr.isEmpty()) {
            return false;
        }
        if (!valueExpr.equalsIgnoreCase(defaultExpr)) {
            return false;
        }
        return isExpressionText(defaultExpr);
    }

    /**
     * 去除包裹整个表达式的最外层括号。
     *
     * @param text 文本
     * @return 去括号后的文本
     */
    private static String stripOuterParentheses(String text) {
        String result = text == null ? "" : text.trim();
        while (result.length() >= 2 && result.charAt(0) == '('
                && result.charAt(result.length() - 1) == ')') {
            int depth = 0;
            boolean wrapsWhole = true;
            for (int index = 0; index < result.length(); index++) {
                char current = result.charAt(index);
                if (current == '(') {
                    depth++;
                } else if (current == ')') {
                    depth--;
                    if (depth == 0 && index < result.length() - 1) {
                        wrapsWhole = false;
                        break;
                    }
                }
            }
            if (!wrapsWhole || depth != 0) {
                break;
            }
            result = result.substring(1, result.length() - 1).trim();
        }
        return result;
    }

    /**
     * 判断默认值文本是否为 SQL 表达式（而非字符串、数值、NULL、布尔或二进制字面量）。
     *
     * @param text 去括号后的默认值文本
     * @return 是表达式返回 true
     */
    private static boolean isExpressionText(String text) {
        if (text.length() >= 2) {
            char first = text.charAt(0);
            char last = text.charAt(text.length() - 1);
            if ((first == '\'' && last == '\'') || (first == '"' && last == '"')) {
                return false;
            }
            if (text.length() >= 3 && (first == 'x' || first == 'X') && text.charAt(1) == '\''
                    && last == '\'') {
                return false;
            }
        }
        if (text.equalsIgnoreCase("NULL") || text.equalsIgnoreCase("TRUE")
                || text.equalsIgnoreCase("FALSE")) {
            return false;
        }
        return !NUMERIC_LITERAL.matcher(text).matches();
    }

    /**
     * 判断异常是否为外键约束冲突。
     * <p>记录页一次新增多条自引用外键记录时，子行可能先于父行尝试插入，
     * 需要识别该异常后延后重试，而不是直接中止整批应用。</p>
     *
     * @param ex 异常
     * @return 属于外键约束冲突返回 true
     */
    public static boolean isForeignKeyViolation(Throwable ex) {
        Throwable cause = ex;
        while (cause != null) {
            if (cause instanceof SQLException sqlException) {
                String state = sqlException.getSQLState();
                if ("23503".equals(state) || "23506".equals(state)) {
                    return true;
                }
                int code = sqlException.getErrorCode();
                // MySQL/MariaDB 1451/1452，SQL Server 547，Oracle 2291/2292，
                // DB2 -530，达梦 -2672
                if (code == 1451 || code == 1452 || code == 547
                        || code == 2291 || code == 2292 || code == -530 || code == -2672) {
                    return true;
                }
                String message = sqlException.getMessage();
                if (message != null) {
                    String lower = message.toLowerCase(Locale.ROOT);
                    if (lower.contains("foreign key") || message.contains("外键")
                            || message.contains("引用约束")) {
                        return true;
                    }
                }
            }
            Throwable next = cause.getCause();
            cause = next == cause ? null : next;
        }
        return false;
    }

    /**
     * 判断记录页是否需要显示“缺少主键”警告。
     *
     * <p>该警告针对的是“更新及删除时按全字段条件定位记录”的风险，只有可编辑目标才需要主键。
     * 只读目标（如 SQLite 视图、其它数据库的只读视图）不能更新/删除记录，即使列上没有主键标记也不应告警，
     * 否则会把“底层表有主键但视图元数据不暴露主键”的情况误报成异常。</p>
     *
     * @param editable 目标是否可编辑
     * @param columns  字段集合
     * @return 需要显示警告返回 true
     */
    public static boolean shouldWarnMissingPrimaryKey(boolean editable, List<? extends DBColumn> columns) {
        return editable && !hasPrimaryKey(columns);
    }
}
