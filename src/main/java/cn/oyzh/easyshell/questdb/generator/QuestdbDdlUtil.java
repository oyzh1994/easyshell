package cn.oyzh.easyshell.questdb.generator;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbHelper;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * QuestDB DDL 工具。
 * <p>
 * QuestDB 的建表语句与标准 SQL 的差异集中在表尾的时序子句：
 * {@code TIMESTAMP(ts) PARTITION BY DAY TTL 3 DAYS WAL DEDUP UPSERT KEYS(ts, id)}。
 * 另外 QuestDB 不支持列 DEFAULT、自增、主键、外键、CHECK 与 UNIQUE 约束，
 * 也不支持命名索引（只有 SYMBOL 列可加 BITMAP 索引，由列定义上的 {@code INDEX} 内联表达）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class QuestdbDdlUtil {

    /**
     * 支持的分区方式
     */
    public static final List<String> PARTITION_BY = List.of("NONE", "HOUR", "DAY", "WEEK", "MONTH", "YEAR");

    /**
     * 支持的 TTL 单位
     */
    public static final List<String> TTL_UNITS = List.of("HOUR", "DAY", "WEEK", "MONTH", "YEAR");

    /**
     * 私有构造，禁止实例化
     */
    private QuestdbDdlUtil() {
    }

    /**
     * 包装标识符（双引号）
     *
     * @param name 名称
     * @return 包装后的名称
     */
    public static String quote(String name) {
        return ShellQuestdbHelper.quote(name);
    }

    /**
     * 校验名称非空
     *
     * @param name 名称
     */
    public static void requireName(String name) {
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("QuestDB object name is empty");
        }
    }

    /**
     * 去除定义尾部的分号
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
     * 有效字段列表（过滤已删除字段）
     *
     * @param columns 字段集合
     * @return 有效字段列表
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
     * 是否为 SYMBOL 列（QuestDB 只有 SYMBOL 支持索引）
     *
     * @param column 字段
     * @return 结果
     */
    public static boolean isSymbol(DBColumn column) {
        return column != null && "SYMBOL".equals(ShellQuestdbColumnUtil.normalizeType(column.getType()));
    }

    /**
     * 生成字段类型 SQL
     *
     * @param column 字段
     * @return 类型 SQL
     */
    public static String ddlType(DBColumn column) {
        if (column == null) {
            return null;
        }
        String type = ShellQuestdbColumnUtil.normalizeType(column.getType());
        if ("DECIMAL".equals(type)) {
            Integer size = column.getSize();
            Integer digits = column.getDigits();
            if (size != null && digits != null) {
                return "DECIMAL(" + size + "," + digits + ")";
            }
            if (size != null) {
                return "DECIMAL(" + size + ",0)";
            }
            return "DECIMAL";
        }
        return type;
    }

    /**
     * 生成字段定义 SQL
     *
     * @param column 字段
     * @return 定义 SQL
     */
    public static String columnDefinition(DBColumn column) {
        if (column == null) {
            return null;
        }
        StringBuilder sql = new StringBuilder(quote(column.getName())).append(' ').append(ddlType(column));
        if (column instanceof QuestdbColumn questdbColumn && questdbColumn.isIndexed() && isSymbol(column)) {
            sql.append(" INDEX");
        }
        return sql.toString();
    }

    /**
     * 归一化分区方式
     *
     * @param partitionBy 分区方式
     * @return 归一化后的分区方式
     */
    public static String normalizePartitionBy(String partitionBy) {
        if (StringUtil.isBlank(partitionBy)) {
            return "NONE";
        }
        String value = partitionBy.trim().toUpperCase(Locale.ROOT);
        return PARTITION_BY.contains(value) ? value : "NONE";
    }

    /**
     * 归一化 TTL 单位
     *
     * @param unit 单位
     * @return 归一化后的单位
     */
    public static String normalizeTtlUnit(String unit) {
        if (StringUtil.isBlank(unit)) {
            return null;
        }
        String value = unit.trim().toUpperCase(Locale.ROOT);
        if (value.endsWith("S")) {
            value = value.substring(0, value.length() - 1);
        }
        return TTL_UNITS.contains(value) ? value : null;
    }

    /**
     * 生成 TTL 单位 SQL 文本（复数形式）
     *
     * @param unit 单位
     * @return SQL 文本
     */
    public static String ttlUnitSql(String unit) {
        String value = normalizeTtlUnit(unit);
        return value == null ? null : value + "S";
    }

    /**
     * 生成表尾时序子句
     *
     * @param table   表（携带时序属性）
     * @param columns 字段集合
     * @return SQL 子句（以空格开头），无时序属性返回空串
     */
    public static String tableSuffix(QuestdbTable table, Collection<? extends DBColumn> columns) {
        if (table == null) {
            return "";
        }
        String designated = StringUtil.isBlank(table.getDesignatedTimestamp()) ? null : table.getDesignatedTimestamp().trim();
        String partitionBy = normalizePartitionBy(table.getPartitionBy());
        Long ttlValue = table.getTtlValue();
        String ttlUnit = normalizeTtlUnit(table.getTtlUnit());
        boolean wal = table.isWalEnabled();
        boolean dedup = table.isDedup();
        if (designated == null) {
            // 没有指定时间戳列时，QuestDB 不接受分区/TTL/WAL/DEDUP 子句
            return "";
        }
        boolean designatedExists = columns == null || columns.isEmpty();
        if (!designatedExists) {
            for (DBColumn column : columns) {
                if (designated.equalsIgnoreCase(column.getName())) {
                    designatedExists = true;
                    break;
                }
            }
        }
        if (!designatedExists) {
            return "";
        }
        StringBuilder suffix = new StringBuilder();
        suffix.append(" TIMESTAMP(").append(quote(designated)).append(')');
        suffix.append(" PARTITION BY ").append(partitionBy);
        if (ttlValue != null && ttlValue > 0 && ttlUnit != null) {
            suffix.append(" TTL ").append(ttlValue).append(' ').append(ttlUnitSql(ttlUnit));
        }
        if (wal) {
            suffix.append(" WAL");
            if (dedup) {
                List<String> keys = new ArrayList<>();
                keys.add(quote(designated));
                if (columns != null) {
                    for (DBColumn column : columns) {
                        if (!designated.equalsIgnoreCase(column.getName())
                                && column instanceof QuestdbColumn questdbColumn && questdbColumn.isUpsertKey()) {
                            keys.add(quote(column.getName()));
                        }
                    }
                }
                suffix.append(" DEDUP UPSERT KEYS(").append(String.join(",", keys)).append(')');
            }
        } else {
            // 服务端 cairo.wal.enabled.default 可能为 true，关闭 WAL 时必须显式 BYPASS WAL，
            // 否则分区表会按服务端默认建成 WAL 表，与设计页选择不一致。
            suffix.append(" BYPASS WAL");
        }
        return suffix.toString();
    }

    /**
     * 生成建表 SQL（不含结尾分号）
     *
     * @param name    表名称
     * @param columns 字段集合
     * @param table   表（携带时序属性，可为空）
     * @return 建表 SQL
     */
    public static String createTableSql(String name, Collection<? extends DBColumn> columns, QuestdbTable table) {
        requireName(name);
        List<DBColumn> effective = effectiveColumns(columns);
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("QuestDB table requires at least one column");
        }
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : effective) {
            requireName(column.getName());
            definitions.add("    " + columnDefinition(column));
        }
        return "CREATE TABLE " + quote(name) + " (\n" + String.join(",\n", definitions) + "\n)"
                + tableSuffix(table, effective);
    }

    /**
     * 生成创建视图 SQL（不含结尾分号）
     *
     * @param name       视图名称
     * @param definition SELECT 定义
     * @return 视图 SQL
     */
    public static String createViewSql(String name, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("QuestDB view definition is empty");
        }
        return "CREATE VIEW " + quote(name) + " AS (\n" + stripSemicolon(definition) + "\n)";
    }

    /**
     * 生成替换视图 SQL（不含结尾分号）
     *
     * @param name       视图名称
     * @param definition SELECT 定义
     * @return 视图 SQL
     */
    public static String replaceViewSql(String name, String definition) {
        requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("QuestDB view definition is empty");
        }
        return "CREATE OR REPLACE VIEW " + quote(name) + " AS (\n" + stripSemicolon(definition) + "\n)";
    }

    /**
     * 生成修改表的 ALTER 语句列表。
     * <p>
     * QuestDB 不支持列约束/默认值/主键等变更，也不支持指定时间戳列的在线变更；
     * 这里覆盖可 ALTER 的部分：增删列、重命名列、改列类型、切换 SYMBOL 索引、WAL 开关与表重命名。
     * 指定时间戳列与分区方式属于建表期属性，变更时由客户端明确报不支持。
     *
     * @param originalName 原表名
     * @param newName      目标表名
     * @param columns      本次字段集合（含已删除与新增标记）
     * @param current      本次表模型（含修改后的时序属性）
     * @param original     原表模型（目录快照，可为空）
     * @return ALTER 语句列表（不含结尾分号）
     */
    public static List<String> alterTableStatements(String originalName, String newName,
                                                    Collection<? extends DBColumn> columns,
                                                    QuestdbTable current, QuestdbTable original) {
        List<String> list = new ArrayList<>();
        String table = quote(originalName);
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null) {
                    continue;
                }
                if (column.isDeleted()) {
                    if (!column.isCreated()) {
                        list.add("ALTER TABLE " + table + " DROP COLUMN " + quote(column.getName()));
                    }
                    continue;
                }
                if (column.isCreated()) {
                    list.add("ALTER TABLE " + table + " ADD COLUMN " + columnDefinition(column));
                    continue;
                }
                String columnName = column.getName();
                String originalColumn = StringUtil.blankToDefault(column.originalName(), columnName);
                if (StringUtil.isNotBlank(originalColumn) && !StringUtil.equalsIgnoreCase(originalColumn, columnName)) {
                    list.add("ALTER TABLE " + table + " RENAME COLUMN " + quote(originalColumn)
                            + " TO " + quote(columnName));
                }
                String targetName = quote(columnName);
                String targetType = ddlType(column);
                String originalType = originalDdlType(column);
                if (!StringUtil.equalsIgnoreCase(normalizeDdlType(originalType), normalizeDdlType(targetType))) {
                    list.add("ALTER TABLE " + table + " ALTER COLUMN " + targetName + " TYPE " + targetType);
                }
                if (column instanceof QuestdbColumn questdbColumn) {
                    boolean wasIndexed = Boolean.TRUE.equals(questdbColumn.getOriginalData("indexed"));
                    boolean indexed = questdbColumn.isIndexed() && isSymbol(column);
                    if (indexed != wasIndexed) {
                        list.add("ALTER TABLE " + table + " ALTER COLUMN " + targetName
                                + (indexed ? " ADD INDEX" : " DROP INDEX"));
                    }
                }
            }
        }
        if (original != null && current != null && original.isWalEnabled() != current.isWalEnabled()) {
            list.add("ALTER TABLE " + table + " SET TYPE " + (current.isWalEnabled() ? "WAL" : "BYPASS WAL"));
        }
        if (StringUtil.isNotBlank(newName) && !StringUtil.equalsIgnoreCase(newName, originalName)) {
            list.add("RENAME TABLE " + table + " TO " + quote(newName));
        }
        return list;
    }

    /**
     * 归一化类型名用于比较（去掉空格、统一大写）
     *
     * @param type 类型名
     * @return 归一化后的类型名
     */
    private static String normalizeDdlType(String type) {
        return type == null ? "" : type.replace(" ", "").toUpperCase(Locale.ROOT);
    }

    /**
     * 取字段的原类型 SQL（用于比较是否需要 ALTER COLUMN TYPE）
     *
     * @param column 字段
     * @return 原类型 SQL
     */
    private static String originalDdlType(DBColumn column) {
        String type = column.getTypeOriginal();
        if (StringUtil.isBlank(type)) {
            return null;
        }
        String normalized = ShellQuestdbColumnUtil.normalizeType(type);
        if ("DECIMAL".equals(normalized)) {
            Integer size = column.getSizeOriginal();
            Integer digits = column.getDigitsOriginal();
            if (size != null && digits != null) {
                return "DECIMAL(" + size + "," + digits + ")";
            }
            if (size != null) {
                return "DECIMAL(" + size + ",0)";
            }
            return "DECIMAL";
        }
        return normalized;
    }
}
