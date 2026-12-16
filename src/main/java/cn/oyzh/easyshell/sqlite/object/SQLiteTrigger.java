package cn.oyzh.easyshell.sqlite.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.generator.trigger.SQLiteTriggerCreateSqlGenerator;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SQLite 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护；
 * 本类保留创建 SQL 的解析与生成逻辑。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<SQLiteTrigger> {

    private static final Pattern POLICY = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:TEMP(?:ORARY)?\\s+)?TRIGGER\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?"
                    + "(?:(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s*\\.\\s*)?"
                    + "(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s+"
                    + "(BEFORE|AFTER|INSTEAD\\s+OF)\\s+(INSERT|UPDATE|DELETE)\\b");

    /**
     * 构造触发器
     */
    public SQLiteTrigger() {
        super(DBDialect.SQLITE);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public SQLiteTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    /**
     * 根据表名生成完整创建 SQL。
     *
     * @param previousTable 原表名
     * @param targetTable   目标表名
     * @return 创建 SQL
     */
    public String normalizedDefinition(String previousTable, String targetTable) {
        String table = StringUtil.blankToDefault(targetTable, this.getTableName());
        if (StringUtil.isBlank(table)) {
            table = previousTable;
        }
        return this.toCreateSql(table);
    }

    /**
     * 根据触发器属性生成完整创建SQL。
     *
     * @param tableName 表名
     * @return 创建触发器SQL
     */
    public String toCreateSql(String tableName) {
        return SQLiteTriggerCreateSqlGenerator.generateSqlSingle(this, tableName);
    }

    /**
     * 获取用户输入的触发器主体SQL。
     *
     * @return 触发器主体SQL
     */
    public String triggerBody() {
        return extractTriggerBody(this.getDefinition());
    }

    /**
     * 从触发器定义或完整创建 SQL 中提取触发器主体。
     *
     * @param definition 触发器定义
     * @return 触发器主体
     */
    public static String extractTriggerBody(String definition) {
        String sql = StringUtil.blankToDefault(definition, "").trim();
        if (sql.regionMatches(true, 0, "CREATE", 0, "CREATE".length())) {
            return triggerBody(sql);
        }
        return SQLiteGeneratorUtil.stripSemicolon(sql);
    }

    /**
     * 获取trigger内容
     *
     * @param createSql 创建SQL
     * @return 结果字符串
     */
    private static String triggerBody(String createSql) {
        int begin = SQLiteGeneratorUtil.keywordIndex(createSql, "BEGIN", 0);
        if (begin < 0) {
            return "";
        }
        int end = -1;
        int cursor = begin + "BEGIN".length();
        while (true) {
            int index = SQLiteGeneratorUtil.keywordIndex(createSql, "END", cursor);
            if (index < 0) {
                break;
            }
            end = index;
            cursor = index + "END".length();
        }
        if (end < 0) {
            return "";
        }
        return SQLiteGeneratorUtil.stripSemicolon(createSql.substring(begin + "BEGIN".length(), end));
    }

    @Override
    public void copy(SQLiteTrigger trigger) {
        if (trigger == null) {
            return;
        }
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
        this.setOriginalName(trigger.originalName());
        this.setOriginalPolicy(trigger.originalPolicy());
        this.setOriginalDefinition(trigger.getOriginalDefinition());
    }

    /**
     * 根据元数据构造触发器。
     *
     * @param name       触发器名称
     * @param tableName  所属表名称
     * @param definition 建触发器语句
     * @return 触发器
     */
    public static SQLiteTrigger of(String name, String tableName, String definition) {
        SQLiteTrigger trigger = new SQLiteTrigger();
        trigger.setName(name);
        trigger.setTableName(tableName);
        String createSql = StringUtil.blankToDefault(definition, "");
        trigger.setCreateDefinition(createSql);
        trigger.setDefinition(triggerBody(createSql));
        Matcher matcher = POLICY.matcher(createSql);
        if (matcher.find()) {
            trigger.setPolicy(matcher.group(1).toUpperCase(Locale.ROOT).replaceAll("\\s+", " "),
                    matcher.group(2).toUpperCase(Locale.ROOT));
        }
        trigger.commitCurrentData();
        return trigger;
    }

    /**
     * 创建新触发器。
     *
     * @param tableName 表名
     * @return 触发器
     */
    public static SQLiteTrigger newTrigger(String tableName) {
        SQLiteTrigger trigger = new SQLiteTrigger();
        trigger.setName(DBUtil.genTriggerName());
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("");
        trigger.setTableName(tableName);
        trigger.setCreated(true);
        return trigger;
    }
}
