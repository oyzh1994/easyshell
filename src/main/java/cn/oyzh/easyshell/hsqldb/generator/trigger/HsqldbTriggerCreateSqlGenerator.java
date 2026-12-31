package cn.oyzh.easyshell.hsqldb.generator.trigger;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * HSQLDB 创建触发器 SQL 生成器。
 * <p>
 * HSQLDB 2.x 触发器采用 SQL/PSM 语法：
 * {@code CREATE TRIGGER "name" AFTER INSERT ON "table" FOR EACH STATEMENT BEGIN ATOMIC ...; END}。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class HsqldbTriggerCreateSqlGenerator {

    /**
     * 触发动作中引用行数据（NEW/OLD 或 HSQLDB 默认行别名 NEWROW/OLDROW）时必须是行级触发器
     */
    private static final Pattern ROW_REFERENCE = Pattern.compile("(?i)\\b(?:NEW|OLD|NEWROW|OLDROW)\\s*\\.");

    /**
     * 触发动作中的字符串字面量和注释，校验数据修改语句前先剔除
     */
    private static final Pattern LITERAL_OR_COMMENT = Pattern.compile("'(?:[^']|'')*'|--[^\\n]*|/\\*[\\s\\S]*?\\*/");

    /**
     * 触发动作中修改数据或调用写库过程会违反 HSQLDB BEFORE 触发器的只读限制
     */
    private static final Pattern DATA_MODIFICATION = Pattern.compile(
            "(?i)\\b(?:INSERT\\s+INTO|UPDATE\\s+(?:\"[^\"]+\"|[\\w$]+)(?:\\s*\\.\\s*(?:\"[^\"]+\"|[\\w$]+))*\\s+SET"
                    + "|DELETE\\s+FROM|MERGE\\s+INTO|TRUNCATE\\s+TABLE)\\b");

    /**
     * 构造HsqldbTriggerCreateSqlGenerator实例
     */
    private HsqldbTriggerCreateSqlGenerator() {
    }

    /**
     * 生成SQL片段。
     *
     * @param builder   构建器
     * @param trigger   触发器对象
     * @param tableName 表名
     */
    private static void appendSql(StringBuilder builder, HsqldbTrigger trigger, String tableName) {
        String policy = StringUtil.blankToDefault(trigger.getPolicy(), "AFTER INSERT")
                .trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        String body = trigger.triggerBody();
        if (StringUtil.isBlank(body)) {
            throw new IllegalArgumentException("HSQLDB trigger body is required");
        }
        String orientation = StringUtil.blankToDefault(trigger.getOrientation(), "STATEMENT")
                .trim().toUpperCase(Locale.ROOT);
        if (ROW_REFERENCE.matcher(body).find()) {
            orientation = "ROW";
        }
        if (!"ROW".equals(orientation) && !"STATEMENT".equals(orientation)) {
            orientation = "STATEMENT";
        }
        if (policy.startsWith("BEFORE") && modifiesData(body)) {
            throw new IllegalArgumentException(ShellI18nHelper.shellHsqldbBeforeTriggerReadOnly());
        }
        // HSQLDB 仅支持行级 BEFORE / INSTEAD OF 触发器，语句级前触发按行级生成
        if ("STATEMENT".equals(orientation)
                && (policy.startsWith("BEFORE") || policy.startsWith("INSTEAD OF"))) {
            orientation = "ROW";
        }
        String oldAlias = trigger.getOldRowAlias();
        String newAlias = trigger.getNewRowAlias();
        if ("ROW".equals(orientation)) {
            if (StringUtil.isBlank(oldAlias) && StringUtil.isBlank(newAlias)) {
                // 新建行级触发器：按事件补 REFERENCING 别名，并把 NEW./OLD. 改写为 HSQLDB 要求的别名
                String policyUpper = policy.toUpperCase(Locale.ROOT);
                boolean hasNew = policyUpper.contains("INSERT") || policyUpper.contains("UPDATE");
                boolean hasOld = policyUpper.contains("DELETE") || policyUpper.contains("UPDATE");
                if (hasNew) {
                    newAlias = "NEWROW";
                }
                if (hasOld) {
                    oldAlias = "OLDROW";
                }
                body = rewriteAlias(body, "NEW", newAlias);
                body = rewriteAlias(body, "OLD", oldAlias);
            }
        }
        String table = StringUtil.blankToDefault(tableName, trigger.getTableName());
        HsqldbGeneratorUtil.requireName(table);
        builder.append("CREATE TRIGGER ")
                .append(HsqldbGeneratorUtil.quote(trigger.getName()))
                .append(' ').append(policy)
                .append(" ON ").append(HsqldbGeneratorUtil.quote(table));
        if ("ROW".equals(orientation) && (StringUtil.isNotBlank(oldAlias) || StringUtil.isNotBlank(newAlias))) {
            builder.append(" REFERENCING");
            if (StringUtil.isNotBlank(oldAlias)) {
                builder.append(" OLD AS ").append(oldAlias.trim());
            }
            if (StringUtil.isNotBlank(newAlias)) {
                builder.append(" NEW AS ").append(newAlias.trim());
            }
        }
        builder.append(" FOR EACH ").append(orientation).append(' ')
                .append(actionBlock(body));
    }

    /**
     * 把关键字前缀引用改写为行别名引用。
     *
     * @param body     触发器动作主体
     * @param keyword  原始关键字 NEW/OLD
     * @param alias    目标别名，为空时不改写
     * @return 改写后的主体
     */
    private static String rewriteAlias(String body, String keyword, String alias) {
        if (StringUtil.isBlank(alias)) {
            return body;
        }
        return body.replaceAll("(?i)\\b" + keyword + "\\s*\\.", alias + ".");
    }

    /**
     * 构造 BEGIN ATOMIC 动作块；主体已是 SQL/PSM 块时直接复用。
     *
     * @param body 动作主体
     * @return 动作块 SQL
     */
    private static String actionBlock(String body) {
        String sql = HsqldbGeneratorUtil.stripSemicolon(body.trim());
        if (sql.regionMatches(true, 0, "BEGIN", 0, "BEGIN".length())
                && (sql.length() == "BEGIN".length() || Character.isWhitespace(sql.charAt("BEGIN".length())))) {
            return sql;
        }
        // 保留单条语句结束分号，HSQLDB 的 BEGIN ATOMIC 块内语句要求分号
        return "BEGIN ATOMIC " + HsqldbGeneratorUtil.stripSemicolon(sql) + "; END";
    }

    /**
     * 判断触发动作主体是否包含修改数据的语句。
     *
     * @param body 触发动作主体
     * @return 包含数据修改语句时返回 true
     */
    private static boolean modifiesData(String body) {
        String sql = LITERAL_OR_COMMENT.matcher(body).replaceAll(" ");
        return DATA_MODIFICATION.matcher(sql).find();
    }

    /**
     * 生成单条SQL。
     *
     * @param trigger   触发器对象
     * @param tableName 表名
     * @return SQL语句
     */
    public static String generateSqlSingle(HsqldbTrigger trigger, String tableName) {
        StringBuilder builder = new StringBuilder();
        appendSql(builder, trigger, tableName);
        return builder.toString().trim();
    }
}
