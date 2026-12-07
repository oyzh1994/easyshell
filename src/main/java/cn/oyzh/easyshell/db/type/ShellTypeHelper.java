package cn.oyzh.easyshell.db.type;

import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.fx.db.DBDialect;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 类型工具类
 * <p>
 * 类型设计以“定义”的方式编辑，这里提供与方言无关的语句判定与名称解析。
 * 兼容 CREATE TYPE / CREATE TYPE BODY / CREATE DOMAIN / ALTER TYPE / CREATE OR REPLACE TYPE。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellTypeHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellTypeHelper() {
    }

    /**
     * 创建/修改类型语句匹配模式
     * <p>兼容 CREATE OR REPLACE、EDITIONABLE、IF NOT EXISTS、TYPE BODY、DOMAIN
     */
    private static final Pattern CREATE_TYPE_PATTERN = Pattern.compile(
            "(?mis)^\\s*(?:CREATE|ALTER)\\s+(?:OR\\s+REPLACE\\s+)?"
                    + "(?:EDITIONABLE\\s+|NONEDITIONABLE\\s+)?"
                    + "(?:TYPE|DOMAIN|CLASS)\\s+(?:BODY\\s+)?"
                    + "(?:IF\\s+NOT\\s+EXISTS\\s+)?([^\\s(]+)");

    /**
     * 删除类型语句匹配模式
     */
    private static final Pattern DROP_TYPE_PATTERN = Pattern.compile(
            "(?is)^\\s*DROP\\s+(?:TYPE|DOMAIN|CLASS)\\s+(?:BODY\\s+)?");

    /**
     * 原地替换/修改语句匹配模式（此类语句无需先删除原类型）
     */
    private static final Pattern REPLACE_TYPE_PATTERN = Pattern.compile(
            "(?is)^\\s*(?:CREATE\\s+OR\\s+REPLACE\\s+(?:EDITIONABLE\\s+|NONEDITIONABLE\\s+)?"
                    + "(?:TYPE|DOMAIN|CLASS)\\b|ALTER\\s+(?:TYPE|DOMAIN|CLASS)\\b)");

    // 类型语句中名称的匹配模式已随补全逻辑收敛到 ShellDdlHelper#qualifySchema，待清理
    //
    //    /**
    //     * 类型语句中名称的匹配模式（前缀与名称分开捕获，便于补全模式限定）
    //     */
    //    private static final Pattern[] TYPE_NAME_PATTERNS = {
    //            Pattern.compile("(?is)^(\\s*(?:CREATE|ALTER)\\s+(?:OR\\s+REPLACE\\s+)?"
    //                    + "(?:EDITIONABLE\\s+|NONEDITIONABLE\\s+)?"
    //                    + "(?:TYPE|DOMAIN|CLASS)\\s+(?:BODY\\s+)?"
    //                    + "(?:IF\\s+NOT\\s+EXISTS\\s+)?)([^\\s(]+)"),
    //            Pattern.compile("(?is)^(\\s*DROP\\s+(?:TYPE|DOMAIN|CLASS)\\s+(?:BODY\\s+)?)([^\\s(]+)")
    //    };

    /**
     * 是否创建/修改类型语句
     *
     * @param sql SQL语句
     * @return 是否创建/修改类型语句
     */
    public static boolean isCreateTypeSql(String sql) {
        return sql != null && CREATE_TYPE_PATTERN.matcher(sql).find();
    }

    /**
     * 是否删除类型语句
     *
     * @param sql SQL语句
     * @return 是否删除类型语句
     */
    public static boolean isDropTypeSql(String sql) {
        return sql != null && DROP_TYPE_PATTERN.matcher(sql).find();
    }

    /**
     * 是否原地替换/修改语句
     *
     * @param sql SQL语句
     * @return 是否原地替换/修改语句
     */
    public static boolean isReplaceTypeSql(String sql) {
        return sql != null && REPLACE_TYPE_PATTERN.matcher(sql).find();
    }

    /**
     * 解析创建/修改类型语句中的类型名称
     *
     * @param sql SQL语句
     * @return 类型名称，未解析到返回null
     */
    public static String parseTypeName(String sql) {
        if (sql == null) {
            return null;
        }
        Matcher matcher = CREATE_TYPE_PATTERN.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String name = matcher.group(1).strip();
        // 去掉模式前缀
        int offset = name.lastIndexOf('.');
        if (offset >= 0) {
            name = name.substring(offset + 1);
        }
        // 去掉标识符的包裹符
        return name.replace("\"", "").replace("`", "")
                .replace("[", "").replace("]", "").strip();
    }

    /**
     * 移除定义末尾的语句结束符
     *
     * @param definition 定义
     * @return 定义
     */
    public static String stripTerminator(String definition) {
        return ShellIndexHelper.stripTerminator(definition);
    }

    /**
     * 将类型定义中的类型名称替换为新名称（同时处理 CREATE TYPE 与 CREATE TYPE BODY）
     *
     * @param definition 类型定义
     * @param newName    新类型名称
     * @return 替换后的定义
     */
    public static String renameDefinition(String definition, String newName) {
        return ShellIndexHelper.replaceDefinitionName(definition, CREATE_TYPE_PATTERN, newName);
    }

    /**
     * 为类型语句补全模式限定名
     * <p>
     * SQL Server 的 JDBC 连接不支持通过 {@code setSchema} 切换默认模式，未限定的
     * {@code CREATE TYPE} 会落到登录用户的默认模式（通常是 dbo）；如果设计页位于其它模式，
     * 类型就会建到别处，列表自然查不到。这里对未限定的类型语句补上目标模式。
     * <p>
     * 实现已统一收敛到 {@link ShellDdlHelper#qualifySchema}（与表/视图等对象族同一套规则），
     * 本方法保留为类型场景的语义入口。
     *
     * @param sqlList SQL 列表
     * @param schema  目标模式名称
     * @param dialect 方言
     * @return 补全模式限定后的 SQL 列表
     */
    public static List<String> qualifySchema(List<String> sqlList, String schema, DBDialect dialect) {
        // 已由 ShellDdlHelper#qualifySchema(List, String, DBDialect) 取代，待清理
        // if (CollectionUtil.isEmpty(sqlList) || StringUtil.isBlank(schema)) {
        //     return sqlList;
        // }
        // List<String> result = new ArrayList<>(sqlList.size());
        // for (String sql : sqlList) {
        //     result.add(qualifySchema(sql, schema, dialect));
        // }
        // return result;
        return ShellDdlHelper.qualifySchema(sqlList, schema, dialect);
    }

    /**
     * 为单条类型语句补全模式限定名
     *
     * @param sql     SQL 语句
     * @param schema  目标模式名称
     * @param dialect 方言
     * @return 补全模式限定后的语句；语句已带限定或不是类型语句时原样返回
     */
    public static String qualifySchema(String sql, String schema, DBDialect dialect) {
        // 已由 ShellDdlHelper#qualifySchema(String, String, DBDialect) 取代，待清理
        // if (StringUtil.isBlank(sql) || StringUtil.isBlank(schema)) {
        //     return sql;
        // }
        // for (Pattern pattern : TYPE_NAME_PATTERNS) {
        //     Matcher matcher = pattern.matcher(sql);
        //     if (!matcher.find()) {
        //         continue;
        //     }
        //     String name = matcher.group(2);
        //     if (hasQualifier(name)) {
        //         return sql;
        //     }
        //     return sql.substring(0, matcher.start(2))
        //             + DBUtil.wrap(schema, unquote(name), dialect)
        //             + sql.substring(matcher.end(2));
        // }
        // return sql;
        return ShellDdlHelper.qualifySchema(sql, schema, dialect);
    }

    // 以下标识符判定方法已由 ShellDdlHelper#qualifySchema 内部实现取代，待清理
    //
    //    /**
    //     * 判断标识符是否已带模式限定
    //     *
    //     * @param name 标识符
    //     * @return 结果
    //     */
    //    private static boolean hasQualifier(String name) {
    //        boolean bracket = false;
    //        boolean quote = false;
    //        boolean backtick = false;
    //        for (int i = 0; i < name.length(); i++) {
    //            char ch = name.charAt(i);
    //            if (ch == '[') {
    //                bracket = true;
    //            } else if (ch == ']') {
    //                bracket = false;
    //            } else if (ch == '"') {
    //                quote = !quote;
    //            } else if (ch == '`') {
    //                backtick = !backtick;
    //            } else if (ch == '.' && !bracket && !quote && !backtick) {
    //                return true;
    //            }
    //        }
    //        return false;
    //    }
    //
    //    /**
    //     * 去掉标识符的包裹符
    //     *
    //     * @param name 标识符
    //     * @return 结果
    //     */
    //    private static String unquote(String name) {
    //        if (name.length() >= 2) {
    //            char first = name.charAt(0);
    //            char last = name.charAt(name.length() - 1);
    //            if ((first == '[' && last == ']') || (first == '"' && last == '"') || (first == '`' && last == '`')) {
    //                return name.substring(1, name.length() - 1);
    //            }
    //        }
    //        return name;
    //    }
}
