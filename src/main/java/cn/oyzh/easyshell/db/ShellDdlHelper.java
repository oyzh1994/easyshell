package cn.oyzh.easyshell.db;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBException;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 建对象语句文本助手
 * <p>
 * 克隆、改名等场景需要把建对象语句中的对象名称替换为新名称。数据字典
 * （Oracle/达梦的 {@code DBMS_METADATA}、{@code ALL_SOURCE}）输出的语句在
 * 不同版本之间空格数量、限定前缀、修饰关键字都会变化，按固定文本替换会静默失效，
 * 因此统一用正则定位对象关键字之后的标识符。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellDdlHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDdlHelper() {
    }

    // 安全重建原语已下沉到 fx-db 的 DBClient（DdlAction / rebuildCreateFirst / rebuildDropFirst），
    // 供所有方言客户端统一继承；对象级入口见 DBClient.rebuildIndex/rebuildTrigger/rebuildType。
    // 原实现整段注释保留待清理：
    //    @FunctionalInterface
    //    public interface DdlAction { void run() throws Exception; }
    //    public static void rebuildCreateFirst(String objectDesc, DdlAction createNew,
    //                                          DdlAction dropOld, DdlAction dropNewCompensation) { ... }
    //    public static void rebuildDropFirst(String objectDesc, DdlAction dropOld,
    //                                        DdlAction createNew, DdlAction restoreOld) { ... }

    /**
     * 按「先删后建」语义重建索引。
     * <p>
     * DB2 / Oracle / 达梦禁止同一列组合上存在两个索引，因此改名时不能用默认的
     * 「先建新后删旧」顺序；必须先删除旧索引，再按新定义创建，失败时恢复旧定义。
     *
     * @param client        数据库客户端
     * @param index         原索引
     * @param newDefinition 新定义（索引名已替换为目标名称）
     */
    public static void rebuildIndexDropFirst(DBClient client, DBIndex index, String newDefinition) {
        List<String> sqlList = client.parseDdlList(newDefinition);
        if (sqlList.isEmpty()) {
            throw new DBException("Index definition not found: " + index.getName());
        }
        String desc = "Rebuild index " + index.getName();
        String oldDefinition = client.selectIndexDefinition(index);
        client.rebuildDropFirst(desc,
                () -> client.dropIndex(index),
                () -> client.executeIndexSql(index.getDbName(), index.getSchema(), sqlList),
                oldDefinition == null ? null
                        : () -> client.executeIndexSql(index.getDbName(), index.getSchema(),
                                client.parseDdlList(oldDefinition)));
    }

    /**
     * 建对象语句中对象名称的匹配模式
     * <p>
     * 兼容 {@code CREATE OR REPLACE FORCE EDITIONABLE VIEW ...}、
     * {@code CREATE OR ALTER VIEW ...}（SQL Server 重命名后模块文本仍保留旧名称）、
     * {@code CREATE GLOBAL TEMPORARY TABLE ...} 等修饰前缀，以及多个空格。
     */
    private static final Pattern CREATE_OBJECT_NAME_PATTERN = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:OR\\s+(?:REPLACE|ALTER)\\s+)?"
                    + "(?:(?:GLOBAL|LOCAL|TEMPORARY|TEMP|UNLOGGED|EDITIONABLE|NONEDITIONABLE|FORCE|NO\\s+FORCE|UNIQUE|BITMAP)\\s+)*"
                    + "(?:TABLE|VIEW|SEQUENCE|FUNCTION|PROCEDURE|TRIGGER|TYPE|CLASS|SYNONYM)\\s+([^\\s(]+)");

    /**
     * 替换建对象语句中的对象名称
     *
     * @param definition 建对象语句
     * @param schema     模式名称，用于生成限定名
     * @param newName    新对象名称
     * @param dialect    方言
     * @return 替换后的语句，定位不到对象名称时原样返回
     */
    public static String renameCreateDefinition(String definition, String schema, String newName, DBDialect dialect) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(newName)) {
            return definition;
        }
        Matcher matcher = CREATE_OBJECT_NAME_PATTERN.matcher(definition);
        if (!matcher.find()) {
            return definition;
        }
        return definition.substring(0, matcher.start(1))
                + DBUtil.wrap(schema, newName, dialect)
                + definition.substring(matcher.end(1));
    }

    /**
     * 可补模式限定的对象语句匹配模式（前缀与名称分开捕获）
     * <p>
     * 兼容 {@code CREATE OR REPLACE/ALTER}、{@code IF NOT EXISTS}、{@code TYPE BODY}、
     * {@code GLOBAL TEMPORARY}、{@code MATERIALIZED}、{@code UNLOGGED} 等修饰关键字。
     * 刻意<b>不含</b> {@code INDEX}：索引归属由 {@code ON 表} 决定，给索引名补模式反而会改语义；
     * 也不含 {@code DATABASE/SCHEMA/USER/LOGIN/ROLE} 等非模式对象。
     */
    private static final Pattern QUALIFY_OBJECT_PATTERN = Pattern.compile(
            "(?is)^(\\s*(?:CREATE|ALTER|DROP)\\s+"
                    + "(?:OR\\s+(?:REPLACE|ALTER)\\s+)?"
                    + "(?:(?:GLOBAL|LOCAL|TEMPORARY|TEMP|UNLOGGED|MATERIALIZED|EDITIONABLE|NONEDITIONABLE"
                    + "|FORCE|NO\\s+FORCE|UNIQUE|BITMAP)\\s+)*"
                    + "(?:TABLE|VIEW|SEQUENCE|TRIGGER|FUNCTION|PROCEDURE|TYPE|DOMAIN|CLASS|SYNONYM)\\s+"
                    + "(?:BODY\\s+)?"
                    + "(?:IF\\s+(?:NOT\\s+)?EXISTS\\s+)?)"
                    + "([^\\s(;]+)");

    /**
     * DML 写目标表匹配模式（前缀与表名分开捕获）
     * <p>
     * 只处理写目标，不处理 {@code SELECT} 的 {@code FROM/JOIN}
     * （后者需要 SQL 语法树，纯文本改写会误伤临时表、三段名与表减值）。
     */
    private static final Pattern QUALIFY_TARGET_PATTERN = Pattern.compile(
            "(?is)^(\\s*(?:INSERT\\s+INTO|DELETE\\s+FROM|TRUNCATE\\s+TABLE|MERGE(?:\\s+INTO)?"
                    + "|UPDATE(?!\\s+(?:STATISTICS|TEXT)))\\s+)([^\\s(;]+)");

    /**
     * 通用表表达式前缀匹配模式
     */
    private static final Pattern CTE_PREFIX_PATTERN = Pattern.compile("(?is)^\\s*WITH\\b");

    /**
     * 模式补全时依次尝试的匹配模式
     */
    private static final Pattern[] QUALIFY_PATTERNS = {QUALIFY_OBJECT_PATTERN, QUALIFY_TARGET_PATTERN};

    /**
     * 为单条语句补全模式限定名
     * <p>
     * 适用于 SQL Server 这类「JDBC 不支持切换会话默认模式」的方言：模式是显式入参时，
     * 只要让每条语句自带 {@code [模式].} 前缀，就能保证对象落在目标模式而不依赖会话状态。
     * 已带限定、临时表（{@code #}/{@code ##}）、表变量（{@code @}）以及非模式对象语句原样返回。
     *
     * @param sql     SQL 语句
     * @param schema  目标模式名称
     * @param dialect 方言
     * @return 补全模式限定后的语句；无需补全时原样返回
     */
    public static String qualifySchema(String sql, String schema, DBDialect dialect) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema)) {
            return sql;
        }
        // 通用表表达式以 WITH 开头时，后续 DML 的目标可能是 CTE 名称，补模式会直接破坏语句
        boolean cte = CTE_PREFIX_PATTERN.matcher(sql).find();
        for (Pattern pattern : QUALIFY_PATTERNS) {
            if (pattern == QUALIFY_TARGET_PATTERN && cte) {
                continue;
            }
            Matcher matcher = pattern.matcher(sql);
            if (!matcher.find()) {
                continue;
            }
            String name = matcher.group(2);
            if (isTemporaryName(name) || hasQualifier(name)) {
                return sql;
            }
            // DML 目标是函数调用（OPENROWSET、表值函数等）时不能补模式
            if (pattern == QUALIFY_TARGET_PATTERN
                    && matcher.end(2) < sql.length() && sql.charAt(matcher.end(2)) == '(') {
                return sql;
            }
            return sql.substring(0, matcher.start(2))
                    + DBUtil.wrap(schema, unquote(name), dialect)
                    + sql.substring(matcher.end(2));
        }
        return sql;
    }

    /**
     * 为多条语句批量补全模式限定名
     *
     * @param sqlList SQL 语句列表
     * @param schema  目标模式名称
     * @param dialect 方言
     * @return 补全模式限定后的语句列表
     */
    public static List<String> qualifySchema(List<String> sqlList, String schema, DBDialect dialect) {
        if (CollectionUtil.isEmpty(sqlList) || StringUtil.isBlank(schema)) {
            return sqlList;
        }
        List<String> result = new ArrayList<>(sqlList.size());
        for (String sql : sqlList) {
            result.add(qualifySchema(sql, schema, dialect));
        }
        return result;
    }

    /**
     * 判断语句是否以通用表表达式开头
     *
     * @param sql SQL 语句
     * @return 结果
     */
    public static boolean isCteSql(String sql) {
        return sql != null && CTE_PREFIX_PATTERN.matcher(sql).find();
    }

    /**
     * DDL 语句起始关键字
     * <p>
     * 用于识别会改变库表对象的语句，以便在查询页执行后刷新补全索引。
     */
    private static final Pattern DDL_STATEMENT_PATTERN = Pattern.compile(
            "(?is)^\\s*(?:CREATE|ALTER|DROP|TRUNCATE|RENAME|COMMENT|GRANT|REVOKE)\\b");

    /**
     * SQL 行注释与块注释
     */
    private static final Pattern SQL_COMMENT_PATTERN = Pattern.compile("(?s)--[^\\r\\n]*|/\\*.*?\\*/");

    /**
     * 判断 SQL 是否包含会改变库表对象的 DDL 语句
     * <p>
     * 先剔除注释再按分号切分，任一条语句以 DDL 关键字开头即视为 DDL；
     * 查询页据此在 SQL 执行成功后刷新补全索引。
     *
     * @param sql SQL 语句（可包含多条）
     * @return 包含 DDL 时返回 true
     */
    public static boolean isDdl(String sql) {
        if (StringUtil.isBlank(sql)) {
            return false;
        }
        String clean = SQL_COMMENT_PATTERN.matcher(sql).replaceAll(" ");
        for (String statement : clean.split(";")) {
            if (DDL_STATEMENT_PATTERN.matcher(statement).find()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断标识符是否已带模式限定
     *
     * @param name 标识符
     * @return 结果
     */
    private static boolean hasQualifier(String name) {
        boolean bracket = false;
        boolean quote = false;
        boolean backtick = false;
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            if (ch == '[') {
                bracket = true;
            } else if (ch == ']') {
                bracket = false;
            } else if (ch == '"') {
                quote = !quote;
            } else if (ch == '`') {
                backtick = !backtick;
            } else if (ch == '.' && !bracket && !quote && !backtick) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断是否为临时对象名称（临时表、表变量），此类名称不能补模式
     *
     * @param name 标识符
     * @return 结果
     */
    private static boolean isTemporaryName(String name) {
        return name.startsWith("#") || name.startsWith("@");
    }

    /**
     * 去掉标识符的包裹符（方括号、双引号、反引号）
     *
     * @param name 标识符
     * @return 结果
     */
    private static String unquote(String name) {
        if (name.length() >= 2) {
            char first = name.charAt(0);
            char last = name.charAt(name.length() - 1);
            if ((first == '[' && last == ']') || (first == '"' && last == '"') || (first == '`' && last == '`')) {
                return name.substring(1, name.length() - 1);
            }
        }
        return name;
    }

    /**
     * 替换语句中所有对指定对象的限定引用
     * <p>
     * 用于表克隆这类需要同步改写自引用（如外键、检查约束）的场景。
     *
     * @param definition 语句
     * @param schema     模式名称
     * @param oldName    原对象名称
     * @param newName    新对象名称
     * @param dialect 参数
     * @return 替换后的语句
     */
    public static String renameQualifiedReferences(String definition, String schema, String oldName,
                                                   String newName, DBDialect dialect) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(schema)
                || StringUtil.isBlank(oldName) || StringUtil.isBlank(newName)) {
            return definition;
        }
        String result = definition.replace(
                DBUtil.wrap(schema, oldName, dialect),
                DBUtil.wrap(schema, newName, dialect));
        // 未加引号的写法（如 schema.table）一并处理
        String pattern = "(?i)(?<![\\p{L}\\p{N}_$\"])(" + Pattern.quote(schema)
                + "\\s*\\.\\s*" + Pattern.quote(oldName) + ")(?![\\p{L}\\p{N}_$])";
        return result.replaceAll(pattern, Matcher.quoteReplacement(DBUtil.wrap(schema, newName, dialect)));
    }

    /**
     * 建表语句中的命名约束匹配模式（前缀与名称分开捕获）
     * <p>
     * 达梦/Oracle 的 {@code DBMS_METADATA.GET_DDL('TABLE')} 会把 CHECK 等约束
     * 连同原始名字内嵌在建表语句里。约束名在 schema 内唯一，克隆表只替换表名时，
     * 内嵌约束会撞上源表同名约束而报「数据库对象已存在」。这里按
     * {@code CONSTRAINT 名称} 定位，兼容带引号和不带引号两种写法。
     */
    private static final Pattern TABLE_CONSTRAINT_PATTERN = Pattern.compile(
            "(\\bCONSTRAINT\\s+)(\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)",
            Pattern.CASE_INSENSITIVE);

    /**
     * 为对象生成克隆名称：原名 + 克隆后缀。
     *
     * @param name       原对象名称
     * @param cloneSuffix 克隆后缀（全库统一，保证建表语句与对象列表改名一致）
     * @return 克隆名称
     */
    public static String cloneObjectName(String name, String cloneSuffix) {
        if (StringUtil.isBlank(name)) {
            return cloneSuffix;
        }
        return name + cloneSuffix;
    }

    /**
     * 重命名建表语句中已命名的约束，避免克隆表复用源表的约束名。
     * <p>
     * 后缀由调用方生成并传给本方法，保证建表语句里改过的约束名与随后
     * {@code alertTable} 里对象列表的约束名完全一致，从而可被
     * {@link #filterConstraintsAlreadyInTableSql} 正确过滤。
     *
     * @param definition  建表语句
     * @param cloneSuffix 克隆后缀
     * @param dialect     方言
     * @return 重命名约束后的建表语句
     */
    public static String renameTableConstraints(String definition, String cloneSuffix, DBDialect dialect) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(cloneSuffix)) {
            return definition;
        }
        Matcher matcher = TABLE_CONSTRAINT_PATTERN.matcher(definition);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String oldName = matcher.group(2);
            String unwrappedName = oldName.startsWith("\"") && oldName.endsWith("\"")
                    ? oldName.substring(1, oldName.length() - 1)
                    : oldName;
            String replacement = matcher.group(1)
                    + DBUtil.wrap(cloneObjectName(unwrappedName, cloneSuffix), dialect);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /**
     * 过滤建表语句中已经包含的检查/外键约束。
     * <p>
     * 建表语句已内嵌的约束不能再通过 {@code ALTER TABLE ... ADD CONSTRAINT} 添加一遍，
     * 否则 Name 相同的约束会报重复。按对象当前名称匹配，调用方需保证对象列表
     * 与建表语句使用同一克隆后缀改过名。
     *
     * @param constraints 约束对象列表
     * @param tableSql    建表语句
     * @param <T>         约束类型
     * @return 仍需通过 ALTER 创建的约束列表
     */
    public static <T extends DBName> List<T> filterConstraintsAlreadyInTableSql(
            List<T> constraints, String tableSql) {
        if (CollectionUtil.isEmpty(constraints)) {
            return List.of();
        }
        if (StringUtil.isBlank(tableSql)) {
            return constraints;
        }
        List<T> result = new ArrayList<>();
        for (T constraint : constraints) {
            String constraintName = constraint.getName();
            if (StringUtil.isBlank(constraintName)) {
                result.add(constraint);
                continue;
            }
            Pattern pattern = Pattern.compile(
                    "\\bCONSTRAINT\\s+(?:\"" + Pattern.quote(constraintName) + "\"|"
                            + Pattern.quote(constraintName) + "\\b)",
                    Pattern.CASE_INSENSITIVE);
            if (!pattern.matcher(tableSql).find()) {
                result.add(constraint);
            }
        }
        return result;
    }
}
