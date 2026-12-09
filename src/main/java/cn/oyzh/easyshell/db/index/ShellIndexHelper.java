package cn.oyzh.easyshell.db.index;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 索引工具类
 * <p>
 * 索引设计以“定义”的方式编辑，这里提供与方言无关的语句判定与名称解析。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellIndexHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellIndexHelper() {
    }

    /**
     * 创建索引语句匹配模式
     * <p>
     * 达梦/Oracle 的 {@code DBMS_METADATA.GET_DDL('INDEX', ...)} 返回
     * {@code CREATE OR REPLACE INDEX}，必须识别该前缀，否则克隆时名称不会被替换，
     * 执行的是原索引的原地 REPLACE：既不报错也不会产生新索引。
     */
    private static final Pattern CREATE_INDEX_PATTERN = Pattern.compile(
            "(?mis)^\\s*CREATE\\s+(?:OR\\s+REPLACE\\s+)?"
                    + "(?:UNIQUE\\s+|BITMAP\\s+|CLUSTERED\\s+|NONCLUSTERED\\s+|FULLTEXT\\s+|SPATIAL\\s+|HASH\\s+)*"
                    + "INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([^\\s(]+)");

    /**
     * 删除索引语句匹配模式
     */
    private static final Pattern DROP_INDEX_PATTERN = Pattern.compile(
            "(?is)^\\s*DROP\\s+INDEX\\s+");

    /**
     * 是否创建索引语句
     *
     * @param sql SQL语句
     * @return 是否创建索引语句
     */
    public static boolean isCreateIndexSql(String sql) {
        return sql != null && CREATE_INDEX_PATTERN.matcher(sql).find();
    }

    /**
     * 是否删除索引语句
     *
     * @param sql SQL语句
     * @return 是否删除索引语句
     */
    public static boolean isDropIndexSql(String sql) {
        return sql != null && DROP_INDEX_PATTERN.matcher(sql).find();
    }

    /**
     * 修改已有索引时是否需要先删除原索引
     *
     * @param sqlList SQL列表
     * @return 是否需要在执行创建语句前删除原索引
     */
    public static boolean requiresDropBeforeCreate(Collection<String> sqlList) {
        return sqlList != null
                && sqlList.stream().anyMatch(ShellIndexHelper::isCreateIndexSql)
                && sqlList.stream().noneMatch(ShellIndexHelper::isDropIndexSql);
    }

    /**
     * 解析创建索引语句中的索引名称
     *
     * @param sql SQL语句
     * @return 索引名称，未解析到返回null
     */
    public static String parseIndexName(String sql) {
        if (sql == null) {
            return null;
        }
        Matcher matcher = CREATE_INDEX_PATTERN.matcher(sql);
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
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        String result = definition.strip();
        while (result.endsWith(";")) {
            result = result.substring(0, result.length() - 1).stripTrailing();
        }
        return result;
    }

    /**
     * 将定义中的对象名称替换为新名称，保留模式前缀与标识符包裹符
     * <p>
     * 各对象的 Helper 传入各自的创建语句模式，第 1 组需捕获对象名称。
     *
     * @param definition 定义
     * @param pattern    创建语句模式
     * @param newName    新名称
     * @return 替换后的定义
     */
    public static String replaceDefinitionName(String definition, Pattern pattern, String newName) {
        if (StringUtil.isBlank(definition) || StringUtil.isBlank(newName) || pattern == null) {
            return definition;
        }
        Matcher matcher = pattern.matcher(definition);
        StringBuilder result = new StringBuilder();
        int cursor = 0;
        while (matcher.find()) {
            result.append(definition, cursor, matcher.start(1));
            result.append(renameIdentifier(matcher.group(1), newName));
            cursor = matcher.end(1);
        }
        result.append(definition, cursor, definition.length());
        return result.toString();
    }

    /**
     * 生成重命名后的标识符，保留原有模式前缀与引号风格
     *
     * @param token 令牌
     * @param newName new名称
     */
    private static String renameIdentifier(String token, String newName) {
        if (StringUtil.isBlank(token)) {
            return newName;
        }
        int offset = token.lastIndexOf('.');
        String prefix = offset >= 0 ? token.substring(0, offset + 1) : "";
        String identifier = offset >= 0 ? token.substring(offset + 1) : token;
        String wrapped;
        if (identifier.length() >= 2 && identifier.startsWith("\"") && identifier.endsWith("\"")) {
            wrapped = "\"" + newName.replace("\"", "\"\"") + "\"";
        } else if (identifier.length() >= 2 && identifier.startsWith("`") && identifier.endsWith("`")) {
            wrapped = "`" + newName.replace("`", "``") + "`";
        } else if (identifier.length() >= 2 && identifier.startsWith("[") && identifier.endsWith("]")) {
            wrapped = "[" + newName.replace("]", "]]") + "]";
        } else {
            wrapped = newName;
        }
        return prefix + wrapped;
    }

    /**
     * 将索引定义中的索引名称替换为新名称
     *
     * @param definition 索引定义
     * @param newName    新索引名称
     * @return 替换后的定义
     */
    public static String renameDefinition(String definition, String newName) {
        return replaceDefinitionName(definition, CREATE_INDEX_PATTERN, newName);
    }

    /**
     * 按方言将定义解析为可逐条执行的SQL列表
     *
     * @param definition 定义
     * @param dialect    数据库方言
     * @return SQL列表
     */
    public static List<String> parseSqlList(String definition, DBDialect dialect) {
        return DBSqlParser.getParser(definition, dialect).parseSql().stream()
                .filter(StringUtil::isNotBlank)
                .toList();
    }
}
