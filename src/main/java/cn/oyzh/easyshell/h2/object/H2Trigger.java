package cn.oyzh.easyshell.h2.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.generator.trigger.H2TriggerCreateSqlGenerator;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * H2 触发器。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBTrigger} 统一维护；
 * 本类保留创建 SQL 的解析与生成逻辑。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class H2Trigger extends ShellDBTriggerBase implements DBTrigger, ObjectCopier<H2Trigger> {

    private static final Pattern POLICY = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:FORCE\\s+)?(?:TEMP(?:ORARY)?\\s+)?TRIGGER\\s+"
                    + "(?:IF\\s+NOT\\s+EXISTS\\s+)?"
                    + "(?:(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s*\\.\\s*)?"
                    + "(?:\"[^\"]*\"|`[^`]*`|\\[[^]]*\\]|[^.\\s]+)\\s+"
                    + "(BEFORE|AFTER|INSTEAD\\s+OF)\\s+(INSERT|UPDATE|DELETE)\\b");

    private static final Pattern CALL_CLASS = Pattern.compile(
            "(?is)\\bCALL\\s+(?:\"((?:[^\"]|\"\")*+)\"|'((?:[^']|'')*+)'|([^\\s;]+))");

    private static final Pattern AS_SOURCE = Pattern.compile(
            "(?is)\\bAS\\s+((?:U&)?'(?:[^']|'')*+')");

    private static final Pattern DOLLAR_SOURCE = Pattern.compile(
            "(?is)\\bAS\\s+\\$([A-Za-z_0-9]*)\\$(.*?)\\$\\1\\$");

    private static final Pattern JAVA_SQL = Pattern.compile(
            "(?is)statement\\.execute\\((\"(?:\\\\.|[^\"])*+\")\\)");

    /**
     * 构造触发器
     */
    public H2Trigger() {
        super(DBDialect.H2);
    }

    /**
     * 构造触发器
     *
     * @param name 名称
     */
    public H2Trigger(String name) {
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
        return H2TriggerCreateSqlGenerator.generateSqlSingle(this, tableName);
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
            String classBody = triggerClassName(sql);
            if (StringUtil.isNotBlank(classBody)) {
                return classBody;
            }
            String sourceBody = triggerSqlBody(sql);
            if (sourceBody != null) {
                return sourceBody;
            }
            return triggerBody(sql);
        }
        return H2GeneratorUtil.stripSemicolon(sql);
    }

    /**
     * 获取trigger类名称
     *
     * @param createSql 创建SQL
     * @return 结果字符串
     */
    private static String triggerClassName(String createSql) {
        Matcher matcher = CALL_CLASS.matcher(createSql);
        if (!matcher.find()) {
            return null;
        }
        for (int index = 1; index <= 3; index++) {
            String value = matcher.group(index);
            if (value != null) {
                return value.replace("\"\"", "\"").replace("''", "'");
            }
        }
        return null;
    }

    /**
     * 获取triggerSQL内容
     *
     * @param createSql 创建SQL
     * @return 结果字符串
     */
    private static String triggerSqlBody(String createSql) {
        Matcher dollarMatcher = DOLLAR_SOURCE.matcher(createSql);
        if (dollarMatcher.find()) {
            return dollarMatcher.group(2).trim();
        }
        Matcher sourceMatcher = AS_SOURCE.matcher(createSql);
        if (!sourceMatcher.find()) {
            return null;
        }
        String literal = sourceMatcher.group(1);
        boolean unicode = literal.regionMatches(true, 0, "U&'", 0, 3);
        int start = unicode ? 3 : 1;
        String source = literal.substring(start, literal.length() - 1).replace("''", "'");
        if (unicode) {
            source = decodeUnicodeLiteral(source);
        }
        Matcher sqlMatcher = JAVA_SQL.matcher(source);
        List<String> statements = new ArrayList<>();
        while (sqlMatcher.find()) {
            String javaLiteral = sqlMatcher.group(1);
            statements.add(decodeJavaString(
                    javaLiteral.substring(1, javaLiteral.length() - 1)) + ";");
        }
        if (!statements.isEmpty()) {
            return String.join(System.lineSeparator(), statements);
        }
        // init.sql 风格的 Java 源码触发器直接回显源码，不能再包一层 statement.execute。
        return isJavaSource(source) ? source.trim() : null;
    }

    /**
     * 解码UnicodeLiteral
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String decodeUnicodeLiteral(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current != '\\' || index + 1 >= value.length()) {
                result.append(current);
                continue;
            }
            char marker = value.charAt(index + 1);
            if (marker == '\\') {
                result.append('\\');
                index++;
                continue;
            }
            int digitStart = marker == '+' ? index + 2 : index + 1;
            int length = marker == '+' ? 6 : 4;
            if (digitStart + length <= value.length()) {
                String digits = value.substring(digitStart, digitStart + length);
                if (!digits.matches("[0-9A-Fa-f]+")) {
                    result.append(current);
                    continue;
                }
                try {
                    result.appendCodePoint(Integer.parseInt(digits, 16));
                    index = digitStart + length - 1;
                    continue;
                } catch (IllegalArgumentException ignored) {
                    // 保留原始转义文本
                }
            }
            result.append(current);
        }
        return result.toString();
    }

    /**
     * 解码Java字符串
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String decodeJavaString(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (current != '\\' || index + 1 >= value.length()) {
                result.append(current);
                continue;
            }
            char escaped = value.charAt(++index);
            switch (escaped) {
                case 'n' -> result.append('\n');
                case 'r' -> result.append('\r');
                case 't' -> result.append('\t');
                default -> result.append(escaped);
            }
        }
        return result.toString();
    }

    /**
     * 获取trigger内容
     *
     * @param createSql 创建SQL
     * @return 结果字符串
     */
    private static String triggerBody(String createSql) {
        int begin = H2GeneratorUtil.keywordIndex(createSql, "BEGIN", 0);
        if (begin < 0) {
            return "";
        }
        int end = -1;
        int cursor = begin + "BEGIN".length();
        while (true) {
            int index = H2GeneratorUtil.keywordIndex(createSql, "END", cursor);
            if (index < 0) {
                break;
            }
            end = index;
            cursor = index + "END".length();
        }
        if (end < 0) {
            return "";
        }
        return H2GeneratorUtil.stripSemicolon(createSql.substring(begin + "BEGIN".length(), end));
    }

    @Override
    public void copy(H2Trigger trigger) {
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
    public static H2Trigger of(String name, String tableName, String definition) {
        H2Trigger trigger = new H2Trigger();
        trigger.setName(name);
        trigger.setTableName(tableName);
        String createSql = StringUtil.blankToDefault(definition, "");
        trigger.setCreateDefinition(createSql);
        trigger.setDefinition(createSql);
        trigger.setDefinition(trigger.triggerBody());
        Matcher matcher = POLICY.matcher(createSql);
        if (matcher.find()) {
            trigger.setPolicy(matcher.group(1).toUpperCase(Locale.ROOT).replaceAll("\\s+", " "),
                    matcher.group(2).toUpperCase(Locale.ROOT));
        }
        trigger.commitCurrentData();
        return trigger;
    }

    /**
     * 判断定义是否仍为 Java 源码形态（而不是已还原的纯 SQL 主体）。
     *
     * @param definition 触发器定义
     * @return 是否为 Java 源码
     */
    public static boolean isJavaSource(String definition) {
        if (StringUtil.isBlank(definition)) {
            return false;
        }
        String value = definition.trim();
        if (CALL_CLASS.matcher(value).find() || AS_SOURCE.matcher(value).find()) {
            return true;
        }
        return value.contains("org.h2.api.Trigger")
                || value.contains("java.sql.")
                || JAVA_SQL.matcher(value).find();
    }

    /**
     * 创建新触发器。
     *
     * @param tableName 表名
     * @return 触发器
     */
    public static H2Trigger newTrigger(String tableName) {
        H2Trigger trigger = new H2Trigger();
        trigger.setName(DBUtil.genTriggerName());
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("");
        trigger.setTableName(tableName);
        trigger.setCreated(true);
        return trigger;
    }
}
