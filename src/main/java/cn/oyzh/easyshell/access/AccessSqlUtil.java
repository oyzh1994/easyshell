package cn.oyzh.easyshell.access;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Microsoft Access SQL 文本规整与视图 DDL 解析工具。
 * <p>
 * UCanAccess/HSQLDB 对 Access SQL 存在两处运行期限制，需要在执行前统一规整：
 * <ul>
 *     <li>约束/索引名上限 64 字符，历史转储文件中可能残留超长的 {@code __easyshell_new_<hex>} 临时名；</li>
 *     <li>反引号标识符内出现单引号（如列名 {@code 'ACTIVE'}）时 HSQLDB 会把单引号当字符串边界，
 *     导致 {@code unexpected token: [}，需要规整为安全标识符。</li>
 * </ul>
 * 另外 {@code CREATE VIEW}/{@code DROP VIEW} 无法经 UCanAccess JDBC 执行，需由客户端解析后走 Jackcess 写入。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public final class AccessSqlUtil {

    private static final Pattern CREATE_TABLE = Pattern.compile("(?is)^\\s*CREATE\\s+TABLE\\b.*");

    private static final Pattern CREATE_INDEX = Pattern.compile("(?is)^\\s*CREATE\\s+(?:UNIQUE\\s+)?INDEX\\b.*");

    private static final Pattern CREATE_VIEW = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(OR\\s+REPLACE\\s+)?VIEW\\s+"
                    + "(`(?:[^`]|``)*`|\\[[^\\]]+\\]|\"[^\"]+\"|[^\\s(]+)\\s+AS\\s+(.+?)\\s*;?\\s*$");

    private static final Pattern DROP_VIEW = Pattern.compile(
            "(?is)^\\s*DROP\\s+VIEW\\s+(IF\\s+EXISTS\\s+)?"
                    + "(`(?:[^`]|``)*`|\\[[^\\]]+\\]|\"[^\"]+\"|[^\\s;]+)\\s*;?\\s*$");

    private static final Pattern DROP_TABLE = Pattern.compile(
            "(?is)^\\s*DROP\\s+TABLE\\s+(IF\\s+EXISTS\\s+)?"
                    + "(`(?:[^`]|``)*`|\\[[^\\]]+\\]|\"[^\"]+\"|[^\\s;]+)\\s*;?\\s*$");

    private AccessSqlUtil() {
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
     * DROP VIEW 语句解析结果
     *
     * @param name     视图名
     * @param ifExists 是否 IF EXISTS
     */
    public record DropViewStatement(String name, boolean ifExists) {
    }

    /**
     * DROP TABLE 语句解析结果
     *
     * @param name     表名
     * @param ifExists 是否 IF EXISTS
     */
    public record DropTableStatement(String name, boolean ifExists) {
    }

    /**
     * 是否为需要走 Jet 原生写入的视图 DDL。
     *
     * @param sql SQL 语句
     * @return 是视图 DDL 返回 true
     */
    public static boolean isViewStatement(String sql) {
        return parseCreateView(sql) != null || parseDropView(sql) != null;
    }

    /**
     * 规整反引号标识符：去掉 UCanAccess 无法解析的单引号。
     * <p>
     * 首尾成对的单引号直接剥离（如 {@code 'ACTIVE'} → {@code ACTIVE}），其余单引号替换为下划线。
     *
     * @param name 标识符名称
     * @return 规整后的名称
     */
    public static String sanitizeIdentifier(String name) {
        if (name == null || name.indexOf('\'') < 0) {
            return name;
        }
        String value = name.trim();
        if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) {
            value = value.substring(1, value.length() - 1).trim();
        }
        value = value.replace("'", "_");
        return value.isEmpty() ? "_" : value;
    }

    /**
     * 规整待执行的 Access SQL 语句。
     * <p>
     * 仅改写反引号标识符（含单引号的名称做安全化、CREATE TABLE 的 CONSTRAINT 名与
     * CREATE INDEX 的索引名按 Access 长度限制归一），字符串字面量保持原样。
     *
     * @param sql SQL 语句
     * @return 规整后的 SQL
     */
    public static String normalizeStatement(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        boolean createTable = CREATE_TABLE.matcher(sql).matches();
        boolean createIndex = CREATE_INDEX.matcher(sql).matches();
        StringBuilder out = new StringBuilder(sql.length() + 16);
        int length = sql.length();
        int index = 0;
        boolean expectConstraint = false;
        boolean expectIndex = false;
        while (index < length) {
            char ch = sql.charAt(index);
            // 单引号字符串字面量（'' 转义）原样保留
            if (ch == '\'') {
                int start = index++;
                while (index < length) {
                    if (sql.charAt(index) == '\'') {
                        if (index + 1 < length && sql.charAt(index + 1) == '\'') {
                            index += 2;
                        } else {
                            index++;
                            break;
                        }
                    } else {
                        index++;
                    }
                }
                out.append(sql, start, index);
                expectConstraint = false;
                expectIndex = false;
                continue;
            }
            // 双引号包裹内容原样保留
            if (ch == '"') {
                int start = index++;
                while (index < length) {
                    if (sql.charAt(index) == '"') {
                        if (index + 1 < length && sql.charAt(index + 1) == '"') {
                            index += 2;
                        } else {
                            index++;
                            break;
                        }
                    } else {
                        index++;
                    }
                }
                out.append(sql, start, index);
                expectConstraint = false;
                expectIndex = false;
                continue;
            }
            // 反引号标识符
            if (ch == '`') {
                index++;
                StringBuilder raw = new StringBuilder();
                while (index < length) {
                    char current = sql.charAt(index);
                    if (current == '`') {
                        if (index + 1 < length && sql.charAt(index + 1) == '`') {
                            raw.append('`');
                            index += 2;
                        } else {
                            index++;
                            break;
                        }
                    } else {
                        raw.append(current);
                        index++;
                    }
                }
                String name = sanitizeIdentifier(raw.toString());
                if (expectConstraint) {
                    // 仅超长约束名需要规整，保留长度合法的历史名称语义（重建逻辑自会处理）
                    if (name.length() > 64) {
                        name = AccessDdlUtil.normalizeConstraintName(name);
                    }
                    expectConstraint = false;
                } else if (expectIndex) {
                    if (name.length() > 64) {
                        name = AccessDdlUtil.normalizeIndexName(null, name);
                    }
                    expectIndex = false;
                }
                out.append('`').append(name.replace("`", "``")).append('`');
                continue;
            }
            // 普通单词（关键字/未加引号标识符）
            if (Character.isLetterOrDigit(ch) || ch == '_' || ch == '$') {
                int start = index++;
                while (index < length) {
                    char current = sql.charAt(index);
                    if (Character.isLetterOrDigit(current) || current == '_' || current == '$') {
                        index++;
                    } else {
                        break;
                    }
                }
                String word = sql.substring(start, index);
                String lower = word.toLowerCase(Locale.ROOT);
                if (expectConstraint) {
                    String name = sanitizeIdentifier(word);
                    if (name.length() > 64) {
                        name = AccessDdlUtil.normalizeConstraintName(name);
                    }
                    out.append(name);
                    expectConstraint = false;
                } else if (expectIndex) {
                    String name = sanitizeIdentifier(word);
                    if (name.length() > 64) {
                        name = AccessDdlUtil.normalizeIndexName(null, name);
                    }
                    out.append(name);
                    expectIndex = false;
                } else {
                    out.append(word);
                }
                if (createTable && "constraint".equals(lower)) {
                    expectConstraint = true;
                } else if (createIndex && "index".equals(lower)) {
                    expectIndex = true;
                }
                continue;
            }
            out.append(ch);
            index++;
            if (!Character.isWhitespace(ch)
                    && (ch == '(' || ch == ',' || ch == ')' || ch == ';')) {
                expectConstraint = false;
                expectIndex = false;
            }
        }
        return out.toString();
    }

    /**
     * 解析 CREATE VIEW 语句。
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
        String name = sanitizeIdentifier(unquoteIdentifier(matcher.group(2)));
        String definition = AccessDdlUtil.stripSemicolon(matcher.group(3));
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            return null;
        }
        return new CreateViewStatement(name, definition, StringUtil.isNotBlank(matcher.group(1)));
    }

    /**
     * 解析 DROP VIEW 语句。
     *
     * @param sql SQL 语句
     * @return 解析结果，非 DROP VIEW 返回 null
     */
    public static DropViewStatement parseDropView(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = DROP_VIEW.matcher(sql);
        if (!matcher.matches()) {
            return null;
        }
        String name = sanitizeIdentifier(unquoteIdentifier(matcher.group(2)));
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return new DropViewStatement(name, StringUtil.isNotBlank(matcher.group(1)));
    }

    /**
     * 解析 DROP TABLE 语句。
     *
     * @param sql SQL 语句
     * @return 解析结果，非 DROP TABLE 返回 null
     */
    public static DropTableStatement parseDropTable(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher matcher = DROP_TABLE.matcher(sql);
        if (!matcher.matches()) {
            return null;
        }
        String name = sanitizeIdentifier(unquoteIdentifier(matcher.group(2)));
        if (StringUtil.isBlank(name)) {
            return null;
        }
        return new DropTableStatement(name, StringUtil.isNotBlank(matcher.group(1)));
    }

    /**
     * 去掉标识符外层引号。
     *
     * @param name 原始标识符
     * @return 去掉引号后的名称
     */
    private static String unquoteIdentifier(String name) {
        String value = StringUtil.blankToDefault(name, "").trim();
        if (value.length() >= 2 && value.startsWith("`") && value.endsWith("`")) {
            return value.substring(1, value.length() - 1).replace("``", "`");
        }
        if (value.length() >= 2 && value.startsWith("[") && value.endsWith("]")) {
            return value.substring(1, value.length() - 1);
        }
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1).replace("\"\"", "\"");
        }
        return value;
    }
}
