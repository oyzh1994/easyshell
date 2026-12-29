package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.common.util.StringUtil;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ClickHouse SQL 文本规整与视图 DDL 解析工具。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ClickhouseSqlUtil {

    private static final Pattern CREATE_VIEW = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(OR\\s+REPLACE\\s+)?(?:MATERIALIZED\\s+)?VIEW\\s+"
                    + "(?:IF\\s+NOT\\s+EXISTS\\s+)?(`(?:[^`]|``)*`|\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*)"
                    + "(?:\\s*\\.\\s*(`(?:[^`]|``)*`|\"(?:[^\"]|\"\")*\"|[A-Za-z_][A-Za-z0-9_$]*))?"
                    + "\\s+AS\\s+(.+?)\\s*;?\\s*$");

    private ClickhouseSqlUtil() {
    }

    /**
     * CREATE VIEW 语句解析结果
     *
     * @param name       视图名
     * @param definition SELECT 定义
     * @param replace    是否 OR REPLACE
     */
    public record CreateViewStatement(String name, String definition, boolean replace) {
    }

    /**
     * 规整待执行的 ClickHouse SQL 语句
     *
     * @param sql SQL 语句
     * @return 规整后的 SQL
     */
    public static String normalizeStatement(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        String value = sql.trim();
        if (!value.endsWith(";")) {
            value += ";";
        }
        return value;
    }

    /**
     * 解析 CREATE VIEW 语句
     *
     * @param sql SQL 语句
     * @return 解析结果，非 CREATE VIEW 返回 null
     */
    public static CreateViewStatement parseCreateView(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = CREATE_VIEW.matcher(sql);
        if (!matcher.matches()) {
            return null;
        }
        String first = matcher.group(2);
        String second = matcher.group(3);
        String name = unquoteIdentifier(StringUtil.isNotBlank(second) ? second : first);
        String definition = matcher.group(4).trim();
        while (definition.endsWith(";")) {
            definition = definition.substring(0, definition.length() - 1).trim();
        }
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            return null;
        }
        String replace = matcher.group(1);
        return new CreateViewStatement(name, definition,
                StringUtil.isNotBlank(replace) && "or replace".equals(replace.trim().toLowerCase(Locale.ROOT)));
    }

    /**
     * 去掉标识符定界符
     *
     * @param name 标识符
     * @return 结果
     */
    public static String unquoteIdentifier(String name) {
        String value = StringUtil.blankToDefault(name, "").trim();
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '`' && last == '`')) {
                return value.substring(1, value.length() - 1).replace("``", "`");
            }
            if (first == '"' && last == '"') {
                return value.substring(1, value.length() - 1).replace("\"\"", "\"");
            }
        }
        return value;
    }
}