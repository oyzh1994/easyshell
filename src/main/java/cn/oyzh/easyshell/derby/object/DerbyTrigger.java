package cn.oyzh.easyshell.derby.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.trigger.DerbyTriggerCreateSqlGenerator;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Derby 触发器。
 *
 * <p>Derby 触发器只支持单条 SQL 动作语句，定义中仅保存该语句主体；
 * REFERENCING 子句单独保存，便于重建完整 DDL。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class DerbyTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<DerbyTrigger> {

    /**
     * 解析 CREATE TRIGGER 头部策略。
     */
    private static final Pattern POLICY = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:FORCE\\s+)?(?:TEMP(?:ORARY)?\\s+)?TRIGGER\\s+"
                    + "(?:IF\\s+NOT\\s+EXISTS\\s+)?"
                    + "(?:(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s*\\.\\s*)?"
                    + "(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s+"
                    + "((?:NO\\s+CASCADE\\s+)?BEFORE|AFTER|INSTEAD\\s+OF)\\s+(INSERT|UPDATE|DELETE)\\b");

    /**
     * 解析 REFERENCING 子句。
     */
    private static final Pattern REFERENCING = Pattern.compile(
            "(?is)\\b(REFERENCING\\b.*?)(?=\\bFOR\\s+EACH\\b|$)");

    /**
     * 定位 FOR EACH ROW/STATEMENT 之后的动作语句。
     */
    private static final Pattern FOR_EACH = Pattern.compile(
            "(?is)\\bFOR\\s+EACH\\s+(?:ROW|STATEMENT)\\b");

    /**
     * Derby 引用相关子句（REFERENCING OLD AS ... NEW AS ...）。
     */
    private String referencingClause;

    /**
     * 构造触发器
     */
    public DerbyTrigger() {
        super(DBDialect.DERBY);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public DerbyTrigger(String name) {
        this();
        this.setName(name);
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName()) || StringUtil.isBlank(this.getDefinition());
    }

    /**
     * 获取引用子句。
     *
     * @return 引用子句
     */
    public String getReferencingClause() {
        return this.referencingClause;
    }

    /**
     * 设置引用子句。
     *
     * @param referencingClause 引用子句
     */
    public void setReferencingClause(String referencingClause) {
        this.referencingClause = referencingClause;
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
        return DerbyTriggerCreateSqlGenerator.generateSqlSingle(this, tableName);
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
            Matcher matcher = FOR_EACH.matcher(sql);
            if (matcher.find()) {
                String body = sql.substring(matcher.end()).trim();
                // [MODE DB2SQL] 可省略，去掉后保留 WHEN 和动作语句
                if (body.regionMatches(true, 0, "MODE", 0, "MODE".length())) {
                    Matcher mode = Pattern.compile("(?is)^MODE\\s+\\S+\\s+").matcher(body);
                    if (mode.find()) {
                        body = body.substring(mode.end()).trim();
                    }
                }
                return DerbyGeneratorUtil.stripSemicolon(body);
            }
            return DerbyGeneratorUtil.stripSemicolon(sql);
        }
        return DerbyGeneratorUtil.stripSemicolon(sql);
    }

    /**
     * 从完整创建 SQL 中提取 REFERENCING 子句。
     *
     * @param createSql 创建SQL
     * @return 引用子句，不存在时返回 null
     */
    public static String extractReferencingClause(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return null;
        }
        Matcher matcher = REFERENCING.matcher(createSql);
        if (matcher.find()) {
            String clause = matcher.group(1).trim().replaceAll("\\s+", " ");
            return StringUtil.isBlank(clause) ? null : clause;
        }
        return null;
    }

    @Override
    public void copy(DerbyTrigger trigger) {
        if (trigger == null) {
            return;
        }
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
        this.setOriginalName(trigger.originalName());
        this.setOriginalPolicy(trigger.originalPolicy());
        this.setOriginalDefinition(trigger.getOriginalDefinition());
        this.setReferencingClause(trigger.getReferencingClause());
    }

    /**
     * 根据元数据构造触发器。
     *
     * @param name       触发器名称
     * @param tableName  所属表名称
     * @param definition 建触发器语句
     * @return 触发器
     */
    public static DerbyTrigger of(String name, String tableName, String definition) {
        DerbyTrigger trigger = new DerbyTrigger();
        trigger.setName(name);
        trigger.setTableName(tableName);
        String createSql = StringUtil.blankToDefault(definition, "");
        trigger.setCreateDefinition(createSql);
        trigger.setDefinition(createSql);
        trigger.setDefinition(trigger.triggerBody());
        trigger.setReferencingClause(extractReferencingClause(createSql));
        Matcher matcher = POLICY.matcher(createSql);
        if (matcher.find()) {
            String timing = matcher.group(1).toUpperCase(Locale.ROOT)
                    .replaceAll("\\s+", " ").replaceFirst("^NO\\s+CASCADE\\s+", "");
            trigger.setPolicy(timing, matcher.group(2).toUpperCase(Locale.ROOT));
        }
        trigger.commitCurrentData();
        return trigger;
    }

    /**
     * 判断定义是否仍为 Java 源码形态。
     *
     * <p>Derby 不支持 Java 类触发器，此方法恒返回 false，仅保留兼容入口。</p>
     *
     * @param definition 触发器定义
     * @return 是否为 Java 源码
     */
    public static boolean isJavaSource(String definition) {
        return false;
    }

    /**
     * 创建新触发器。
     *
     * @param tableName 表名
     * @return 触发器
     */
    public static DerbyTrigger newTrigger(String tableName) {
        DerbyTrigger trigger = new DerbyTrigger();
        trigger.setName(DBUtil.genTriggerName());
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("");
        trigger.setTableName(tableName);
        trigger.setCreated(true);
        return trigger;
    }
}
