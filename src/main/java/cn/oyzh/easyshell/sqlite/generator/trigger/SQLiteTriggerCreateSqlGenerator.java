package cn.oyzh.easyshell.sqlite.generator.trigger;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;

import java.util.Locale;

/**
 * SQLite创建触发器SQL生成器。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public final class SQLiteTriggerCreateSqlGenerator {

    /**
     * 构造SQLiteTriggerCreateSqlGenerator实例
     */
    private SQLiteTriggerCreateSqlGenerator() {
    }

    /**
     * 生成SQL片段。
     *
     * @param trigger   触发器对象
     * @param tableName 表名
     */
    private static void appendSql(StringBuilder builder, SQLiteTrigger trigger, String tableName) {
        String policy = StringUtil.blankToDefault(trigger.getPolicy(), "AFTER INSERT")
                .trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        String body = trigger.triggerBody();
        builder.append("CREATE TRIGGER ")
                .append(SQLiteGeneratorUtil.quote(trigger.getName()))
                .append(' ').append(policy)
                .append(" ON ").append(SQLiteGeneratorUtil.quote(tableName))
                .append("\nBEGIN\n").append(body);
        if (!body.endsWith(";")) {
            builder.append(';');
        }
        builder.append("\nEND;");
    }

    /**
     * 生成单条SQL。
     *
     * @param trigger   触发器对象
     * @param tableName 表名
     * @return SQL语句
     */
    public static String generateSqlSingle(SQLiteTrigger trigger, String tableName) {
        StringBuilder builder = new StringBuilder();
        appendSql(builder, trigger, tableName);
        return builder.toString().trim();
    }
}
