package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.fx.db.DBDialect;

import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 触发器工具类
 * <p>
 * 触发器设计以“定义”的方式编辑，这里提供与方言无关的语句判定与名称解析。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellTriggerHelper {
    /**
     * 私有构造，禁止实例化
     */
    private ShellTriggerHelper() {
    }

    /**
     * 创建/修改触发器语句匹配模式
     * <p>兼容 CREATE OR REPLACE、EDITIONABLE、DEFINER、TEMP、CONSTRAINT、IF NOT EXISTS、ALTER TRIGGER
     */
    private static final Pattern CREATE_TRIGGER_PATTERN = Pattern.compile(
            "(?mis)^\\s*(?:CREATE|ALTER)\\s+(?:OR\\s+REPLACE\\s+)?"
                    + "(?:FORCE\\s+)?"
                    + "(?:EDITIONABLE\\s+|NONEDITIONABLE\\s+)?"
                    + "(?:DEFINER\\s*=\\s*\\S+\\s+)?"
                    + "(?:TEMP(?:ORARY)?\\s+)?"
                    + "(?:CONSTRAINT\\s+)?"
                    + "TRIGGER\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([^\\s(]+)");

    /**
     * 删除触发器语句匹配模式
     */
    private static final Pattern DROP_TRIGGER_PATTERN = Pattern.compile(
            "(?is)^\\s*DROP\\s+TRIGGER\\s+(?:IF\\s+EXISTS\\s+)?");

    /**
     * 原地替换/修改语句匹配模式（此类语句无需先删除原触发器）
     */
    private static final Pattern REPLACE_TRIGGER_PATTERN = Pattern.compile(
            "(?is)^\\s*(?:CREATE\\s+OR\\s+REPLACE\\s+(?:EDITIONABLE\\s+|NONEDITIONABLE\\s+)?"
                    + "(?:DEFINER\\s*=\\s*\\S+\\s+)?TRIGGER\\b|ALTER\\s+TRIGGER\\b)");

    /**
     * 是否创建/修改触发器语句
     *
     * @param sql SQL语句
     * @return 是否创建/修改触发器语句
     */
    public static boolean isCreateTriggerSql(String sql) {
        return sql != null && CREATE_TRIGGER_PATTERN.matcher(sql).find();
    }

    /**
     * 是否删除触发器语句
     *
     * @param sql SQL语句
     * @return 是否删除触发器语句
     */
    public static boolean isDropTriggerSql(String sql) {
        return sql != null && DROP_TRIGGER_PATTERN.matcher(sql).find();
    }

    /**
     * 是否原地替换/修改触发器语句
     *
     * @param sql SQL语句
     * @return 是否原地替换/修改触发器语句
     */
    public static boolean isReplaceTriggerSql(String sql) {
        return sql != null && REPLACE_TRIGGER_PATTERN.matcher(sql).find();
    }

    /**
     * 修改已有触发器时是否需要先删除原触发器
     *
     * @param sqlList SQL列表
     * @return 是否需要在执行创建语句前删除原触发器
     */
    public static boolean requiresDropBeforeCreate(Collection<String> sqlList) {
        return sqlList != null
                && sqlList.stream().anyMatch(ShellTriggerHelper::isCreateTriggerSql)
                && sqlList.stream().noneMatch(ShellTriggerHelper::isDropTriggerSql)
                && sqlList.stream().noneMatch(ShellTriggerHelper::isReplaceTriggerSql);
    }

    /**
     * 是否为 CREATE 语句（区别于 ALTER）
     *
     * @param sql SQL语句
     * @return 是否为 CREATE 语句
     */
    private static boolean isCreateStatement(String sql) {
        return sql != null && sql.stripLeading().toUpperCase().startsWith("CREATE");
    }

    /**
     * 修改已有触发器并提交创建语句时，是否需要先删除原触发器
     * <p>
     * {@link #requiresDropBeforeCreate(Collection)} 只按语句形式判断：{@code CREATE OR REPLACE} 属于原地替换，
     * 无需先删。但「原地替换」的前提是名称不变——达梦等方言的 GET_DDL 返回
     * {@code CREATE OR REPLACE TRIGGER "name"}，用户在设计页把名称改掉后，该语句会新建一个触发器，
     * 原触发器仍然保留。传入原名称后，只要提交语句中的名称变了，就必须先删除原触发器，
     * 否则改名会多出一个触发器。
     *
     * @param sqlList     SQL列表
     * @param originName 原触发器名称
     * @return 是否需要在执行创建语句前删除原触发器
     */
    public static boolean requiresDropBeforeCreate(Collection<String> sqlList, String originName) {
        if (!requiresDropBeforeCreate(sqlList)) {
            // 显式 DROP 已由调用方写出，或没有可新建的语句，不再额外删除
            if (sqlList == null || sqlList.stream().anyMatch(ShellTriggerHelper::isDropTriggerSql)) {
                return false;
            }
            if (StringUtil.isBlank(originName)) {
                return false;
            }
            // CREATE REPLACE 改名属于「新建 + 删除原对象」，必须先删；
            // ALTER TRIGGER 不支持先删后改（改的是已存在触发器），不走此分支
            for (String sql : sqlList) {
                if (isCreateStatement(sql)) {
                    String name = parseTriggerName(sql);
                    if (StringUtil.isNotBlank(name) && !StringUtil.equalsIgnoreCase(name, originName)) {
                        return true;
                    }
                }
            }
            return false;
        }
        return true;
    }

    /**
     * 解析创建/修改触发器语句中的触发器名称
     *
     * @param sql SQL语句
     * @return 触发器名称，未解析到返回null
     */
    public static String parseTriggerName(String sql) {
        if (sql == null) {
            return null;
        }
        Matcher matcher = CREATE_TRIGGER_PATTERN.matcher(sql);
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
     * 为 PL/SQL 触发器补回结尾分号。
     * <p>
     * Oracle/达梦的触发器体是 PL/SQL 块，{@code END} 后的分号属于语法本身；
     * 目录回读时 {@link #stripTerminator(String)} 会把它去掉，直接拿去克隆/改名
     * 会编译成无效触发器（ORA-04098）。其他方言的触发器是单条 SQL，不能补分号。
     *
     * @param definition 触发器定义
     * @param dialect    方言
     * @return 可直接执行的定义
     */
    public static String ensureTerminator(String definition, DBDialect dialect) {
        if (StringUtil.isBlank(definition)
                || dialect != DBDialect.ORACLE && dialect != DBDialect.DAMENG) {
            return definition;
        }
        String stripped = definition.strip();
        if (stripped.endsWith(";")) {
            return definition;
        }
        return stripped.matches("(?is).*\\bEND\\s*") ? stripped + ";" : definition;
    }

    /**
     * 将触发器定义中的触发器名称替换为新名称
     *
     * @param definition   触发器定义
     * @param newName      新触发器名称
     * @return 替换后的定义
     */
    public static String renameDefinition(String definition, String newName) {
        return ShellIndexHelper.replaceDefinitionName(definition, CREATE_TRIGGER_PATTERN, newName);
    }
}
