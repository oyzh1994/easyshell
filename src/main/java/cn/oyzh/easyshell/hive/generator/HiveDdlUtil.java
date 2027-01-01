package cn.oyzh.easyshell.hive.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hive DDL 工具。
 * <p>
 * 覆盖 Hive 专用建表/改表/视图语法：反引号标识符、外部表（EXTERNAL）、存储格式（STORED AS）、
 * 分区列（PARTITIONED BY）、存储位置（LOCATION）与表属性（TBLPROPERTIES）。
 * Hive 的列定义顺序为 {@code col type [DEFAULT expr] [COMMENT '..']}（COMMENT 不能写在 DEFAULT 前），
 * 不支持 RENAME COLUMN / DROP COLUMN，删列通过 {@code REPLACE COLUMNS} 完整重写列清单。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class HiveDdlUtil {

    private static final Pattern DEFAULT_PATTERN = Pattern.compile(
            "(?i)ALTER\\s+TABLE\\s+\\S+\\s+(?:CHANGE|ADD)\\s+(?:COLUMN\\s+)?(.+)$");

    private static final Pattern CHANGE_DEFAULT_PATTERN = Pattern.compile(
            "(?i)^`?([^`\\s]+)`?\\s+`?([^`\\s]+)`?\\s+.*?\\bDEFAULT\\b\\s+(.*?)\\s+"
                    + "(?:ENABLE|DISABLE|RELY|NOVALIDATE|$).*$");

    /**
     * 私有构造，禁止实例化
     */
    private HiveDdlUtil() {
    }

    /**
     * 包装标识符
     *
     * @param name 名称
     * @return 包装后的名称
     */
    public static String quote(String name) {
        return ShellHiveHelper.quote(name);
    }

    /**
     * 包装限定名
     *
     * @param database 数据库
     * @param name     对象名
     * @return 限定名
     */
    public static String qualify(String database, String name) {
        return ShellHiveHelper.qualify(database, name);
    }

    /**
     * 字符串字面量
     *
     * @param value 字符串
     * @return 字面量
     */
    public static String literal(String value) {
        return ShellHiveHelper.stringLiteral(value);
    }

    /**
     * 校验名称非空
     *
     * @param name 名称
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Hive object name is empty");
        }
    }

    /**
     * 去除定义尾部分号
     *
     * @param definition 定义
     * @return 处理后的定义
     */
    public static String stripSemicolon(String definition) {
        if (definition == null) {
            return null;
        }
        String value = definition.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }

    /**
     * 解析表属性文本（每行 key=value，跳过空行与 # 注释行）
     *
     * @param text 表属性文本
     * @return 有序键值对
     */
    public static Map<String, String> parseTblProperties(String text) {
        Map<String, String> properties = new LinkedHashMap<>();
        if (StringUtil.isBlank(text)) {
            return properties;
        }
        for (String line : text.split("\\r?\\n")) {
            String item = line.trim();
            if (item.isEmpty() || item.startsWith("#")) {
                continue;
            }
            int index = item.indexOf('=');
            if (index <= 0) {
                continue;
            }
            String key = item.substring(0, index).trim();
            String value = item.substring(index + 1).trim();
            if (key.length() >= 2 && ((key.startsWith("'") && key.endsWith("'"))
                    || (key.startsWith("\"") && key.endsWith("\"")))) {
                key = key.substring(1, key.length() - 1);
            }
            if (value.length() >= 2 && ((value.startsWith("'") && value.endsWith("'"))
                    || (value.startsWith("\"") && value.endsWith("\"")))) {
                value = value.substring(1, value.length() - 1);
            }
            if (StringUtil.isNotBlank(key)) {
                properties.put(key, value);
            }
        }
        return properties;
    }

    /**
     * 格式化表属性文本（每行 key=value）
     *
     * @param properties 键值对
     * @return 文本
     */
    public static String formatTblProperties(Map<String, String> properties) {
        if (properties == null || properties.isEmpty()) {
            return "";
        }
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            lines.add(entry.getKey() + "=" + StringUtil.blankToDefault(entry.getValue(), ""));
        }
        return String.join("\n", lines);
    }

    /**
     * 生成 TBLPROPERTIES 子句
     *
     * @param properties 键值对
     * @return 子句；空返回空串
     */
    public static String tblPropertiesClause(Map<String, String> properties) {
        if (properties == null || properties.isEmpty()) {
            return "";
        }
        List<String> items = new ArrayList<>();
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            items.add(literal(entry.getKey()) + "=" + literal(StringUtil.blankToDefault(entry.getValue(), "")));
        }
        return "TBLPROPERTIES (" + String.join(", ", items) + ")";
    }

    /**
     * 存储格式规范化
     *
     * @param storedAs 存储格式
     * @return 规范化后的存储格式，未设置返回 null
     */
    public static String normalizeStorageFormat(String storedAs) {
        if (StringUtil.isBlank(storedAs)) {
            return null;
        }
        String value = storedAs.trim().toUpperCase(Locale.ROOT);
        if (ShellHiveHelper.STORAGE_FORMATS.contains(value)) {
            return value;
        }
        throw new ShellException("Unsupported Hive storage format: " + storedAs);
    }

    /**
     * 根据 SerDe 与 InputFormat 类名推导存储格式
     *
     * @param serde        SerDe 类名
     * @param inputFormat  InputFormat 类名
     * @return 存储格式（未识别返回 null）
     */
    public static String storageFormatOf(String serde, String inputFormat) {
        String serdeText = StringUtil.blankToDefault(serde, "").toLowerCase(Locale.ROOT);
        String inputText = StringUtil.blankToDefault(inputFormat, "").toLowerCase(Locale.ROOT);
        if (serdeText.contains("jsonserde") || inputText.contains("jsoninputformat")) {
            return "JSONFILE";
        }
        if (serdeText.contains("avro") || inputText.contains("avro")) {
            return "AVRO";
        }
        if (serdeText.contains("orc") || inputText.contains("orc")) {
            return "ORC";
        }
        if (serdeText.contains("parquet") || inputText.contains("parquet")) {
            return "PARQUET";
        }
        if (inputText.contains("sequencefile") || serdeText.contains("sequencefile")) {
            return "SEQUENCEFILE";
        }
        if (inputText.contains("rcfile") || serdeText.contains("rcfile")) {
            return "RCFILE";
        }
        if (inputText.contains("textinputformat") || serdeText.contains("lazysimpleserde")) {
            return "TEXTFILE";
        }
        return null;
    }

    /**
     * 字段 DDL 类型
     *
     * @param column 字段
     * @return 类型 SQL
     */
    public static String ddlType(DBColumn column) {
        return ShellHiveColumnUtil.toDdlType(column);
    }

    /**
     * 生成字段定义 SQL
     *
     * @param column       字段
     * @param allowDefault 是否允许 DEFAULT 子句
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column, boolean allowDefault) {
        if (column == null) {
            return null;
        }
        StringBuilder sql = new StringBuilder(quote(column.getName())).append(' ').append(ddlType(column));
        if (allowDefault && column.supportDefaultValue()) {
            String defaultValue = column.getDefaultValueString();
            if (StringUtil.isNotBlank(defaultValue)) {
                sql.append(" DEFAULT ").append(defaultValue.trim());
            }
        }
        if (StringUtil.isNotBlank(column.getComment())) {
            sql.append(" COMMENT ").append(literal(column.getComment()));
        }
        return sql.toString();
    }

    /**
     * 过滤有效字段
     *
     * @param columns 字段集合
     * @return 有效字段
     */
    public static List<DBColumn> effectiveColumns(Collection<? extends DBColumn> columns) {
        List<DBColumn> list = new ArrayList<>();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column != null && !column.isDeleted() && StringUtil.isNotBlank(column.getName())) {
                    list.add(column);
                }
            }
        }
        return list;
    }

    /**
     * 是否为分区列
     *
     * @param column 字段
     * @return 结果
     */
    public static boolean isPartitionColumn(DBColumn column) {
        return column instanceof HiveColumn hiveColumn && hiveColumn.isPartition();
    }

    /**
     * 生成建表 SQL（不含结尾分号）
     *
     * @param database 数据库
     * @param name     表名
     * @param columns  字段集合
     * @param table    表模型（可为空）
     * @return SQL
     */
    public static String createTableSql(String database, String name,
                                        Collection<? extends DBColumn> columns, HiveTable table) {
        requireName(name);
        List<DBColumn> effective = effectiveColumns(columns);
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("Hive table requires at least one column");
        }
        List<String> normalDefinitions = new ArrayList<>();
        List<String> partitionDefinitions = new ArrayList<>();
        for (DBColumn column : effective) {
            requireName(column.getName());
            if (isPartitionColumn(column)) {
                partitionDefinitions.add("    " + columnDefinition(column, false));
            } else {
                normalDefinitions.add("    " + columnDefinition(column, true));
            }
        }
        boolean external = table != null && table.isExternal();
        StringBuilder sql = new StringBuilder("CREATE ");
        if (external) {
            sql.append("EXTERNAL ");
        }
        sql.append("TABLE ").append(qualify(database, name)).append(" (\n")
                .append(String.join(",\n", normalDefinitions)).append("\n)");
        if (table != null && StringUtil.isNotBlank(table.getComment())) {
            sql.append("\nCOMMENT ").append(literal(table.getComment()));
        }
        if (!partitionDefinitions.isEmpty()) {
            sql.append("\nPARTITIONED BY (\n")
                    .append(String.join(",\n", partitionDefinitions)).append("\n)");
        }
        if (table != null) {
            String format = normalizeStorageFormat(table.getStoredAs());
            if (format != null) {
                sql.append("\nSTORED AS ").append(format);
            }
            if (StringUtil.isNotBlank(table.getLocation())) {
                sql.append("\nLOCATION ").append(literal(table.getLocation()));
            }
            Map<String, String> properties = parseTblProperties(table.getTblProperties());
            properties.remove("comment");
            String clause = tblPropertiesClause(properties);
            if (StringUtil.isNotBlank(clause)) {
                sql.append("\n").append(clause);
            }
        }
        return sql.toString();
    }

    /**
     * 生成创建视图 SQL（不含结尾分号）
     *
     * @param database   数据库
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String createViewSql(String database, String name, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Hive view definition is empty");
        }
        return "CREATE VIEW " + qualify(database, name) + " AS\n" + stripSemicolon(definition);
    }

    /**
     * 生成替换视图 SQL（不含结尾分号）
     *
     * @param database   数据库
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String replaceViewSql(String database, String name, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Hive view definition is empty");
        }
        return "CREATE OR REPLACE VIEW " + qualify(database, name) + " AS\n" + stripSemicolon(definition);
    }

    /**
     * 生成修改表语句列表。
     *
     * @param database     数据库
     * @param originalName 原表名
     * @param newName      目标表名
     * @param columns      当前字段集合
     * @param current      当前表模型
     * @param original     原始表模型（可为空）
     * @return ALTER 语句列表（不含结尾分号）
     */
    public static List<String> alterTableStatements(String database, String originalName, String newName,
                                                    Collection<? extends DBColumn> columns,
                                                    HiveTable current, HiveTable original) {
        List<String> statements = new ArrayList<>();
        String table = qualify(database, originalName);
        if (current != null && original != null) {
            if (StringUtil.isNotBlank(current.getStoredAs()) && StringUtil.isNotBlank(original.getStoredAs())
                    && !StringUtil.equalsIgnoreCase(current.getStoredAs().trim(), original.getStoredAs().trim())) {
                throw new ShellException("Hive does not support altering storage format with ALTER TABLE");
            }
            if (current.isExternal() != original.isExternal()) {
                throw new ShellException("Hive does not support converting between managed and external tables");
            }
            if (!StringUtil.equals(StringUtil.blankToDefault(current.getLocation(), ""),
                    StringUtil.blankToDefault(original.getLocation(), ""))) {
                throw new ShellException("Hive does not support altering table location with ALTER TABLE");
            }
        }
        List<DBColumn> effective = new ArrayList<>();
        boolean hasDeleted = false;
        boolean hasCreated = false;
        List<String> addedDefinitions = new ArrayList<>();
        List<String> changeStatements = new ArrayList<>();
        for (DBColumn column : columns == null ? List.<DBColumn>of() : columns) {
            if (column == null) {
                continue;
            }
            if (column.isDeleted()) {
                if (!column.isCreated()) {
                    hasDeleted = true;
                }
                continue;
            }
            effective.add(column);
            if (column.isCreated()) {
                if (isPartitionColumn(column)) {
                    throw new ShellException("Hive does not support adding partition columns with ALTER TABLE");
                }
                hasCreated = true;
                addedDefinitions.add("    " + columnDefinition(column, true));
                continue;
            }
            if (isPartitionColumn(column) && ((HiveColumn) column).isPartitionChanged()) {
                throw new ShellException("Hive does not support changing partition columns with ALTER TABLE");
            }
            if (isPartitionColumn(column)) {
                // 分区列不支持 ALTER CHANGE，跳过常规变更比对
                continue;
            }
            String columnName = column.getName();
            String originalColumn = StringUtil.blankToDefault(column.originalName(), columnName);
            String targetType = ddlType(column);
            boolean renamed = StringUtil.isNotBlank(originalColumn) && !StringUtil.equals(originalColumn, columnName);
            boolean typeChanged = isTypeChanged(column, targetType);
            boolean commentChanged = isCommentChanged(column);
            boolean defaultValueChanged = isDefaultValueChanged(column);
            if (renamed || typeChanged || commentChanged || defaultValueChanged) {
                StringBuilder change = new StringBuilder("ALTER TABLE ").append(table)
                        .append(" CHANGE COLUMN ").append(quote(originalColumn))
                        .append(" ").append(quote(columnName)).append(" ").append(targetType);
                if (defaultValueChanged && column.supportDefaultValue()) {
                    String defaultValue = column.getDefaultValueString();
                    if (StringUtil.isNotBlank(defaultValue)) {
                        change.append(" DEFAULT ").append(defaultValue.trim());
                    }
                }
                if (StringUtil.isNotBlank(column.getComment())) {
                    change.append(" COMMENT ").append(literal(column.getComment()));
                } else if (commentChanged) {
                    change.append(" COMMENT ''");
                }
                changeStatements.add(change.toString());
            }
        }
        if (hasDeleted) {
            List<String> definitions = new ArrayList<>();
            for (DBColumn column : effective) {
                if (isPartitionColumn(column)) {
                    continue;
                }
                definitions.add("    " + columnDefinition(column, true));
            }
            statements.add("ALTER TABLE " + table + " REPLACE COLUMNS (\n"
                    + String.join(",\n", definitions) + "\n)");
        } else {
            statements.addAll(changeStatements);
            if (hasCreated && !addedDefinitions.isEmpty()) {
                statements.add("ALTER TABLE " + table + " ADD COLUMNS (\n"
                        + String.join(",\n", addedDefinitions) + "\n)");
            }
        }
        if (current != null) {
            String oldComment = original == null ? null : original.getComment();
            String newComment = current.getComment();
            boolean commentChanged = original != null && (Boolean.TRUE.equals(current.changedFlag().get("comment"))
                    || !StringUtil.equals(StringUtil.blankToDefault(oldComment, ""),
                    StringUtil.blankToDefault(newComment, "")));
            if (original != null && commentChanged) {
                statements.add("ALTER TABLE " + table + " SET TBLPROPERTIES ('comment'="
                        + literal(StringUtil.blankToDefault(newComment, "")) + ")");
            }
            Map<String, String> oldProperties = original == null
                    ? Map.of() : parseTblProperties(original.getTblProperties());
            Map<String, String> newProperties = parseTblProperties(current.getTblProperties());
            oldProperties.remove("comment");
            newProperties.remove("comment");
            Map<String, String> setProperties = new LinkedHashMap<>();
            List<String> unsetProperties = new ArrayList<>();
            for (Map.Entry<String, String> entry : newProperties.entrySet()) {
                if (!oldProperties.containsKey(entry.getKey())
                        || !StringUtil.equals(oldProperties.get(entry.getKey()), entry.getValue())) {
                    setProperties.put(entry.getKey(), entry.getValue());
                }
            }
            for (String key : oldProperties.keySet()) {
                if (!newProperties.containsKey(key)) {
                    unsetProperties.add(key);
                }
            }
            if (!setProperties.isEmpty()) {
                statements.add("ALTER TABLE " + table + " SET " + tblPropertiesClause(setProperties));
            }
            if (!unsetProperties.isEmpty()) {
                List<String> keys = new ArrayList<>();
                for (String key : unsetProperties) {
                    keys.add(literal(key));
                }
                statements.add("ALTER TABLE " + table + " UNSET TBLPROPERTIES (" + String.join(", ", keys) + ")");
            }
        }
        if (StringUtil.isNotBlank(newName) && !StringUtil.equalsIgnoreCase(newName, originalName)) {
            statements.add("ALTER TABLE " + table + " RENAME TO " + qualify(database, newName));
        }
        return statements;
    }

    private static boolean isTypeChanged(DBColumn column, String targetType) {
        String originalType = column.getTypeOriginal();
        if (StringUtil.isBlank(originalType)) {
            return false;
        }
        String originalBase = ShellHiveColumnUtil.normalizeType(originalType);
        String targetBase = ShellHiveColumnUtil.normalizeType(targetType);
        if (!originalBase.equals(targetBase)) {
            return true;
        }
        if (ShellHiveColumnUtil.isComplexType(originalBase)) {
            return false;
        }
        if (!Objects.equals(column.getSize(), column.getSizeOriginal())) {
            return true;
        }
        return !Objects.equals(column.getDigits(), column.getDigitsOriginal());
    }

    private static boolean isCommentChanged(DBColumn column) {
        return !StringUtil.equals(StringUtil.blankToDefault(column.getComment(), ""),
                StringUtil.blankToDefault(column.originalComment(), ""));
    }

    private static boolean isDefaultValueChanged(DBColumn column) {
        return !StringUtil.equals(StringUtil.blankToDefault(column.getDefaultValueString(), ""),
                StringUtil.blankToDefault(column.getOriginalDataString("defaultValue"), ""));
    }

    private static String normalizeCompareType(String type) {
        if (type == null) {
            return "";
        }
        String value = type.trim();
        String base = ShellHiveColumnUtil.normalizeType(value);
        if (ShellHiveColumnUtil.isComplexType(base)) {
            return value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        }
        Integer size = ShellHiveColumnUtil.parseSize(value);
        Integer digits = ShellHiveColumnUtil.parseDigits(value);
        if (size != null && digits != null) {
            return base + "(" + size + "," + digits + ")";
        }
        if (size != null) {
            return base + "(" + size + ")";
        }
        return base;
    }

    /**
     * 从 SHOW CREATE TABLE 语句解析列默认值
     * <p>
     * Hive 4 在 SHOW CREATE TABLE 末尾输出
     * {@code ALTER TABLE t CHANGE COLUMN a a int CONSTRAINT DEFAULT 7 ENABLE NOVALIDATE RELY;}。
     *
     * @param showCreate SHOW CREATE TABLE 结果
     * @return 字段名到默认值表达式的映射
     */
    public static Map<String, String> parseDefaultsFromShowCreate(String showCreate) {
        Map<String, String> defaults = new LinkedHashMap<>();
        if (StringUtil.isBlank(showCreate)) {
            return defaults;
        }
        for (String line : showCreate.split("\\r?\\n")) {
            String item = line.trim();
            if (item.endsWith(";")) {
                item = item.substring(0, item.length() - 1).trim();
            }
            Matcher matcher = DEFAULT_PATTERN.matcher(item);
            if (!matcher.matches()) {
                continue;
            }
            Matcher changes = CHANGE_DEFAULT_PATTERN.matcher(matcher.group(1));
            if (!changes.matches()) {
                continue;
            }
            String columnName = changes.group(2);
            String value = changes.group(3).trim();
            String constraintMatcher = value.replaceAll("(?i)\\s+(ENABLE|DISABLE|RELY|NOVALIDATE).*$", "").trim();
            defaults.put(columnName, unquoteLiteral(constraintMatcher));
        }
        return defaults;
    }

    /**
     * 去掉默认值字面量的引号
     *
     * @param value 字面量
     * @return 去引号后的值
     */
    private static String unquoteLiteral(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        if (text.length() >= 2 && text.charAt(0) == '\'' && text.charAt(text.length() - 1) == '\'') {
            String inner = text.substring(1, text.length() - 1);
            StringBuilder result = new StringBuilder(inner.length());
            for (int i = 0; i < inner.length(); i++) {
                char ch = inner.charAt(i);
                if (ch == '\\' && i + 1 < inner.length()) {
                    char next = inner.charAt(++i);
                    switch (next) {
                        case 'n' -> result.append('\n');
                        case 'r' -> result.append('\r');
                        case 't' -> result.append('\t');
                        default -> result.append(next);
                    }
                } else {
                    result.append(ch);
                }
            }
            return result.toString();
        }
        return text;
    }
}
