package cn.oyzh.easyshell.db;

import cn.oyzh.common.util.StringUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 视图定义解析工具。
 * <p>
 * MySQL / MariaDB 的 information_schema.COLUMNS 不会给视图列打主键标记，
 * 可更新视图的写入实际落在基表上，只有把视图定义还原成「单表 + 简单字段投影」
 * 才能安全地把基表主键补回视图列。本类只做纯文本解析，不访问数据库。
 * <p>
 * 解析前提是 MySQL / MariaDB 规范化输出的反引号标识符；其它方言的
 * VIEW_DEFINITION 写法不同（例如 PostgreSQL 用双引号或不加引号），不要直接复用。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public final class ShellViewDefinitionUtil {

    /**
     * 非单表视图关键字：出现任意一个都无法确定唯一基表
     */
    private static final Pattern MULTI_TABLE_PATTERN =
            Pattern.compile("(?i)\\b(JOIN|UNION|INTERSECT|EXCEPT|GROUP\\s+BY|HAVING|DISTINCT)\\b");

    /**
     * 子查询计数
     */
    private static final Pattern SELECT_PATTERN = Pattern.compile("(?i)\\bSELECT\\b");

    /**
     * 投影字段别名
     */
    private static final Pattern COLUMN_ALIAS_PATTERN =
            Pattern.compile("(?is)^(.*?)\\s+AS\\s+(`(?:[^`]|``)++`|[^\\s]+)\\s*$");

    /**
     * 简单字段引用，支持未加引号与反引号标识符
     */
    private static final Pattern SIMPLE_COLUMN_PATTERN = Pattern.compile(
            "^(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+)"
                    + "(?:\\s*\\.\\s*(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+))*+$");

    /**
     * FROM 后的表引用，支持 `库`.`表` 或 库.表
     */
    private static final Pattern FROM_PATTERN = Pattern.compile(
            "(?is)\\bFROM\\s+((?:`(?:``|[^`])++`|[A-Za-z0-9_$]+)"
                    + "(?:\\s*\\.\\s*(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+))?)");

    /**
     * 构造ShellViewDefinitionUtil实例
     */
    private ShellViewDefinitionUtil() {
    }

    /**
     * 从视图定义解析基表，仅单表视图返回结果。
     *
     * @param definition 视图定义
     * @param defaultDb  默认库名
     * @return 数组为[库名, 表名]，非单表视图返回 null
     */
    public static String[] sourceTable(String definition, String defaultDb) {
        if (StringUtil.isBlank(definition) || MULTI_TABLE_PATTERN.matcher(definition).find()) {
            return null;
        }
        // 含子查询时第一个 FROM 未必是基表，直接放弃
        Matcher selectMatcher = SELECT_PATTERN.matcher(definition);
        int selectCount = 0;
        while (selectMatcher.find()) {
            selectCount++;
        }
        if (selectCount != 1) {
            return null;
        }
        Matcher matcher = FROM_PATTERN.matcher(definition);
        if (!matcher.find()) {
            return null;
        }
        String[] parts = matcher.group(1).split("\\s*\\.\\s*");
        String tableName = unquote(parts[parts.length - 1]);
        String tableDb = parts.length > 1 ? unquote(parts[parts.length - 2]) : defaultDb;
        if (StringUtil.isBlank(tableName) || StringUtil.isBlank(tableDb)) {
            return null;
        }
        return new String[]{tableDb, tableName};
    }

    /**
     * 从视图定义里找出基表字段对应的视图字段名。
     * <p>
     * VIEW_DEFINITION 会把投影规范化成 `库`.`表`.`字段` AS `别名`，
     * 只接受这种简单字段投影；表达式（如 `id` + 1）不算。
     *
     * @param definition   视图定义
     * @param sourceColumn 基表字段
     * @return 视图字段名，无法确定时返回 null
     */
    public static String columnAlias(String definition, String sourceColumn) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(sourceColumn)) {
            return null;
        }
        // 字段名里的反引号在视图定义中会被转义成两个反引号
        String quotedSource = sourceColumn.replace("`", "``");
        Pattern pattern = Pattern.compile("(?is)(?:`(?:[^`]|``)*+`\\s*\\.\\s*)*+`"
                + Pattern.quote(quotedSource) + "`\\s+AS\\s+`((?:[^`]|``)++)`");
        Matcher matcher = pattern.matcher(definition);
        if (matcher.find()) {
            return unquote(matcher.group(1));
        }
        // PolarDB-X 的 VIEW_DEFINITION 不做别名规范化，直接投影字段时不会输出 AS，
        // 此时视图字段名就是基表字段名；要求该字段是 SELECT 列表中的完整投影项（前面是 SELECT 或逗号，
        // 后面是逗号或 FROM），避免误匹配表达式或别名中的同名字段
        Pattern directPattern = Pattern.compile("(?is)(?:\\bselect\\s+|,\\s*)(?:`(?:[^`]|``)*+`\\s*\\.\\s*)*+`"
                + Pattern.quote(quotedSource) + "`\\s*(?=,|FROM\\b)");
        if (directPattern.matcher(definition).find()) {
            return sourceColumn;
        }
        // Dolt 等方言的 VIEW_DEFINITION 不输出反引号，直接给出未加引号的投影与别名（如 SELECT id AS view_id, name FROM t），
        // 此时按顶层投影逐项解析，只接受单字段投影或单字段别名。
        for (String expression : selectExpressions(definition)) {
            if (isWildcardProjection(expression)) {
                return sourceColumn;
            }
            String projection = expression.trim();
            String sourceExpression = projection;
            String outputName = null;
            Matcher aliasMatcher = COLUMN_ALIAS_PATTERN.matcher(projection);
            if (aliasMatcher.matches()) {
                sourceExpression = aliasMatcher.group(1).trim();
                outputName = unquote(aliasMatcher.group(2));
            }
            if (!SIMPLE_COLUMN_PATTERN.matcher(sourceExpression).matches()) {
                continue;
            }
            if (StringUtil.equalsIgnoreCase(sourceColumn, lastIdentifier(sourceExpression))) {
                return outputName != null ? outputName : sourceColumn;
            }
        }
        return null;
    }

    /**
     * 获取标识符路径的最后一段并去掉反引号。
     *
     * @param value 标识符
     * @return 结果
     */
    private static String lastIdentifier(String value) {
        int start = 0;
        boolean quoted = false;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current == '`') {
                if (quoted && index + 1 < value.length() && value.charAt(index + 1) == '`') {
                    index++;
                } else {
                    quoted = !quoted;
                }
            } else if (current == '.' && !quoted) {
                start = index + 1;
            }
        }
        return unquote(value.substring(start).trim());
    }

    /**
     * 判断投影项是否为通配投影（{@code *} 或 {@code alias.*}）
     *
     * @param expression 投影项
     * @return 是否通配投影
     */
    public static boolean isWildcardProjection(String expression) {
        if (StringUtil.isBlank(expression)) {
            return false;
        }
        return Pattern.compile("^(?:(?:`(?:``|[^`])++`|[A-Za-z0-9_$]+)\\s*\\.\\s*)?\\*$")
                .matcher(expression.trim()).matches();
    }

    /**
     * 从视图定义里拆出 SELECT 投影列表。
     * <p>
     * 调用方应先通过 {@link #sourceTable(String, String)} 确认是单表单 SELECT 视图，
     * 本方法只按顶层逗号拆分，保留每一项的原始表达式与别名。
     *
     * @param definition 视图定义
     * @return SELECT 投影表达式列表，无法解析时返回空列表
     */
    public static List<String> selectExpressions(String definition) {
        if (StringUtil.isBlank(definition)) {
            return List.of();
        }
        Matcher matcher = Pattern.compile("(?is)^\\s*SELECT\\s+(.*?)\\s+FROM\\s+")
                .matcher(definition);
        if (!matcher.find()) {
            return List.of();
        }
        return splitTopLevel(matcher.group(1), ',');
    }

    /**
     * 按顶层分隔符拆分表达式，忽略括号和字符串/标识符引号内的分隔符。
     *
     * @param value     表达式文本
     * @param separator 分隔符
     * @return 拆分结果
     */
    private static List<String> splitTopLevel(String value, char separator) {
        List<String> result = new ArrayList<>();
        int start = 0;
        int depth = 0;
        char quote = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (quote != 0) {
                if (current == quote) {
                    if (index + 1 < value.length() && value.charAt(index + 1) == quote) {
                        index++;
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (current == '\'' || current == '"' || current == '`') {
                quote = current;
            } else if (current == '(') {
                depth++;
            } else if (current == ')') {
                depth--;
            } else if (current == separator && depth == 0) {
                result.add(value.substring(start, index).trim());
                start = index + 1;
            }
        }
        result.add(value.substring(start).trim());
        return result;
    }

    /**
     * 去掉标识符两侧的反引号
     *
     * @param value 标识符
     * @return 结果
     */
    private static String unquote(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() >= 2 && result.startsWith("`") && result.endsWith("`")) {
            result = result.substring(1, result.length() - 1);
        }
        return result.replace("``", "`");
    }
}
