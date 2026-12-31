package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.generator.trigger.HsqldbTriggerCreateSqlGenerator;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HSQLDB 触发器。
 *
 * <p>HSQLDB 2.x 使用 SQL/PSM 触发器（CREATE TRIGGER ... ON 表 FOR EACH ROW|STATEMENT BEGIN ATOMIC ... END），
 * 不再使用 H2 的 Java 类触发器。公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护；
 * 本类负责解析元数据中的完整 CREATE TRIGGER 定义并还原可编辑的触发动作主体。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbTrigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<HsqldbTrigger> {

    private static final Pattern POLICY = Pattern.compile(
            "(?is)^\\s*CREATE\\s+TRIGGER\\s+"
                    + "(?:(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s*\\.\\s*)?"
                    + "(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s+"
                    + "(BEFORE|AFTER|INSTEAD\\s+OF)\\s+(INSERT|UPDATE|DELETE)\\b");

    private static final Pattern ORIENTATION = Pattern.compile(
            "(?is)\\bFOR\\s+EACH\\s+(ROW|STATEMENT)\\b");

    private static final Pattern OLD_ROW_ALIAS = Pattern.compile(
            "(?is)\\bOLD\\s+AS\\s+(\"[^\"]+\"|[A-Za-z_][A-Za-z0-9_$]*)");

    private static final Pattern NEW_ROW_ALIAS = Pattern.compile(
            "(?is)\\bNEW\\s+AS\\s+(\"[^\"]+\"|[A-Za-z_][A-Za-z0-9_$]*)");

    /**
     * 执行粒度：ROW 或 STATEMENT，默认 STATEMENT
     */
    private String orientation = "STATEMENT";

    /**
     * 行级触发器 OLD 行引用别名
     */
    private String oldRowAlias;

    /**
     * 行级触发器 NEW 行引用别名
     */
    private String newRowAlias;

    /**
     * 构造触发器
     */
    public HsqldbTrigger() {
        super(DBDialect.HSQLDB);
        // HSQLDB 的 BEFORE 触发器动作只读，新建触发器默认使用 AFTER INSERT
        this.setPolicy("AFTER INSERT");
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public HsqldbTrigger(String name) {
        this();
        this.setName(name);
    }

    /**
     * 获取执行粒度
     *
     * @return ROW 或 STATEMENT
     */
    public String getOrientation() {
        return this.orientation;
    }

    /**
     * 设置执行粒度
     *
     * @param orientation ROW 或 STATEMENT
     */
    public void setOrientation(String orientation) {
        if (StringUtil.isNotBlank(orientation)) {
            this.orientation = orientation.trim().toUpperCase(Locale.ROOT);
        }
    }

    /**
     * 获取 OLD 行引用别名
     *
     * @return 别名
     */
    public String getOldRowAlias() {
        return this.oldRowAlias;
    }

    /**
     * 设置 OLD 行引用别名
     *
     * @param oldRowAlias 别名
     */
    public void setOldRowAlias(String oldRowAlias) {
        this.oldRowAlias = StringUtil.blankToDefault(oldRowAlias, null);
    }

    /**
     * 获取 NEW 行引用别名
     *
     * @return 别名
     */
    public String getNewRowAlias() {
        return this.newRowAlias;
    }

    /**
     * 设置 NEW 行引用别名
     *
     * @param newRowAlias 别名
     */
    public void setNewRowAlias(String newRowAlias) {
        this.newRowAlias = StringUtil.blankToDefault(newRowAlias, null);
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
        return HsqldbTriggerCreateSqlGenerator.generateSqlSingle(this, tableName);
    }

    /**
     * 获取用户输入的触发器动作主体SQL。
     *
     * @return 触发器动作主体SQL
     */
    public String triggerBody() {
        return extractTriggerBody(this.getDefinition());
    }

    /**
     * 从触发器定义或完整创建 SQL 中提取触发器动作主体。
     * <p>完整 CREATE TRIGGER 会剥离外层 BEGIN ATOMIC ... END，仅保留内部动作语句，供设计器编辑与再次生成。</p>
     *
     * @param definition 触发器定义
     * @return 触发器动作主体
     */
    public static String extractTriggerBody(String definition) {
        String sql = StringUtil.blankToDefault(definition, "").trim();
        if (StringUtil.isBlank(sql)) {
            return "";
        }
        if (sql.regionMatches(true, 0, "CREATE", 0, "CREATE".length())) {
            int begin = HsqldbGeneratorUtil.keywordIndex(sql, "BEGIN", 0);
            if (begin >= 0) {
                String block = HsqldbGeneratorUtil.stripSemicolon(sql.substring(begin));
                int end = lastEndIndex(block);
                if (end > 0) {
                    block = block.substring(0, end).trim();
                }
                int innerStart = "BEGIN".length();
                String afterBegin = block.substring(Math.min(innerStart, block.length())).trim();
                if (afterBegin.regionMatches(true, 0, "ATOMIC", 0, "ATOMIC".length())
                        && (afterBegin.length() == "ATOMIC".length()
                        || Character.isWhitespace(afterBegin.charAt("ATOMIC".length())))) {
                    afterBegin = afterBegin.substring("ATOMIC".length()).trim();
                }
                return HsqldbGeneratorUtil.stripSemicolon(afterBegin);
            }
            int returnIndex = HsqldbGeneratorUtil.keywordIndex(sql, "RETURN", 0);
            if (returnIndex >= 0) {
                return HsqldbGeneratorUtil.stripSemicolon(sql.substring(returnIndex).trim());
            }
            // 其他动作（如 CALL）从 ON 表名后的 FOR EACH 或直接语句开始
            int callIndex = HsqldbGeneratorUtil.keywordIndex(sql, "CALL", 0);
            if (callIndex >= 0) {
                return HsqldbGeneratorUtil.stripSemicolon(sql.substring(callIndex).trim());
            }
            return "";
        }
        return HsqldbGeneratorUtil.stripSemicolon(sql);
    }

    /**
     * 查找块尾最后一个 END 关键字位置。
     *
     * @param block 以 BEGIN 开头的块
     * @return END 起始位置，未找到返回 -1
     */
    private static int lastEndIndex(String block) {
        int end = -1;
        int cursor = "BEGIN".length();
        while (true) {
            int index = HsqldbGeneratorUtil.keywordIndex(block, "END", cursor);
            if (index < 0) {
                break;
            }
            end = index;
            cursor = index + "END".length();
        }
        return end;
    }

    @Override
    public void copy(HsqldbTrigger trigger) {
        if (trigger == null) {
            return;
        }
        this.copyTrigger(trigger);
        this.copyTriggerEnabled(trigger);
        this.setOriginalName(trigger.originalName());
        this.setOriginalPolicy(trigger.originalPolicy());
        this.setOriginalDefinition(trigger.getOriginalDefinition());
        this.setOrientation(trigger.getOrientation());
        this.setOldRowAlias(trigger.getOldRowAlias());
        this.setNewRowAlias(trigger.getNewRowAlias());
    }

    /**
     * 根据元数据构建的完整 CREATE TRIGGER 语句构造触发器。
     *
     * @param name       触发器名称
     * @param tableName  所属表名称
     * @param definition 完整建触发器语句
     * @return 触发器
     */
    public static HsqldbTrigger of(String name, String tableName, String definition) {
        HsqldbTrigger trigger = new HsqldbTrigger();
        trigger.setName(name);
        trigger.setTableName(tableName);
        String createSql = StringUtil.blankToDefault(definition, "");
        trigger.setCreateDefinition(createSql);
        trigger.setDefinition(extractTriggerBody(createSql));
        Matcher matcher = POLICY.matcher(createSql);
        if (matcher.find()) {
            trigger.setPolicy(matcher.group(1).toUpperCase(Locale.ROOT).replaceAll("\\s+", " "),
                    matcher.group(2).toUpperCase(Locale.ROOT));
        }
        Matcher orientationMatcher = ORIENTATION.matcher(createSql);
        if (orientationMatcher.find()) {
            trigger.setOrientation(orientationMatcher.group(1).toUpperCase(Locale.ROOT));
        }
        Matcher oldAliasMatcher = OLD_ROW_ALIAS.matcher(createSql);
        if (oldAliasMatcher.find()) {
            trigger.setOldRowAlias(HsqldbGeneratorUtil.unquote(oldAliasMatcher.group(1)));
        }
        Matcher newAliasMatcher = NEW_ROW_ALIAS.matcher(createSql);
        if (newAliasMatcher.find()) {
            trigger.setNewRowAlias(HsqldbGeneratorUtil.unquote(newAliasMatcher.group(1)));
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
    public static HsqldbTrigger newTrigger(String tableName) {
        HsqldbTrigger trigger = new HsqldbTrigger();
        trigger.setName(DBUtil.genTriggerName());
        trigger.setPolicy("AFTER INSERT");
        trigger.setOrientation("STATEMENT");
        trigger.setDefinition("");
        trigger.setTableName(tableName);
        trigger.setCreated(true);
        return trigger;
    }
}
