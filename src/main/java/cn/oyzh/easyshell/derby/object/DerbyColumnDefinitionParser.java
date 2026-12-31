package cn.oyzh.easyshell.derby.object;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.derby.object.DerbyCheck;
import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Derby CREATE TABLE 字段定义解析器。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public final class DerbyColumnDefinitionParser {

    private static final Pattern NAME = Pattern.compile(
            "^((?:\"(?:[^\"]|\"\")*+\")|(?:\\[[^\\]]*\\])|(?:`[^`]*`)|(?:[^\\s(]+))");

    private static final Pattern DEFAULT = Pattern.compile(
            "\\bDEFAULT\\s+('(?:[^']|'')*+'|\\([^)]*\\)|[^\\s,]+)", Pattern.CASE_INSENSITIVE);

    private static final Pattern CHECK = Pattern.compile(
            "\\bCHECK\\s*\\((.*)\\)", Pattern.CASE_INSENSITIVE);

    private static final Pattern COMMENT = Pattern.compile(
            "\\bCOMMENT\\s+('(?:[^']|'')*+')", Pattern.CASE_INSENSITIVE);

    private static final Pattern GENERATED = Pattern.compile(
            "\\bGENERATED\\s+ALWAYS\\s+AS\\s*\\((.*)\\)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern TABLE_CONSTRAINT = Pattern.compile(
            "^(?:CONSTRAINT\\s+[^\\s]+\\s+)?(?:PRIMARY\\s+KEY|UNIQUE|CHECK|FOREIGN\\s+KEY)\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern TYPE_END = Pattern.compile(
            "\\s+(?:CONSTRAINT|PRIMARY\\s+KEY|NOT\\s+NULL|UNIQUE|DEFAULT|CHECK|COMMENT|GENERATED|REFERENCES)\\b",
            Pattern.CASE_INSENSITIVE);

    // 交替分支与外层量词均使用占有量词，避免未闭合引号/长限定名触发回溯爆栈
    private static final String IDENTIFIER = "(?:\"(?:[^\"]|\"\")*+\"|\\[[^\\]]*+\\]|`[^`]*+`|[^\\s(.]+)";

    private static final String QUALIFIED_IDENTIFIER = IDENTIFIER
            + "(?:\\s*\\.\\s*" + IDENTIFIER + ")*+";

    private static final Pattern CREATE_TABLE = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:(?:GLOBAL|LOCAL)\\s+)?"
                    + "(?:(?:TEMP(?:ORARY)?|CACHED|MEMORY)\\s+)?TABLE\\s+"
                    + "(?:IF\\s+NOT\\s+EXISTS\\s+)?("
                    + QUALIFIED_IDENTIFIER + ")");

    private static final Pattern FOREIGN_KEY = Pattern.compile(
            "(?is)^(?:CONSTRAINT\\s+(" + QUALIFIED_IDENTIFIER + ")\\s+)?FOREIGN\\s+KEY\\s*\\(([^)]*)\\)\\s+"
                    + "REFERENCES\\s+(" + QUALIFIED_IDENTIFIER + ")\\s*(?:\\(([^)]*)\\))?(.*)$");

    private static final Pattern CHECK_CONSTRAINT = Pattern.compile(
            "(?is)^(?:CONSTRAINT\\s+(" + QUALIFIED_IDENTIFIER + ")\\s+)?"
                    + "CHECK\\s*\\((.*)\\)(?:\\s+NOCHECK)?\\s*$");

    /**
     * Derby 未命名 CHECK 的自动约束名（CONSTRAINT_ + 十六进制）。
     * 只有这类自动名的单列 CHECK 才能回填到列属性；显式命名的 CHECK 必须留在检查页签，
     * 否则会被 checksExcludingColumns 当作列级检查过滤掉，从表设计页消失。
     */
    private static final Pattern AUTO_CHECK_NAME = Pattern.compile("(?:CONSTRAINT_[0-9A-F]+|SQL\\d+-[0-9A-F-]+)", Pattern.CASE_INSENSITIVE);

    /**
     * 构造DerbyColumnDefinitionParser实例
     */
    private DerbyColumnDefinitionParser() {
    }

    /**
     * 执行enrich处理
     *
     * @param columns 参数
     * @param createSql 创建SQL
     */
    public static void enrich(List<DerbyColumn> columns, String createSql) {
        if (CollectionUtil.isEmpty(columns) || StringUtil.isBlank(createSql)) {
            return;
        }
        for (String definition : splitDefinitions(body(createSql))) {
            Matcher nameMatcher = NAME.matcher(definition.trim());
            if (!nameMatcher.find()) {
                continue;
            }
            String name = DerbyGeneratorUtil.unquote(nameMatcher.group(1));
            DerbyColumn column = columns.stream()
                    .filter(item -> StringUtil.equalsIgnoreCase(item.getName(), name))
                    .findFirst().orElse(null);
            if (column == null) {
                continue;
            }
            applyDefinition(column, definition);
        }
        enrichColumnChecks(columns, createSql);
    }

    /**
     * 将只引用一个字段的检查约束回填到字段模型。
     *
     * @param columns   字段列表
     * @param createSql CREATE TABLE 定义
     */
    public static void enrichColumnChecks(List<DerbyColumn> columns, String createSql) {
        enrichColumnChecks(columns, checks(createSql));
    }

    /**
     * 将只引用一个字段的检查约束回填到字段模型。
     *
     * @param columns 字段列表
     * @param checks  检查约束列表，通常来自 INFORMATION_SCHEMA
     */
    public static void enrichColumnChecks(List<DerbyColumn> columns, Collection<DerbyCheck> checks) {
        if (CollectionUtil.isEmpty(columns) || CollectionUtil.isEmpty(checks)) {
            return;
        }
        for (DerbyCheck check : checks) {
            // Derby 只把自动命名的单列 CHECK 作为列属性处理；显式命名（如 CK_STATUS）
            // 的检查约束属于表级对象，必须保留在检查页签，不能被回填到列后过滤掉。
            String checkName = check.getName();
            if (StringUtil.isBlank(checkName) || !AUTO_CHECK_NAME.matcher(checkName).matches()) {
                continue;
            }
            List<DerbyColumn> referenced = columns.stream()
                    .filter(column -> referencesColumn(check.getClause(), column.getName()))
                    .toList();
            if (referenced.size() == 1) {
                DerbyColumn column = referenced.getFirst();
                column.setCheck(check.getClause());
                column.setCheckName(check.getName());
            }
        }
    }

    /**
     * 获取不应在字段检查中重复显示的检查约束。
     *
     * @param createSql CREATE TABLE 定义
     * @param columns   字段列表
     * @return 表级检查约束
     */
    public static List<DerbyCheck> checksExcludingColumns(String createSql, List<DerbyColumn> columns) {
        Set<String> columnCheckNames = new java.util.HashSet<>();
        Set<String> columnCheckClauses = new java.util.HashSet<>();
        if (columns != null) {
            for (DerbyColumn column : columns) {
                if (column == null) {
                    continue;
                }
                if (StringUtil.isNotBlank(column.getCheckName())) {
                    columnCheckNames.add(column.getCheckName().toLowerCase(Locale.ROOT));
                }
                if (StringUtil.isNotBlank(column.getCheck())) {
                    columnCheckClauses.add(normalizeCheckClause(column.getCheck()));
                }
            }
        }
        return checks(createSql).stream()
                .filter(check -> !columnCheckNames.contains(
                        StringUtil.blankToDefault(check.getName(), "").toLowerCase(Locale.ROOT)))
                // showCreate 会去掉系统自动生成的约束名，解析后只能按检查条件匹配已回填的列级 CHECK
                .filter(check -> !columnCheckClauses.contains(normalizeCheckClause(check.getClause())))
                .toList();
    }

    /**
     * 归一化检查条件，用于匹配同一约束在 showCreate 与字段属性中的文本。
     *
     * @param clause 检查条件
     * @return 归一化结果
     */
    private static String normalizeCheckClause(String clause) {
        return clause == null ? "" : clause.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    /**
     * 判断是否references列
     *
     * @param clause 参数
     * @param columnName 列名称
     * @return 是否满足条件
     */
    private static boolean referencesColumn(String clause, String columnName) {
        if (StringUtil.isBlank(clause) || StringUtil.isBlank(columnName)) {
            return false;
        }
        return Pattern.compile("(?i)(?<![\\w$])\"?\\Q" + columnName
                + "\\E\"?(?![\\w$])").matcher(clause).find();
    }

    /**
     * 解析单行字段定义。
     *
     * @param definition 字段定义
     * @return Derby 字段
     */
    public static DerbyColumn parseColumn(String definition) {
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Derby column definition is empty");
        }
        Matcher nameMatcher = NAME.matcher(definition.trim());
        if (!nameMatcher.find()) {
            throw new IllegalArgumentException("Invalid Derby column definition: " + definition);
        }
        DerbyColumn column = new DerbyColumn();
        column.setName(DerbyGeneratorUtil.unquote(nameMatcher.group(1)));
        String rest = definition.trim().substring(nameMatcher.end()).trim();
        String type = "";
        if (StringUtil.isNotBlank(rest)) {
            Matcher endMatcher = TYPE_END.matcher(" " + rest);
            int end = endMatcher.find() ? endMatcher.start() : rest.length();
            type = rest.substring(0, Math.min(end, rest.length())).trim();
        }
        column.setType(type);
        column.setSize(ShellDerbyColumnUtil.parseSize(type));
        column.setDigits(ShellDerbyColumnUtil.parseDigits(type));
        column.setPrimaryKey(Pattern.compile("\\bPRIMARY\\s+KEY\\b", Pattern.CASE_INSENSITIVE)
                .matcher(definition).find());
        column.setNullable(!Pattern.compile("\\bNOT\\s+NULL\\b", Pattern.CASE_INSENSITIVE)
                .matcher(definition).find());
        applyDefinition(column, definition);
        return column;
    }

    /**
     * 应用Definition
     *
     * @param column 列
     * @param definition 参数
     */
    private static void applyDefinition(DerbyColumn column, String definition) {
        String upper = definition.toUpperCase(Locale.ROOT);
        column.setAutoIncrement(upper.contains("IDENTITY"));
        column.setUnique(containsWord(upper, "UNIQUE"));
        String defaultValue = defaultValue(definition);
        if (defaultValue != null) {
            column.setDefaultValue(defaultValue);
        }
        column.setCheck(match(CHECK, definition));
        String comment = match(COMMENT, definition);
        if (comment != null) {
            column.setComment(sqlLiteral(comment));
        }
        Matcher generated = GENERATED.matcher(definition.trim());
        if (generated.find()) {
            column.setGenerated(true);
            column.setGeneratedExpression(generated.group(1).trim());
        }
    }

    /**
     * 提取 CREATE TABLE 中的表级约束。
     *
     * @param createSql CREATE TABLE SQL
     * @return 表级约束
     */
    public static String tableConstraints(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return null;
        }
        List<String> constraints = splitDefinitions(body(createSql)).stream()
                .map(String::trim)
                .filter(definition -> TABLE_CONSTRAINT.matcher(definition).find())
                .toList();
        return constraints.isEmpty() ? null : String.join(",\n", constraints);
    }

    /**
     * 判断是否为表Constraint
     *
     * @param definition 参数
     * @return 是否满足条件
     */
    public static boolean isTableConstraint(String definition) {
        return definition != null && TABLE_CONSTRAINT.matcher(definition.trim()).find();
    }

    /**
     * 判断是否为Foreign键Constraint
     *
     * @param definition 参数
     * @return 是否满足条件
     */
    public static boolean isForeignKeyConstraint(String definition) {
        return definition != null && Pattern.compile("(?is)^(?:CONSTRAINT\\s+" + IDENTIFIER
                + "\\s+)?FOREIGN\\s+KEY\\b").matcher(definition.trim()).find();
    }

    /**
     * 判断是否为CheckConstraint
     *
     * @param definition 参数
     * @return 是否满足条件
     */
    public static boolean isCheckConstraint(String definition) {
        return definition != null && Pattern.compile("(?is)^(?:CONSTRAINT\\s+" + IDENTIFIER
                + "\\s+)?CHECK\\s*\\(").matcher(definition.trim()).find();
    }

    /**
     * 替换 CREATE TABLE 的目标模式和表名，保留字段及约束定义。
     *
     * @param createSql CREATE TABLE 定义
     * @param schema    目标模式
     * @param tableName 目标表名
     * @return 替换后的定义
     */
    public static String requalifyTable(String createSql, String schema, String tableName) {
        if (StringUtil.isBlank(createSql)) {
            return createSql;
        }
        Matcher matcher = CREATE_TABLE.matcher(createSql);
        if (!matcher.find()) {
            return createSql;
        }
        return createSql.substring(0, matcher.start(1))
                + DerbyGeneratorUtil.qualified(schema, tableName)
                + createSql.substring(matcher.end(1));
    }

    /**
     * 移除表级外键定义，用于 dump/传输时先创建全部表再补外键。
     *
     * @param createSql CREATE TABLE 定义
     * @return 不含外键的 CREATE TABLE 定义
     */
    public static String withoutForeignKeys(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return createSql;
        }
        int start = createSql.indexOf('(');
        int end = createSql.lastIndexOf(')');
        if (start < 0 || end <= start) {
            return createSql;
        }
        List<String> definitions = splitDefinitions(createSql.substring(start + 1, end)).stream()
                .map(String::trim)
                .filter(definition -> !isForeignKeyConstraint(definition))
                .toList();
        return createSql.substring(0, start + 1) + "\n    "
                + String.join(",\n    ", definitions)
                + createSql.substring(end);
    }

    /**
     * 移除一个约束定义中的约束名。Derby 约束名在 schema 内全局唯一，克隆表时必须重新生成。
     *
     * @param definition 参数
     */
    public static String withoutConstraintName(String definition) {
        if (StringUtil.isBlank(definition)) {
            return definition;
        }
        return definition.replaceFirst(
                "(?is)^\\s*CONSTRAINT\\s+(?:\"(?:[^\"]|\"\")*+\"|`[^`]*+`|\\[[^\\]]*+\\]|[^\\s]+)\\s+",
                "");
    }

    /**
     * 移除一组表约束中的约束名。
     *
     * @param constraints 参数
     */
    public static String withoutConstraintNames(String constraints) {
        if (StringUtil.isBlank(constraints)) {
            return constraints;
        }
        return splitDefinitions(constraints).stream()
                .map(DerbyColumnDefinitionParser::withoutConstraintName)
                .collect(java.util.stream.Collectors.joining(",\n"));
    }

    /**
     * 获取除外键和表检查外的约束，用于设计器保留主键、唯一等高级约束。
     *
     * @param createSql 创建SQL
     */
    public static String baseTableConstraints(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return null;
        }
        List<String> constraints = splitDefinitions(body(createSql)).stream()
                .map(String::trim)
                .filter(DerbyColumnDefinitionParser::isTableConstraint)
                // 主键由字段网格维护，避免保存时生成重复主键定义
                .filter(definition -> !Pattern.compile("\\bPRIMARY\\s+KEY\\b",
                        Pattern.CASE_INSENSITIVE).matcher(definition).find())
                .filter(definition -> !isForeignKeyConstraint(definition))
                .filter(definition -> !isCheckConstraint(definition))
                .toList();
        return constraints.isEmpty() ? null : String.join(",\n", constraints);
    }

    /**
     * 移除已经由字段内联 UNIQUE 表达的单列唯一约束。
     * <p>
     * 克隆表时字段来自 selectColumns，单列唯一约束会标记为字段 unique 并内联输出；
     * 如果同时保留 showCreate 解析出的表级 UNIQUE (col)，CREATE TABLE 会出现两个同列唯一约束，
     * Derby 直接报 Constraints have the same set of columns, which is not allowed。
     *
     * @param constraints 表级约束
     * @param columns     字段列表
     * @return 过滤后的约束
     */
    public static String withoutColumnUniqueConstraints(String constraints, Collection<DerbyColumn> columns) {
        if (StringUtil.isBlank(constraints)) {
            return constraints;
        }
        Set<String> uniqueColumns = new HashSet<>();
        if (columns != null) {
            for (DerbyColumn column : columns) {
                if (column != null && column.isUnique() && StringUtil.isNotBlank(column.getName())) {
                    uniqueColumns.add(column.getName().toUpperCase(Locale.ROOT));
                }
            }
        }
        if (uniqueColumns.isEmpty()) {
            return constraints;
        }
        Pattern singleUnique = Pattern.compile(
                "(?is)^UNIQUE\\s*\\(\\s*(" + IDENTIFIER + ")\\s*\\)$");
        List<String> kept = new ArrayList<>();
        for (String definition : splitDefinitions(constraints)) {
            String trimmed = definition.trim();
            Matcher matcher = singleUnique.matcher(trimmed);
            if (matcher.find()
                    && uniqueColumns.contains(DerbyGeneratorUtil.unquote(matcher.group(1)).toUpperCase(Locale.ROOT))) {
                continue;
            }
            if (!trimmed.isEmpty()) {
                kept.add(trimmed);
            }
        }
        return String.join(",\n", kept);
    }

    /**
     * 获取foreignKeys
     *
     * @param createSql 创建SQL
     * @return 结果集合
     */
    public static List<DerbyForeignKey> foreignKeys(String createSql) {
        List<DerbyForeignKey> foreignKeys = new ArrayList<>();
        if (StringUtil.isBlank(createSql)) {
            return foreignKeys;
        }
        String tableName = tableName(createSql);
        int index = 0;
        for (String definition : splitDefinitions(body(createSql))) {
            Matcher matcher = FOREIGN_KEY.matcher(definition.trim());
            if (!matcher.find()) {
                continue;
            }
            index++;
            DerbyForeignKey foreignKey = new DerbyForeignKey();
            String name = matcher.group(1);
            foreignKey.setName(StringUtil.isBlank(name)
                    ? "fk_" + tableName + "_" + index : lastIdentifier(name));
            foreignKey.setColumns(splitIdentifiers(matcher.group(2)));
            String referencedTable = matcher.group(3);
            // 引用表带模式时保留模式，供设计页字段下拉与 DDL 重建使用；
            // 未带模式时留空，由 ShellDerbyClient 回退到当前表所在模式。
            foreignKey.setReferencedDatabase(firstIdentifier(referencedTable));
            foreignKey.setReferencedTable(lastIdentifier(referencedTable));
            foreignKey.setReferencedColumns(splitIdentifiers(matcher.group(4)));
            String actions = StringUtil.blankToDefault(matcher.group(5), "");
            Matcher deleteMatcher = Pattern.compile("(?i)ON\\s+DELETE\\s+(NO\\s+ACTION|RESTRICT|CASCADE|SET\\s+NULL|SET\\s+DEFAULT)")
                    .matcher(actions);
            Matcher updateMatcher = Pattern.compile("(?i)ON\\s+UPDATE\\s+(NO\\s+ACTION|RESTRICT|CASCADE|SET\\s+NULL|SET\\s+DEFAULT)")
                    .matcher(actions);
            // Derby SCRIPT NODATA 对默认的 NO ACTION 不输出子句；解析器必须回填真实默认，
            // 否则设计页下拉会用首项 CASCADE 回显并在再次保存时改掉库中外键。
            foreignKey.setDeletePolicy(StringUtil.blankToDefault(
                    referentialAction(deleteMatcher), "NO ACTION"));
            foreignKey.setUpdatePolicy(StringUtil.blankToDefault(
                    referentialAction(updateMatcher), "NO ACTION"));
            foreignKeys.add(foreignKey);
        }
        return foreignKeys;
    }

    /**
     * 归一化引用动作：显式动作大写、连续空白压缩为单空格，未声明返回 null。
     *
     * @param matcher 动作匹配器
     * @return 动作字符串或 null
     */
    private static String referentialAction(Matcher matcher) {
        if (matcher == null || !matcher.find()) {
            return null;
        }
        return matcher.group(1).replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    /**
     * 获取checks
     *
     * @param createSql 创建SQL
     * @return 结果集合
     */
    public static List<DerbyCheck> checks(String createSql) {
        List<DerbyCheck> checks = new ArrayList<>();
        if (StringUtil.isBlank(createSql)) {
            return checks;
        }
        String tableName = tableName(createSql);
        int index = 0;
        for (String definition : splitDefinitions(body(createSql))) {
            Matcher matcher = CHECK_CONSTRAINT.matcher(definition.trim());
            if (!matcher.find()) {
                continue;
            }
            index++;
            DerbyCheck check = new DerbyCheck();
            String name = matcher.group(1);
            check.setName(StringUtil.isBlank(name)
                    ? "check_" + tableName + "_" + index : lastIdentifier(name));
            check.setClause(matcher.group(2).trim());
            checks.add(check);
        }
        return checks;
    }

    /**
     * 获取表名称
     *
     * @param createSql 创建SQL
     * @return 结果字符串
     */
    private static String tableName(String createSql) {
        Matcher matcher = CREATE_TABLE.matcher(createSql);
        return matcher.find() ? lastIdentifier(matcher.group(1)) : "table";
    }

    /**
     * 获取lastIdentifier
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String lastIdentifier(String value) {
        if (StringUtil.isBlank(value)) {
            return value;
        }
        int start = 0;
        char quote = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (quote == 0) {
                if (current == '"' || current == '`' || current == '[') {
                    quote = current == '[' ? ']' : current;
                } else if (current == '.') {
                    start = index + 1;
                }
            } else if (current == quote) {
                if (current != ']' && index + 1 < value.length()
                        && value.charAt(index + 1) == quote) {
                    index++;
                } else {
                    quote = 0;
                }
            }
        }
        return DerbyGeneratorUtil.unquote(value.substring(start).trim());
    }

    /**
     * 获取限定名的第一段（模式名）。
     *
     * <p>只取引号外第一个点之前的内容；未限定时返回 null。
     * 例如 {@code "DEMO"."PARENT"} 返回 {@code DEMO}，{@code PARENT} 返回 null。</p>
     *
     * @param value 限定名
     * @return 模式名，未限定时返回 null
     */
    private static String firstIdentifier(String value) {
        if (StringUtil.isBlank(value)) {
            return null;
        }
        char quote = 0;
        for (int index = 0; index < value.length(); index++) {
            char current = value.charAt(index);
            if (quote == 0) {
                if (current == '"' || current == '`' || current == '[') {
                    quote = current == '[' ? ']' : current;
                } else if (current == '.') {
                    return DerbyGeneratorUtil.unquote(value.substring(0, index).trim());
                }
            } else if (current == quote) {
                if (current != ']' && index + 1 < value.length()
                        && value.charAt(index + 1) == quote) {
                    index++;
                } else {
                    quote = 0;
                }
            }
        }
        return null;
    }

    /**
     * 拆分Identifiers
     *
     * @param value 值
     * @return 结果字符串
     */
    private static List<String> splitIdentifiers(String value) {
        List<String> identifiers = new ArrayList<>();
        if (StringUtil.isBlank(value)) {
            return identifiers;
        }
        for (String item : value.split("\\s*,\\s*")) {
            if (StringUtil.isNotBlank(item)) {
                identifiers.add(DerbyGeneratorUtil.unquote(item.trim()));
            }
        }
        return identifiers;
    }

    /**
     * 获取内容
     *
     * @param createSql 创建SQL
     * @return 结果字符串
     */
    private static String body(String createSql) {
        int start = createSql.indexOf('(');
        int end = createSql.lastIndexOf(')');
        return start >= 0 && end > start ? createSql.substring(start + 1, end) : createSql;
    }

    /**
     * 拆分Definitions
     *
     * @param body 内容
     * @return 结果字符串
     */
    private static List<String> splitDefinitions(String body) {
        List<String> definitions = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int index = 0; index < body.length(); index++) {
            char value = body.charAt(index);
            if (quote != 0) {
                current.append(value);
                if (value == quote) {
                    if (index + 1 < body.length() && body.charAt(index + 1) == quote) {
                        current.append(body.charAt(++index));
                    } else {
                        quote = 0;
                    }
                }
                continue;
            }
            if (value == '\'' || value == '"' || value == '`') {
                quote = value;
                current.append(value);
            } else if (value == '[') {
                quote = ']';
                current.append(value);
            } else if (value == '(') {
                depth++;
                current.append(value);
            } else if (value == ')') {
                depth--;
                current.append(value);
            } else if (value == ',' && depth == 0) {
                definitions.add(current.toString());
                current.setLength(0);
            } else {
                current.append(value);
            }
        }
        if (!current.toString().isBlank()) {
            definitions.add(current.toString());
        }
        return definitions;
    }

    /**
     * 判断是否包含Word
     *
     * @param value 值
     * @param word 参数
     * @return 是否满足条件
     */
    private static boolean containsWord(String value, String word) {
        return Pattern.compile("\\b" + word + "\\b").matcher(value).find();
    }

    /**
     * 匹配
     *
     * @param pattern 模式
     * @param value 值
     * @return 结果字符串
     */
    private static String match(Pattern pattern, String value) {
        Matcher matcher = pattern.matcher(value);
        return matcher.find() ? matcher.group(1) : null;
    }

    /**
     * 提取真正的默认值，跳过 IDENTITY 定义中的 BY DEFAULT。
     *
     * @param definition 参数
     */
    private static String defaultValue(String definition) {
        Matcher matcher = DEFAULT.matcher(definition);
        while (matcher.find()) {
            String prefix = definition.substring(0, matcher.start()).stripTrailing();
            if (prefix.toUpperCase(Locale.ROOT).endsWith(" BY")
                    || prefix.equalsIgnoreCase("BY")) {
                continue;
            }
            return matcher.group(1);
        }
        return null;
    }

    /**
     * 去掉 SQL 单引号字面量外层引号，并还原转义的单引号。
     *
     * @param value 值
     */
    private static String sqlLiteral(String value) {
        if (StringUtil.isBlank(value)) {
            return value;
        }
        String result = value.trim();
        if (result.length() >= 2 && result.charAt(0) == '\''
                && result.charAt(result.length() - 1) == '\'') {
            return result.substring(1, result.length() - 1).replace("''", "'");
        }
        return result;
    }
}
