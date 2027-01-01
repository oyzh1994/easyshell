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

    private static final Pattern CREATE_TABLE_PATTERN = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:EXTERNAL\\s+)?TABLE\\b");

    private static final Pattern CREATE_EXTERNAL_TABLE_PATTERN = Pattern.compile(
            "(?is)^CREATE\\s+EXTERNAL\\s+TABLE\\b");

    private static final Pattern SHOW_CREATE_DEFAULT_ALTER_PATTERN = Pattern.compile(
            "(?is)ALTER\\s+TABLE\\s+\\S+\\s+CHANGE\\s+COLUMN\\s+`?([^`\\s]+)`?\\s+`?([^`\\s]+)`?\\s+"
                    + "[^;]*?\\bCONSTRAINT\\s+DEFAULT\\s+");

    private static final Pattern COLUMN_DEFINITION_PATTERN = Pattern.compile(
            "(?s)^(\\s*)`([^`]+)`\\s+(.+?)(\\s*)$");

    private static final Pattern CONSTRAINT_STATE_PATTERN = Pattern.compile(
            "(?i)\\s+(?:ENABLE|DISABLE|NOVALIDATE|RELY)\\s*$");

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
        boolean hasDefault = false;
        for (DBColumn column : effective) {
            requireName(column.getName());
            if (isPartitionColumn(column)) {
                partitionDefinitions.add("    " + columnDefinition(column, false));
            } else {
                if (column.supportDefaultValue() && StringUtil.isNotBlank(column.getDefaultValueString())) {
                    hasDefault = true;
                }
                normalDefinitions.add("    " + columnDefinition(column, true));
            }
        }
        boolean external = table != null && table.isExternal();
        // Hive 4 的托管表在元数据中可能被翻译为 EXTERNAL_TABLE（TRANSLATED_TO_EXTERNAL），
        // 但 Hive 禁止 External 表携带 DEFAULT 约束，因此含默认值的表必须按托管表重建。
        boolean convertedToManaged = external && hasDefault;
        if (convertedToManaged) {
            external = false;
        }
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
            if (convertedToManaged) {
                properties.keySet().removeIf(key -> "TRANSLATED_TO_EXTERNAL".equalsIgnoreCase(key)
                        || "external.table.purge".equalsIgnoreCase(key));
            }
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
        List<DBColumn> addedColumns = new ArrayList<>();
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
                addedColumns.add(column);
                // Hive ADD COLUMNS 语法不接受 DEFAULT，列默认值需在 ADD COLUMNS 后通过 CHANGE COLUMN 设置
                addedDefinitions.add("    " + columnDefinition(column, false));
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
            String storedAs = null;
            if (current != null && StringUtil.isNotBlank(current.getStoredAs())) {
                storedAs = current.getStoredAs();
            } else if (original != null && StringUtil.isNotBlank(original.getStoredAs())) {
                storedAs = original.getStoredAs();
            }
            String format = StringUtil.blankToDefault(normalizeStorageFormat(storedAs), "TEXTFILE");
            if (!"TEXTFILE".equals(format) && !"SEQUENCEFILE".equals(format)) {
                throw new ShellException("Hive does not support drop columns for " + format
                        + " tables with ALTER TABLE (SerDe may be incompatible); only TEXTFILE and SEQUENCEFILE tables support REPLACE COLUMNS");
            }
            List<String> definitions = new ArrayList<>();
            for (DBColumn column : effective) {
                if (isPartitionColumn(column)) {
                    continue;
                }
                // Hive REPLACE COLUMNS 语法不接受 DEFAULT；已有同名列的默认值会被 Hive 保留，
                // 新增列或改默认值的列在 REPLACE 后补充 CHANGE COLUMN ... DEFAULT 设置
                definitions.add("    " + columnDefinition(column, false));
            }
            statements.add("ALTER TABLE " + table + " REPLACE COLUMNS (\n"
                    + String.join(",\n", definitions) + "\n)");
            for (DBColumn column : effective) {
                if (isPartitionColumn(column) || !column.supportDefaultValue()) {
                    continue;
                }
                String defaultValue = column.getDefaultValueString();
                if (StringUtil.isBlank(defaultValue)) {
                    continue;
                }
                String originalColumn = StringUtil.blankToDefault(column.originalName(), column.getName());
                boolean renamed = StringUtil.isNotBlank(originalColumn) && !StringUtil.equals(originalColumn, column.getName());
                if (column.isCreated() || isDefaultValueChanged(column) || renamed) {
                    statements.add(defaultChangeStatement(table, column));
                }
            }
        } else {
            statements.addAll(changeStatements);
            if (hasCreated && !addedDefinitions.isEmpty()) {
                statements.add("ALTER TABLE " + table + " ADD COLUMNS (\n"
                        + String.join(",\n", addedDefinitions) + "\n)");
                for (DBColumn column : addedColumns) {
                    if (!column.supportDefaultValue()) {
                        continue;
                    }
                    String defaultValue = column.getDefaultValueString();
                    if (StringUtil.isNotBlank(defaultValue)) {
                        statements.add(defaultChangeStatement(table, column));
                    }
                }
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

    /**
     * 生成设置列默认值的 CHANGE COLUMN 语句
     *
     * @param table  表名
     * @param column 字段
     * @return ALTER SQL
     */
    private static String defaultChangeStatement(String table, DBColumn column) {
        StringBuilder change = new StringBuilder("ALTER TABLE ").append(table)
                .append(" CHANGE COLUMN ").append(quote(column.getName()))
                .append(" ").append(quote(column.getName())).append(" ").append(ddlType(column))
                .append(" DEFAULT ").append(column.getDefaultValueString().trim());
        if (StringUtil.isNotBlank(column.getComment())) {
            change.append(" COMMENT ").append(literal(column.getComment()));
        }
        return change.toString();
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
        for (Map.Entry<String, String> entry : parseDefaultExpressionsFromShowCreate(showCreate).entrySet()) {
            defaults.put(entry.getKey(), unquoteLiteral(entry.getValue()));
        }
        return defaults;
    }

    /**
     * 从 SHOW CREATE TABLE 语句解析列默认值表达式（保留字面量与函数表达式原样）
     *
     * @param showCreate SHOW CREATE TABLE 结果
     * @return 字段名到默认值表达式的映射
     */
    public static Map<String, String> parseDefaultExpressionsFromShowCreate(String showCreate) {
        Map<String, String> defaults = new LinkedHashMap<>();
        if (StringUtil.isBlank(showCreate)) {
            return defaults;
        }
        Matcher matcher = SHOW_CREATE_DEFAULT_ALTER_PATTERN.matcher(showCreate);
        while (matcher.find()) {
            String columnName = matcher.group(2);
            int end = findDefaultExpressionEnd(showCreate, matcher.end());
            String value = stripConstraintState(showCreate.substring(matcher.end(), end));
            if (StringUtil.isNotBlank(value)) {
                defaults.put(columnName, value);
            }
        }
        return defaults;
    }

    /**
     * 规范化 Hive SHOW CREATE TABLE 输出为单条可执行建表语句
     * <p>
     * Hive 4 会在 SHOW CREATE TABLE 末尾追加
     * {@code ALTER TABLE ... CHANGE COLUMN ... CONSTRAINT DEFAULT ...} 行，且这些行缺少建表语句分隔符，
     * 直接执行或写入转储脚本会导致 Hive 解析失败。这里剥离尾部默认约束 ALTER，
     * 将默认值合并回建表列定义（放在 COMMENT 前），并在存在默认约束时把 Hive 翻译出的
     * {@code CREATE EXTERNAL TABLE} 还原为可携带默认约束的 {@code CREATE TABLE}。
     *
     * @param showCreate SHOW CREATE TABLE 结果
     * @return 单条以分号结尾的可执行建表语句
     */
    public static String normalizeShowCreateTable(String showCreate) {
        if (StringUtil.isBlank(showCreate)) {
            return showCreate;
        }
        String text = showCreate.trim();
        if (!CREATE_TABLE_PATTERN.matcher(text).find()) {
            return text;
        }
        int alterIndex = findDefaultConstraintAlterIndex(text);
        String create = alterIndex >= 0 ? text.substring(0, alterIndex).trim() : text;
        Map<String, String> defaults = parseDefaultExpressionsFromShowCreate(text);
        create = stripSemicolon(create).trim();
        if (!defaults.isEmpty()) {
            Matcher externalMatcher = CREATE_EXTERNAL_TABLE_PATTERN.matcher(create);
            if (externalMatcher.find()) {
                create = externalMatcher.replaceFirst("CREATE TABLE");
            }
            create = injectColumnDefaults(create, defaults);
        }
        return stripSemicolon(create).trim() + ";";
    }

    /**
     * 规范化 SQL 文件语句列表，合并历史转储中分散或嵌套的 Hive SHOW CREATE 默认约束 ALTER
     *
     * @param sqlList SQL 语句列表
     * @return 规范化后的 SQL 语句列表
     */
    public static List<String> normalizeShowCreateStatements(List<String> sqlList) {
        List<String> normalized = new ArrayList<>();
        if (sqlList == null) {
            return normalized;
        }
        int index = 0;
        while (index < sqlList.size()) {
            String sql = sqlList.get(index);
            if (CREATE_TABLE_PATTERN.matcher(sql).find()) {
                StringBuilder combined = new StringBuilder(sql);
                int next = index + 1;
                while (next < sqlList.size() && isShowCreateDefaultAlter(sqlList.get(next))) {
                    combined.append('\n').append(sqlList.get(next));
                    next++;
                }
                String result = normalizeShowCreateTable(combined.toString());
                if (StringUtil.isNotBlank(result)) {
                    normalized.add(result);
                }
                index = next;
                continue;
            }
            if (isShowCreateDefaultAlter(sql)) {
                index++;
                continue;
            }
            normalized.add(sql);
            index++;
        }
        return normalized;
    }

    private static boolean isShowCreateDefaultAlter(String sql) {
        if (StringUtil.isBlank(sql)) {
            return false;
        }
        return SHOW_CREATE_DEFAULT_ALTER_PATTERN.matcher(sql.trim()).lookingAt();
    }

    private static int findDefaultConstraintAlterIndex(String text) {
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inBacktick = false;
        for (int index = 0; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (inSingle) {
                if (ch == '\\' && index + 1 < text.length()) {
                    index++;
                } else if (ch == '\'') {
                    if (index + 1 < text.length() && text.charAt(index + 1) == '\'') {
                        index++;
                    } else {
                        inSingle = false;
                    }
                }
                continue;
            }
            if (inDouble) {
                if (ch == '\\' && index + 1 < text.length()) {
                    index++;
                } else if (ch == '"') {
                    inDouble = false;
                }
                continue;
            }
            if (inBacktick) {
                if (ch == '`') {
                    inBacktick = false;
                }
                continue;
            }
            if (ch == '\'') {
                inSingle = true;
            } else if (ch == '"') {
                inDouble = true;
            } else if (ch == '`') {
                inBacktick = true;
            } else if (matchesKeywordAt(text, index, "ALTER")) {
                Matcher matcher = SHOW_CREATE_DEFAULT_ALTER_PATTERN.matcher(text);
                matcher.region(index, text.length());
                if (matcher.lookingAt()) {
                    return index;
                }
            }
        }
        return -1;
    }

    private static int findDefaultExpressionEnd(String text, int start) {
        boolean inSingle = false;
        for (int index = start; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (inSingle) {
                if (ch == '\\' && index + 1 < text.length()) {
                    index++;
                } else if (ch == '\'') {
                    if (index + 1 < text.length() && text.charAt(index + 1) == '\'') {
                        index++;
                    } else {
                        inSingle = false;
                    }
                }
                continue;
            }
            if (ch == '\'') {
                inSingle = true;
            } else if (ch == ';' || ch == '\n' || ch == '\r') {
                return index;
            } else if (Character.isWhitespace(ch)) {
                int cursor = index;
                while (cursor < text.length() && Character.isWhitespace(text.charAt(cursor))) {
                    cursor++;
                }
                if (matchesKeywordAt(text, cursor, "ALTER")) {
                    int tableIndex = cursor + "ALTER".length();
                    while (tableIndex < text.length() && Character.isWhitespace(text.charAt(tableIndex))) {
                        tableIndex++;
                    }
                    if (matchesKeywordAt(text, tableIndex, "TABLE")) {
                        return index;
                    }
                }
            }
        }
        return text.length();
    }

    private static String stripConstraintState(String value) {
        String text = value.trim();
        while (true) {
            Matcher matcher = CONSTRAINT_STATE_PATTERN.matcher(text);
            if (!matcher.find()) {
                break;
            }
            text = text.substring(0, matcher.start()).trim();
        }
        return text;
    }

    private static String injectColumnDefaults(String create, Map<String, String> defaults) {
        Map<String, String> lowerDefaults = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            lowerDefaults.put(entry.getKey().toLowerCase(Locale.ROOT), entry.getValue());
        }
        int open = findFirstOpenParen(create);
        int close = open < 0 ? -1 : findMatchingParen(create, open);
        if (open < 0 || close < 0) {
            return create;
        }
        String columnsBlock = create.substring(open + 1, close);
        List<String> columns = splitTopLevel(columnsBlock);
        List<String> updated = new ArrayList<>();
        for (String column : columns) {
            updated.add(injectSingleColumnDefault(column, lowerDefaults));
        }
        return create.substring(0, open + 1) + String.join(",", updated) + create.substring(close);
    }

    private static String injectSingleColumnDefault(String column, Map<String, String> defaults) {
        Matcher matcher = COLUMN_DEFINITION_PATTERN.matcher(column);
        if (!matcher.matches()) {
            return column;
        }
        String indent = matcher.group(1);
        String name = matcher.group(2);
        String rest = matcher.group(3);
        String trailing = matcher.group(4);
        String defaultValue = defaults.get(name.toLowerCase(Locale.ROOT));
        if (StringUtil.isBlank(defaultValue) || findTopLevelKeyword(rest, "DEFAULT") >= 0) {
            return column;
        }
        int commentIndex = findTopLevelKeyword(rest, "COMMENT");
        if (commentIndex >= 0) {
            String before = rest.substring(0, commentIndex).stripTrailing();
            String after = rest.substring(commentIndex);
            rest = before + " DEFAULT " + defaultValue + " " + after;
        } else {
            rest = rest.stripTrailing() + " DEFAULT " + defaultValue;
        }
        return indent + "`" + name + "` " + rest + trailing;
    }

    private static int findFirstOpenParen(String text) {
        boolean inSingle = false;
        boolean inBacktick = false;
        for (int index = 0; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (inSingle) {
                if (ch == '\\' && index + 1 < text.length()) {
                    index++;
                } else if (ch == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inBacktick) {
                if (ch == '`') {
                    inBacktick = false;
                }
                continue;
            }
            if (ch == '\'') {
                inSingle = true;
            } else if (ch == '`') {
                inBacktick = true;
            } else if (ch == '(') {
                return index;
            }
        }
        return -1;
    }

    private static int findMatchingParen(String text, int open) {
        int depth = 1;
        boolean inSingle = false;
        boolean inBacktick = false;
        for (int index = open + 1; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (inSingle) {
                if (ch == '\\' && index + 1 < text.length()) {
                    index++;
                } else if (ch == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inBacktick) {
                if (ch == '`') {
                    inBacktick = false;
                }
                continue;
            }
            if (ch == '\'') {
                inSingle = true;
            } else if (ch == '`') {
                inBacktick = true;
            } else if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
                if (depth == 0) {
                    return index;
                }
            }
        }
        return -1;
    }

    private static List<String> splitTopLevel(String text) {
        List<String> parts = new ArrayList<>();
        int start = 0;
        int parenDepth = 0;
        int angleDepth = 0;
        boolean inSingle = false;
        boolean inBacktick = false;
        for (int index = 0; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (inSingle) {
                if (ch == '\\' && index + 1 < text.length()) {
                    index++;
                } else if (ch == '\'') {
                    inSingle = false;
                }
                continue;
            }
            if (inBacktick) {
                if (ch == '`') {
                    inBacktick = false;
                }
                continue;
            }
            if (ch == '\'') {
                inSingle = true;
            } else if (ch == '`') {
                inBacktick = true;
            } else if (ch == '(') {
                parenDepth++;
            } else if (ch == ')') {
                parenDepth--;
            } else if (ch == '<') {
                angleDepth++;
            } else if (ch == '>') {
                if (angleDepth > 0) {
                    angleDepth--;
                }
            } else if (ch == ',' && parenDepth == 0 && angleDepth == 0) {
                parts.add(text.substring(start, index));
                start = index + 1;
            }
        }
        parts.add(text.substring(start));
        return parts;
    }

    private static int findTopLevelKeyword(String text, String keyword) {
        int parenDepth = 0;
        int angleDepth = 0;
        boolean inSingle = false;
        boolean inBacktick = false;
        for (int index = 0; index < text.length(); index++) {
            char ch = text.charAt(index);
            if (inSingle) {
                if (ch == '\\' && index + 1 < text.length()) {
                    index++;
                } else if (ch == '\'') {
                    if (index + 1 < text.length() && text.charAt(index + 1) == '\'') {
                        index++;
                    } else {
                        inSingle = false;
                    }
                }
                continue;
            }
            if (inBacktick) {
                if (ch == '`') {
                    inBacktick = false;
                }
                continue;
            }
            if (ch == '\'') {
                inSingle = true;
            } else if (ch == '`') {
                inBacktick = true;
            } else if (ch == '(') {
                parenDepth++;
            } else if (ch == ')') {
                if (parenDepth > 0) {
                    parenDepth--;
                }
            } else if (ch == '<') {
                angleDepth++;
            } else if (ch == '>') {
                if (angleDepth > 0) {
                    angleDepth--;
                }
            } else if (parenDepth == 0 && angleDepth == 0 && matchesKeywordAt(text, index, keyword)) {
                return index;
            }
        }
        return -1;
    }

    private static boolean matchesKeywordAt(String text, int index, String keyword) {
        if (index < 0 || index + keyword.length() > text.length()) {
            return false;
        }
        if (!text.regionMatches(true, index, keyword, 0, keyword.length())) {
            return false;
        }
        boolean startOk = index == 0 || !isIdentifierChar(text.charAt(index - 1));
        int end = index + keyword.length();
        boolean endOk = end >= text.length() || !isIdentifierChar(text.charAt(end));
        return startOk && endOk;
    }

    private static boolean isIdentifierChar(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_';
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
