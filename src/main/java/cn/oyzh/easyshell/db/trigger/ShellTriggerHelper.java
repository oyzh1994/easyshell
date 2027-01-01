package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.dameng.ShellDamengHelper;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.firebird.object.FirebirdTrigger;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.oracle.ShellOracleHelper;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlHelper;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussHelper;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTrigger;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTrigger;
import cn.oyzh.easyshell.kingbase.ShellKingbaseHelper;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBHelper;
import cn.oyzh.easyshell.kingbase.object.KingbaseTrigger;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTrigger;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Collection;
import java.util.Locale;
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
            "(?mis)^\\s*(?:CREATE|ALTER)\\s+(?:OR\\s+(?:REPLACE|ALTER)\\s+)?"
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

    /**
     * 触发器定义（名称/策略/定义）是否发生变更。
     * <p>
     * 启用/禁用状态单独处理，不能把「仅切换启用状态」误判为需要删除重建触发器。
     *
     * @param trigger 触发器
     * @return 是否发生定义级变更
     */
    public static boolean isDefinitionChanged(DBTrigger trigger) {
        return DBObjectList.isChanged(trigger) && trigger.isChangedDefinition();
    }

    /**
     * 触发器是否需要先删除旧对象（删除或定义级变更）。
     *
     * @param trigger 触发器
     * @return 是否需要删除
     */
    public static boolean isDropRequired(DBTrigger trigger) {
        return DBObjectList.isDeleted(trigger) || isDefinitionChanged(trigger);
    }

    /**
     * 触发器是否需要创建（新增或定义级变更）。
     *
     * @param trigger 触发器
     * @return 是否需要创建
     */
    public static boolean isCreateRequired(DBTrigger trigger) {
        return DBObjectList.isCreated(trigger) || isDefinitionChanged(trigger);
    }

    /**
     * 是否需要生成启用/禁用 SQL。
     * <p>
     * 支持原生启用/禁用的方言在新建/重建触发器后按当前状态显式恢复禁用；
     * 不支持的原生状态变更场景由 {@link #enabledSql} 返回 null 自动忽略。
     *
     * @param trigger 触发器
     * @return 是否需要生成
     */
    public static boolean shouldApplyEnabledSql(DBTrigger trigger) {
        if (trigger == null || DBObjectList.isDeleted(trigger) || !(trigger instanceof ShellDBTrigger shell)) {
            return false;
        }
        if (shell.isEnabledChanged()) {
            return true;
        }
        // 重建触发器后数据库默认启用，原本禁用的触发器需要显式再次禁用
        return isCreateRequired(trigger) && !shell.isEnabled();
    }

    /**
     * 获取触发器当前启用状态。
     * <p>
     * 非 Shell 触发器模型（如数据搬运探针）没有启用状态，按数据库默认启用处理。
     *
     * @param trigger 触发器
     * @return 是否启用
     */
    public static boolean isEnabled(DBTrigger trigger) {
        return !(trigger instanceof ShellDBTrigger shell) || shell.isEnabled();
    }

    /**
     * 完整触发器定义中 FOR EACH ROW 之后的主体匹配模式
     */
    private static final Pattern FOR_EACH_ROW_PATTERN = Pattern.compile(
            "(?is)\\bFOR\\s+EACH\\s+ROW\\b\\s*(.*)$");

    /**
     * OceanBase {@code INFORMATION_SCHEMA.TRIGGERS.ACTION_STATEMENT} 异常返回完整触发器头时的前缀。
     * <p>OceanBase MySQL 模式部分版本不按 MySQL 语义只返回触发器体，而是返回去掉
     * {@code CREATE} 的 {@code TRIGGER ... FOR EACH ROW ...}，直接拼 DDL 会形成嵌套头部。</p>
     */
    private static final Pattern ACTION_HEADER_PATTERN = Pattern.compile(
            "(?is)^\\s*(?:CREATE\\s+(?:DEFINER\\s*=\\s*\\S+\\s+)?)?TRIGGER\\s+");

    /**
     * 完整触发器定义中 AS 之后的主体匹配模式
     */
    private static final Pattern CREATE_TRIGGER_AS_PATTERN = Pattern.compile(
            "(?is)^\\s*CREATE(?:\\s+OR\\s+ALTER)?\\s+TRIGGER\\b.*?\\bAS\\b\\s*(.*)$");

    /**
     * 函数定义匹配模式
     */
    private static final Pattern CREATE_FUNCTION_PATTERN = Pattern.compile(
            "(?is)\\bCREATE\\s+(?:OR\\s+REPLACE\\s+)?FUNCTION\\b");

    /**
     * 生成触发器完整定义用于界面展示。
     * <p>
     * 未改动的已加载触发器优先使用数据库回读的完整创建语句；名称、策略、定义或所属表变化后
     * 按当前字段重新拼接，保证展示内容与实际保存内容一致。
     *
     * @param trigger 触发器
     * @return 完整触发器定义
     */
    public static String fullDefinition(DBTrigger trigger) {
        if (trigger == null) {
            return "";
        }
        boolean unmodified = !trigger.isNameChanged()
                && !trigger.isPolicyChanged()
                && !trigger.isDefinitionChanged()
                && !trigger.isTableNameChanged();
        if (unmodified) {
            if (trigger.getDialect() == DBDialect.POSTGRESQL) {
                // PostgreSQL 回读的建触发器语句不含函数体；函数定义（pg_get_functiondef）包含真实函数名，
                // 需原样保留函数定义再拼接触发器定义，避免外部自定义函数名被误拼为「表_触发器_fn」
                if (trigger instanceof PostgresqlTrigger postgresql
                        && StringUtil.isNotBlank(postgresql.getFunctionDefinition())
                        && StringUtil.isNotBlank(trigger.getCreateDefinition())) {
                    return joinSqlDefinitions(postgresql.getFunctionDefinition(), trigger.getCreateDefinition());
                }
            } else if (trigger.getDialect() == DBDialect.OPENGAUSS) {
                if (trigger instanceof OpenGaussTrigger opengauss
                        && StringUtil.isNotBlank(opengauss.getFunctionDefinition())
                        && StringUtil.isNotBlank(trigger.getCreateDefinition())) {
                    return joinSqlDefinitions(opengauss.getFunctionDefinition(), trigger.getCreateDefinition());
                }
            } else if (trigger.getDialect() == DBDialect.KINGBASE) {
                if (trigger instanceof KingbaseTrigger kingbase
                        && StringUtil.isNotBlank(kingbase.getFunctionDefinition())
                        && StringUtil.isNotBlank(trigger.getCreateDefinition())) {
                    return joinSqlDefinitions(kingbase.getFunctionDefinition(), trigger.getCreateDefinition());
                }
            } else if (trigger.getDialect() == DBDialect.COCKROACHDB) {
                if (trigger instanceof CockroachDBTrigger cockroachDB
                        && StringUtil.isNotBlank(cockroachDB.getFunctionDefinition())
                        && StringUtil.isNotBlank(trigger.getCreateDefinition())) {
                    return joinSqlDefinitions(cockroachDB.getFunctionDefinition(), trigger.getCreateDefinition());
                }
            } else if (StringUtil.isNotBlank(trigger.getCreateDefinition())) {
                return trigger.getCreateDefinition();
            }
        }
        return composeFullDefinition(trigger);
    }

    /**
     * 拼接多条完整 SQL 定义，统一规范结尾分号
     *
     * @param definitions 完整 SQL 定义
     * @return 拼接后的完整定义
     */
    private static String joinSqlDefinitions(String... definitions) {
        StringBuilder builder = new StringBuilder();
        for (String definition : definitions) {
            if (StringUtil.isBlank(definition)) {
                continue;
            }
            String value = definition.strip();
            while (value.endsWith(";")) {
                value = value.substring(0, value.length() - 1).stripTrailing();
            }
            if (value.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(value).append(';');
        }
        return builder.toString();
    }

    /**
     * 按当前字段拼接完整触发器定义。
     *
     * @param trigger 触发器
     * @return 完整触发器定义，无法拼接时返回空字符串
     */
    private static String composeFullDefinition(DBTrigger trigger) {
        String definition = trigger.getDefinition();
        if (StringUtil.isBlank(definition)) {
            return "";
        }
        DBDialect dialect = trigger.getDialect();
        String schema = trigger.getSchema();
        String name = trigger.getName();
        String tableName = trigger.getTableName();
        String policy = StringUtil.blankToDefault(trigger.getPolicy(), "AFTER INSERT").trim();
        return switch (dialect) {
            case ORACLE -> "CREATE OR REPLACE TRIGGER "
                    + DBUtil.wrap(schema, name, dialect) + " " + policy
                    + " ON " + DBUtil.wrap(schema, tableName, dialect)
                    + " FOR EACH ROW\n" + ShellOracleHelper.normalizeTriggerBody(definition);
            case DAMENG -> {
                String body = ShellDamengHelper.normalizeTriggerBody(definition).trim();
                if (!body.isEmpty() && !body.endsWith(";")) {
                    body += ";";
                }
                yield "CREATE OR REPLACE TRIGGER " + DBUtil.wrap(name, dialect)
                        + " " + policy + " ON " + DBUtil.wrap(tableName, dialect)
                        + " FOR EACH ROW\nBEGIN\n" + body + "\nEND;";
            }
            case MYSQL, MARIADB, GREATSQL, OCEANBASE, POLARDBX, DOLT -> {
                String body = definition.strip();
                if (!body.endsWith(";")) {
                    body += ";";
                }
                yield "CREATE TRIGGER " + DBUtil.wrap(name, dialect)
                        + " " + policy + " ON " + DBUtil.wrap(tableName, dialect)
                        + " FOR EACH ROW\n" + body;
            }
            case POSTGRESQL -> {
                String functionName = tableName + "_" + name + "_fn";
                String functionFullName = DBUtil.wrap(schema, functionName, dialect);
                String body = ShellPostgresqlHelper.normalizeTriggerBody(definition, trigger.getPolicy());
                if (body == null) {
                    yield "";
                }
                String[] policyParts = policyParts(policy, "AFTER");
                yield "CREATE OR REPLACE FUNCTION " + functionFullName
                        + "() RETURNS trigger LANGUAGE plpgsql AS $$\n" + body
                        + "\n$$;\nCREATE TRIGGER " + DBUtil.wrap(name, dialect)
                        + " " + policyParts[0] + " " + policyParts[1]
                        + " ON " + DBUtil.wrap(schema, tableName, dialect)
                        + " FOR EACH ROW EXECUTE FUNCTION " + functionFullName + "();";
            }
            case OPENGAUSS -> {
                String functionName = tableName + "_" + name + "_fn";
                String functionFullName = DBUtil.wrap(schema, functionName, dialect);
                String body = ShellOpenGaussHelper.normalizeTriggerBody(definition, trigger.getPolicy());
                if (body == null) {
                    yield "";
                }
                String[] policyParts = policyParts(policy, "AFTER");
                yield "CREATE OR REPLACE FUNCTION " + functionFullName
                        + "() RETURNS trigger LANGUAGE plpgsql AS $$\n" + body
                        + "\n$$;\nCREATE TRIGGER " + DBUtil.wrap(name, dialect)
                        + " " + policyParts[0] + " " + policyParts[1]
                        + " ON " + DBUtil.wrap(schema, tableName, dialect)
                        + " FOR EACH ROW EXECUTE FUNCTION " + functionFullName + "();";
            }
            case COCKROACHDB -> {
                // CockroachDB 不支持触发器，保留语法拼装以兼容历史对象展示
                String functionName = tableName + "_" + name + "_fn";
                String functionFullName = DBUtil.wrap(schema, functionName, dialect);
                String body = ShellCockroachDBHelper.normalizeTriggerBody(definition, trigger.getPolicy());
                if (body == null) {
                    yield "";
                }
                String[] policyParts = policyParts(policy, "AFTER");
                yield "CREATE OR REPLACE FUNCTION " + functionFullName
                        + "() RETURNS trigger LANGUAGE plpgsql AS $$\n" + body
                        + "\n$$;\nCREATE TRIGGER " + DBUtil.wrap(name, dialect)
                        + " " + policyParts[0] + " " + policyParts[1]
                        + " ON " + DBUtil.wrap(schema, tableName, dialect)
                        + " FOR EACH ROW EXECUTE FUNCTION " + functionFullName + "();";
            }
            case KINGBASE -> {
                String functionName = tableName + "_" + name + "_fn";
                String functionFullName = DBUtil.wrap(schema, functionName, dialect);
                String body = ShellKingbaseHelper.normalizeTriggerBody(definition, trigger.getPolicy());
                if (body == null) {
                    yield "";
                }
                String[] policyParts = policyParts(policy, "AFTER");
                yield "CREATE OR REPLACE FUNCTION " + functionFullName
                        + "() RETURNS trigger LANGUAGE plpgsql AS $$\n" + body
                        + "\n$$;\nCREATE TRIGGER " + DBUtil.wrap(name, dialect)
                        + " " + policyParts[0] + " " + policyParts[1]
                        + " ON " + DBUtil.wrap(schema, tableName, dialect)
                        + " FOR EACH ROW EXECUTE FUNCTION " + functionFullName + "();";
            }
            case SQLSERVER -> {
                String body = ShellSqlServerHelper.normalizeTriggerBody(definition, trigger.getPolicy());
                if (body == null) {
                    yield "";
                }
                String[] policyParts = policyParts(policy, "AFTER");
                yield "CREATE OR ALTER TRIGGER " + DBUtil.wrap(schema, name, dialect)
                        + " ON " + DBUtil.wrap(schema, tableName, dialect)
                        + " " + policyParts[0] + " " + policyParts[1]
                        + " AS\n" + body;
            }
            case IRIS -> {
                String innerBody = ShellIrisHelper.triggerSqlBodyFromMetadata(definition);
                if (StringUtil.isBlank(innerBody)) {
                    yield "";
                }
                yield ShellIrisHelper.buildTriggerCreateSql(schema, name, tableName,
                        ShellIrisHelper.triggerTiming(trigger), ShellIrisHelper.triggerEvents(trigger), innerBody);
            }
            case DB2 -> ShellDb2Helper.buildTriggerDdl(schema, name, policy, tableName, definition);
            case FIREBIRD -> {
                boolean enabled = trigger instanceof FirebirdTrigger firebirdTrigger && firebirdTrigger.isEnabled();
                String body = ShellFirebirdHelper.triggerBody(definition);
                if (StringUtil.isBlank(body)) {
                    yield "";
                }
                yield "CREATE OR ALTER TRIGGER " + DBUtil.wrap(name, dialect)
                        + " FOR " + DBUtil.wrap(tableName, dialect)
                        + (enabled ? " ACTIVE " : " INACTIVE ")
                        + policy + " POSITION 0 AS " + body;
            }
            case DUCKDB -> {
                String ddl = DuckdbDdlUtil.triggerDefinition(trigger, schema, tableName);
                yield ddl == null ? "" : ddl;
            }
            case H2 -> trigger instanceof H2Trigger h2 ? h2.toCreateSql(tableName) : "";
            case HSQLDB -> trigger instanceof HsqldbTrigger hsqldb ? hsqldb.toCreateSql(tableName) : "";
            case DERBY -> trigger instanceof DerbyTrigger derby ? derby.toCreateSql(tableName) : "";
            case SQLITE -> trigger instanceof SQLiteTrigger sqlite ? sqlite.toCreateSql(tableName) : "";
            default -> "";
        };
    }

    /**
     * 解析触发器策略为触发时机与触发事件
     *
     * @param policy        触发器策略
     * @param defaultTiming 默认触发时机
     * @return 索引0为触发时机，索引1为触发事件
     */
    private static String[] policyParts(String policy, String defaultTiming) {
        String timing = defaultTiming;
        String events = StringUtil.isBlank(policy) ? "INSERT" : policy.trim();
        String upper = events.toUpperCase(Locale.ROOT);
        if (upper.startsWith("INSTEAD OF ")) {
            timing = "INSTEAD OF";
            events = events.substring("INSTEAD OF ".length()).trim();
        } else if (upper.startsWith("BEFORE ")) {
            timing = "BEFORE";
            events = events.substring("BEFORE ".length()).trim();
        } else if (upper.startsWith("AFTER ")) {
            timing = "AFTER";
            events = events.substring("AFTER ".length()).trim();
        }
        if (StringUtil.isBlank(events)) {
            events = "INSERT";
        }
        return new String[]{timing, events};
    }

    /**
     * 归一化系统表回读的触发器主体。
     * <p>
     * OceanBase MySQL 模式的 {@code ACTION_STATEMENT} 在部分版本会包含
     * {@code TRIGGER ... FOR EACH ROW} 头部；表设计生成器仍会统一拼接头部，
     * 因此加载时需要提取真实主体，避免保存时生成嵌套的非法 DDL。
     *
     * @param trigger    触发器
     * @param definition 系统表中的 ACTION_STATEMENT
     * @return 可参与 DDL 拼接的触发器主体
     */
    public static String normalizeDefinition(DBTrigger trigger, String definition) {
        if (definition == null) {
            return null;
        }
        if (trigger != null && trigger.getDialect() == DBDialect.OCEANBASE
                && ACTION_HEADER_PATTERN.matcher(definition).find()) {
            return extractDefinition(trigger, definition);
        }
        return definition;
    }

    /**
     * 从编辑器中的完整触发器定义提取触发器主体。
     * <p>
     * 表格设计页的生成器按名称、策略和主体重新拼接 DDL，因此完整定义编辑后只需回写主体，
     * 避免把 CREATE TRIGGER 头部当成主体造成双重嵌套。
     *
     * @param trigger  触发器
     * @param fullText 编辑器中的完整定义
     * @return 触发器主体
     */
    public static String extractDefinition(DBTrigger trigger, String fullText) {
        if (fullText == null) {
            return null;
        }
        String text = fullText.strip();
        if (text.isEmpty() || trigger == null) {
            return text;
        }
        DBDialect dialect = trigger.getDialect();
        return switch (dialect) {
            case ORACLE -> ShellOracleHelper.normalizeTriggerBody(text);
            case DAMENG -> ShellDamengHelper.normalizeTriggerBody(text);
            case DB2 -> ShellDb2Helper.fixTiggerDefinition(text);
            case MYSQL, MARIADB, GREATSQL, OCEANBASE, POLARDBX, DOLT -> {
                Matcher matcher = FOR_EACH_ROW_PATTERN.matcher(text);
                String body = matcher.find() ? matcher.group(1) : text;
                yield stripTrailingSemicolon(body);
            }
            case POSTGRESQL -> {
                // 仅提交 CREATE TRIGGER（未包含函数体）时保留原函数体，避免把触发器语句当函数体
                if (!CREATE_FUNCTION_PATTERN.matcher(text).find()
                        && text.matches("(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?TRIGGER\\b.*")) {
                    yield trigger.getDefinition();
                }
                String body = ShellPostgresqlHelper.parseFunctionBody(text);
                body = ShellPostgresqlHelper.fixTiggerDefinition(body);
                yield ShellPostgresqlHelper.normalizeTriggerBody(body, trigger.getPolicy());
            }
            case OPENGAUSS -> {
                if (!CREATE_FUNCTION_PATTERN.matcher(text).find()
                        && text.matches("(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?TRIGGER\\b.*")) {
                    yield trigger.getDefinition();
                }
                String body = ShellOpenGaussHelper.parseFunctionBody(text);
                body = ShellOpenGaussHelper.fixTiggerDefinition(body);
                yield ShellOpenGaussHelper.normalizeTriggerBody(body, trigger.getPolicy());
            }
            case KINGBASE -> {
                if (!CREATE_FUNCTION_PATTERN.matcher(text).find()
                        && text.matches("(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?TRIGGER\\b.*")) {
                    yield trigger.getDefinition();
                }
                String body = ShellKingbaseHelper.parseFunctionBody(text);
                body = ShellKingbaseHelper.fixTiggerDefinition(body);
                yield ShellKingbaseHelper.normalizeTriggerBody(body, trigger.getPolicy());
            }
            case COCKROACHDB -> {
                if (!CREATE_FUNCTION_PATTERN.matcher(text).find()
                        && text.matches("(?is)^CREATE\\s+(?:OR\\s+REPLACE\\s+)?TRIGGER\\b.*")) {
                    yield trigger.getDefinition();
                }
                String body = ShellCockroachDBHelper.parseFunctionBody(text);
                body = ShellCockroachDBHelper.fixTiggerDefinition(body);
                yield ShellCockroachDBHelper.normalizeTriggerBody(body, trigger.getPolicy());
            }
            case SQLSERVER -> {
                Matcher matcher = CREATE_TRIGGER_AS_PATTERN.matcher(text);
                String body = matcher.matches() ? matcher.group(1) : text;
                yield ShellSqlServerHelper.normalizeTriggerBody(body, trigger.getPolicy());
            }
            case DUCKDB -> DuckdbDdlUtil.extractTriggerBody(text);
            case FIREBIRD -> extractFirebirdTriggerDefinition(text);
            case IRIS -> ShellIrisHelper.triggerSqlBodyFromMetadata(text);
            case H2 -> H2Trigger.extractTriggerBody(text);
            case HSQLDB -> HsqldbTrigger.extractTriggerBody(text);
            case DERBY -> DerbyTrigger.extractTriggerBody(text);
            case SQLITE -> SQLiteTrigger.extractTriggerBody(text);
            default -> text;
        };
    }

    /**
     * 从 Firebird 完整触发器定义中提取含 AS 的触发器主体。
     *
     * @param text 完整触发器定义
     * @return 触发器主体
     */
    private static String extractFirebirdTriggerDefinition(String text) {
        Matcher positionMatcher = Pattern.compile(
                "(?is)^\\s*CREATE\\s+(?:OR\\s+ALTER\\s+)?TRIGGER\\b.*?\\bPOSITION\\s+\\d+\\s+(.+)$").matcher(text);
        if (positionMatcher.matches()) {
            return positionMatcher.group(1).strip();
        }
        Matcher asMatcher = Pattern.compile(
                "(?is)^\\s*CREATE\\s+(?:OR\\s+ALTER\\s+)?TRIGGER\\b.*?\\bAS\\b\\s*(.+)$").matcher(text);
        if (asMatcher.matches()) {
            return "AS " + asMatcher.group(1).strip();
        }
        return text;
    }

    /**
     * 去掉定义末尾多余的分号与空白
     *
     * @param body 定义主体
     * @return 处理后的主体
     */
    private static String stripTrailingSemicolon(String body) {
        String value = body == null ? "" : body.strip();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).stripTrailing();
        }
        return value;
    }

    /**
     * 生成启用/禁用触发器 SQL。
     * <p>
     * MySQL/MariaDB/GreatSQL、DB2、H2、SQLite 不提供原生启用/禁用能力，返回 null，界面状态仅保留不落 SQL。
     *
     * @param dialect     方言
     * @param schema      模式名称
     * @param tableName   表名称
     * @param triggerName 触发器名称
     * @param enabled     是否启用
     * @return 启用/禁用 SQL，方言不支持时返回 null
     */
    public static String enabledSql(DBDialect dialect, String schema, String tableName,
                                    String triggerName, boolean enabled) {
        if (dialect == null || StringUtil.isBlank(triggerName)) {
            return null;
        }
        return switch (dialect) {
            case ORACLE, DAMENG -> "ALTER TRIGGER "
                    + DBUtil.wrap(schema, triggerName, dialect)
                    + (enabled ? " ENABLE;" : " DISABLE;");
            case POSTGRESQL, OPENGAUSS, KINGBASE, COCKROACHDB -> "ALTER TABLE "
                    + DBUtil.wrap(schema, tableName, dialect)
                    + (enabled ? " ENABLE TRIGGER " : " DISABLE TRIGGER ")
                    + DBUtil.wrap(triggerName, dialect) + ";";
            case SQLSERVER -> (enabled ? "ENABLE TRIGGER " : "DISABLE TRIGGER ")
                    + DBUtil.wrap(schema, triggerName, dialect)
                    + " ON " + DBUtil.wrap(schema, tableName, dialect) + ";";
            case FIREBIRD -> "ALTER TRIGGER "
                    + DBUtil.wrap(triggerName, dialect)
                    + (enabled ? " ACTIVE;" : " INACTIVE;");
            default -> null;
        };
    }
}
