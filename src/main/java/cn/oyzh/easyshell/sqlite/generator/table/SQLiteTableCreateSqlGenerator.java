package cn.oyzh.easyshell.sqlite.generator.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteIndex;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.fx.db.generator.DBSqlGenerator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * SQLite创建表SQL生成器
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteTableCreateSqlGenerator extends DBSqlGenerator {
    public SQLiteTableCreateSqlGenerator( ) {
        super(DBDialect.SQLITE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建表参数
     */
    private void _generate(DBTableCreateParam<?> param) {
        this.sqlBuilder.append(createTable(param.tableName(), new ArrayList<>(param.getColumns()),
                ((SQLiteTable) param.getTable()).getConstraints(), ((SQLiteTable) param.getTable()).isWithoutRowid(),
                ((SQLiteTable) param.getTable()).isStrict()));
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (!index.isDeleted() && StringUtil.isNotBlank(index.getDefinition())) {
                    this.sqlList.add(((SQLiteIndex) index).normalizedDefinition(null, param.tableName()));
                }
            }
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (!trigger.isDeleted() && StringUtil.isNotBlank(trigger.getDefinition())) {
                    this.sqlList.add(((SQLiteTrigger) trigger).normalizedDefinition(null, param.tableName()));
                }
            }
        }
    }

    /**
     * 生成SQL列表
     *
     * @param param 创建表参数
     * @return SQL列表
     */
    public List<String> generate(DBTableCreateParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建表参数
     * @return SQL语句
     */
    public String generateSingle(DBTableCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 创建表参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBTableCreateParam<?> param) {
        return new SQLiteTableCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建表参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBTableCreateParam<?> param) {
        return new SQLiteTableCreateSqlGenerator().generateSingle(param);
    }

    /**
     * 创建表SQL
     *
     * @param name         表名称
     * @param columns      字段集合
     * @param constraints  表约束
     * @param withoutRowid 是否为WITHOUT ROWID表
     * @param strict       是否为STRICT表
     * @return SQL语句
     */
    public static String createTable(String name, Collection<? extends DBColumn> columns,
                                     String constraints, boolean withoutRowid, boolean strict) {
        SQLiteGeneratorUtil.requireName(name);
        // UI 新建表时「新增后删除」的字段仍会随 deleteItems 传入，建表定义必须忽略它们。
        List<? extends DBColumn> effective = columns == null ? List.of()
                : columns.stream().filter(column -> column != null && !column.isDeleted()).toList();
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("SQLite table requires at least one column");
        }
        List<String> definitions = new ArrayList<>();
        Map<String, String> renamedColumns = renamedColumns(effective);
        int primaryKeyCount = 0;
        int autoIncrementCount = 0;
        boolean tablePrimaryKey = containsTablePrimaryKey(constraints);
        for (DBColumn column : effective) {
            if (column != null) {
                ((SQLiteColumn) column).normalizeGeneratedAttributes();
            }
            validateColumn(column);
            if (column.isPrimaryKey() && !tablePrimaryKey) {
                primaryKeyCount++;
            }
            if (column.isAutoIncrement()) {
                autoIncrementCount++;
            }
            definitions.add(columnDefinition(column, !tablePrimaryKey, renamedColumns));
        }
        if (tablePrimaryKey && autoIncrementCount > 0) {
            throw new IllegalArgumentException("AUTOINCREMENT cannot be combined with a table-level PRIMARY KEY");
        }
        if (autoIncrementCount > 1) {
            throw new IllegalArgumentException("SQLite supports only one AUTOINCREMENT column");
        }
        if (autoIncrementCount == 1 && primaryKeyCount != 1) {
            throw new IllegalArgumentException("SQLite AUTOINCREMENT requires a single INTEGER PRIMARY KEY");
        }
        if (primaryKeyCount > 1) {
            throw new IllegalArgumentException("SQLite supports only one column-level PRIMARY KEY; use a table constraint");
        }
        if (withoutRowid && autoIncrementCount > 0) {
            throw new IllegalArgumentException("SQLite AUTOINCREMENT is not supported by WITHOUT ROWID tables");
        }
        if (columns.stream().anyMatch(column -> column.isAutoIncrement()
                && (!column.isPrimaryKey() || !"INTEGER".equalsIgnoreCase(String.valueOf(column.getType()).trim())))) {
            throw new IllegalArgumentException("SQLite AUTOINCREMENT requires an INTEGER PRIMARY KEY");
        }
        if (StringUtil.isNotBlank(constraints)) {
            definitions.add(SQLiteGeneratorUtil.replaceColumnReferences(
                    constraints.trim(), renamedColumns));
        }
        StringBuilder sql = new StringBuilder("CREATE TABLE ")
                .append(SQLiteGeneratorUtil.quote(name)).append(" (\n  ");
        sql.append(String.join(",\n  ", definitions)).append("\n)");
        if (withoutRowid) {
            sql.append(" WITHOUT ROWID");
        }
        if (strict) {
            sql.append(sql.charAt(sql.length() - 1) == 'D' ? ", STRICT" : " STRICT");
        }
        return sql.append(";").toString();
    }

    /**
     * 获取字段定义
     *
     * @param column 字段对象
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        return columnDefinition(column, true);
    }

    /**
     * 获取字段定义
     *
     * @param column           字段对象
     * @param includePrimaryKey 是否包含主键定义
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column, boolean includePrimaryKey) {
        Map<String, String> renamedColumns = new LinkedHashMap<>();
        String originalName = StringUtil.blankToDefault(column.originalName(), column.getName());
        if (!StringUtil.equals(originalName, column.getName())) {
            renamedColumns.put(originalName, column.getName());
        }
        return columnDefinition(column, includePrimaryKey, renamedColumns);
    }

    /**
     * 获取列Definition
     *
     * @param column 列
     * @param includePrimaryKey includePrimary键
     * @param renamedColumns renamedColumns
     * @return 结果字符串
     */
    private static String columnDefinition(DBColumn column, boolean includePrimaryKey,
                                           Map<String, String> renamedColumns) {
        StringBuilder sql = new StringBuilder(SQLiteGeneratorUtil.quote(column.getName()));
        if (StringUtil.isNotBlank(column.getType())) {
            String type = column.getType().trim();
            sql.append(' ').append(type);
            if (column.getSize() != null && column.supportSize() && !type.contains("(")) {
                sql.append('(').append(column.getSize()).append(')');
            }
        }
        if (includePrimaryKey && column.isPrimaryKey()) {
            sql.append(" PRIMARY KEY");
            if (column.isAutoIncrement()) {
                sql.append(" AUTOINCREMENT");
            }
        }
        if (!column.isNullable() && (!includePrimaryKey || !column.isPrimaryKey())) {
            sql.append(" NOT NULL");
        }
        if (((SQLiteColumn) column).isUnique()) {
            sql.append(" UNIQUE");
        }
        if (!column.isGenerated() && StringUtil.isNotBlank(column.getDefaultValueString())) {
            sql.append(" DEFAULT ").append(column.getDefaultValueString().trim());
        }
        if (StringUtil.isNotBlank(((SQLiteColumn) column).getCollate())) {
            sql.append(" COLLATE ").append(((SQLiteColumn) column).getCollate().trim());
        }
        if (StringUtil.isNotBlank(((SQLiteColumn) column).getCheck())) {
            sql.append(" CHECK (").append(SQLiteGeneratorUtil.replaceColumnReferences(
                    ((SQLiteColumn) column).getCheck().trim(), renamedColumns)).append(')');
        }
        if (column.isGenerated()) {
            String storage = StringUtil.blankToDefault(column.getGeneratedStorage(), "VIRTUAL");
            sql.append(" GENERATED ALWAYS AS (").append(SQLiteGeneratorUtil.replaceColumnReferences(
                            StringUtil.blankToDefault(column.getGeneratedExpression(), "").trim(), renamedColumns))
                    .append(") ").append(storage.toUpperCase(Locale.ROOT));
        }
        return sql.toString();
    }

    /**
     * 获取renamedColumns
     *
     * @param columns 参数
     * @return 结果字符串
     */
    private static Map<String, String> renamedColumns(Collection<? extends DBColumn> columns) {
        Map<String, String> result = new LinkedHashMap<>();
        if (columns == null) {
            return result;
        }
        for (DBColumn column : columns) {
            if (column == null) {
                continue;
            }
            String originalName = StringUtil.blankToDefault(column.originalName(), column.getName());
            if (StringUtil.isNotBlank(originalName) && !StringUtil.equals(originalName, column.getName())) {
                result.put(originalName, column.getName());
            }
        }
        return result;
    }

    /**
     * 判断是否包含表Primary键
     *
     * @param constraints 参数
     * @return 是否满足条件
     */
    private static boolean containsTablePrimaryKey(String constraints) {
        return constraints != null && Pattern.compile("\\bPRIMARY\\s+KEY\\b", Pattern.CASE_INSENSITIVE)
                .matcher(constraints).find();
    }

    /**
     * 校验列
     *
     * @param column 列
     */
    private static void validateColumn(DBColumn column) {
        if (column == null) {
            throw new IllegalArgumentException("SQLite column is null");
        }
        SQLiteGeneratorUtil.requireName(column.getName());
        if (column.isGenerated() && StringUtil.isNotBlank(column.getDefaultValueString())) {
            throw new IllegalArgumentException("Generated column cannot have a default value");
        }
        if (column.isGenerated() && (column.isPrimaryKey() || ((SQLiteColumn) column).isUnique() || column.isAutoIncrement())) {
            throw new IllegalArgumentException("Generated column cannot be a key or unique column");
        }
        if (column.isGenerated()) {
            if (StringUtil.isBlank(column.getGeneratedExpression())) {
                throw new IllegalArgumentException("Generated column expression is empty");
            }
            String storage = StringUtil.blankToDefault(column.getGeneratedStorage(), "VIRTUAL");
            if (!"VIRTUAL".equalsIgnoreCase(storage) && !"STORED".equalsIgnoreCase(storage)) {
                throw new IllegalArgumentException("Generated column storage must be VIRTUAL or STORED");
            }
        }
    }
}
