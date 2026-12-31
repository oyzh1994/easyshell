package cn.oyzh.easyshell.derby.generator.trigger;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;

import java.util.Locale;

/**
 * Derby创建触发器SQL生成器。
 *
 * <p>Derby 触发器仅支持单条 SQL 动作语句：</p>
 * <pre>
 * CREATE TRIGGER schema.name [NO CASCADE] BEFORE|AFTER event ON schema.table
 * [REFERENCING ...] FOR EACH ROW [WHEN (...)] &lt;single statement&gt;
 * </pre>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public final class DerbyTriggerCreateSqlGenerator {

    /**
     * 构造DerbyTriggerCreateSqlGenerator实例
     */
    private DerbyTriggerCreateSqlGenerator() {
    }

    /**
     * 规范化 Derby 策略片段。
     *
     * <p>Derby 的 BEFORE 触发器必须写作 NO CASCADE BEFORE。</p>
     *
     * @param policy 原始策略
     * @return Derby 策略
     */
    public static String normalizePolicy(String policy) {
        String value = StringUtil.blankToDefault(policy, "AFTER INSERT")
                .trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        if (value.startsWith("NO CASCADE ")) {
            return value;
        }
        if (value.startsWith("BEFORE")) {
            return "NO CASCADE " + value;
        }
        return value;
    }

    /**
     * 生成SQL片段。
     *
     * @param builder   SQL构建器
     * @param trigger   触发器对象
     * @param tableName 表名
     */
    private static void appendSql(StringBuilder builder, DerbyTrigger trigger, String tableName) {
        String schema = trigger.getSchema();
        String body = DerbyGeneratorUtil.stripSemicolon(
                StringUtil.blankToDefault(trigger.triggerBody(), "").trim());
        builder.append("CREATE TRIGGER ")
                .append(DerbyGeneratorUtil.qualified(schema, trigger.getName()))
                .append(' ').append(normalizePolicy(trigger.getPolicy()))
                .append(" ON ").append(DerbyGeneratorUtil.qualified(schema, tableName));
        if (StringUtil.isNotBlank(trigger.getReferencingClause())) {
            builder.append(' ').append(trigger.getReferencingClause().trim());
        }
        builder.append(" FOR EACH ROW");
        if (StringUtil.isNotBlank(body)) {
            builder.append(' ').append(body);
        }
        builder.append(';');
    }

    /**
     * 生成单条SQL。
     *
     * @param trigger   触发器对象
     * @param tableName 表名
     * @return SQL语句
     */
    public static String generateSqlSingle(DerbyTrigger trigger, String tableName) {
        StringBuilder builder = new StringBuilder();
        appendSql(builder, trigger, tableName);
        return builder.toString().trim();
    }
}
