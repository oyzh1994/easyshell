package cn.oyzh.easyshell.hsqldb.generator.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbIndex;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.hsqldb.object.HsqldbCheck;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbForeignKey;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbColumnUtil;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hsqldb创建表SQL生成器
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbTableCreateSqlGenerator extends DBTableCreateSqlGenerator {
    public HsqldbTableCreateSqlGenerator( ) {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        this.sqlBuilder.append(createTable(
                StringUtil.blankToDefault(param.schema(), param.getTable().getSchema()),
                param.tableName(), new ArrayList<>(param.getColumns()),
                this.constraints(param)));
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (!index.isDeleted() && StringUtil.isNotBlank(index.getDefinition())) {
                    this.sqlList.add(((HsqldbIndex) index).normalizedDefinition(null, param.tableName()));
                }
            }
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (!trigger.isDeleted() && StringUtil.isNotBlank(trigger.getDefinition())) {
                    this.sqlList.add(((HsqldbTrigger) trigger).normalizedDefinition(null, param.tableName()));
                }
            }
        }
    }

    /**
     * 合并表级约束、检查约束和外键约束。
     *
     * @param param 创建表参数
     * @return 约束定义
     */
    private String constraints(DBTableCreateParam<?> param) {
        List<String> definitions = new ArrayList<>();
        if (StringUtil.isNotBlank(((HsqldbTable) param.getTable()).getConstraints())) {
            definitions.add(((HsqldbTable) param.getTable()).getConstraints().trim());
        }
        if (param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && !check.isDeleted() && !check.isInvalid()) {
                    definitions.add(((HsqldbCheck) check).toConstraintSql());
                }
            }
        }
        if (param.getForeignKeys() != null) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey != null && !foreignKey.isDeleted() && !foreignKey.isInvalid()) {
                    definitions.add(((HsqldbForeignKey) foreignKey).toConstraintSql());
                }
            }
        }
        return String.join(",\n", definitions);
    }

    /**
     * 创建表SQL
     *
     * @param name        表名称
     * @param columns     字段集合
     * @param constraints 表约束
     * @return SQL语句
     */
    public static String createTable(String name, Collection<? extends DBColumn> columns,
                                     String constraints) {
        return createTable(null, name, columns, constraints);
    }

    /**
     * 创建指定模式中的表。
     *
     * @param schema      模式名称
     * @param name        表名称
     * @param columns     字段集合
     * @param constraints 表约束
     * @return SQL 语句
     */
    public static String createTable(String schema, String name, Collection<? extends DBColumn> columns,
                                     String constraints) {
        HsqldbGeneratorUtil.requireName(name);
        // UI 新建表时「新增后删除」的字段仍会随 deleteItems 传入，建表定义必须忽略它们。
        List<? extends DBColumn> effective = columns == null ? List.of()
                : columns.stream().filter(column -> column != null && !column.isDeleted()).toList();
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("Hsqldb table requires at least one column");
        }
        List<String> definitions = new ArrayList<>();
        Map<String, String> renamedColumns = renamedColumns(effective);
        int identityCount = 0;
        for (DBColumn column : effective) {
            if (column != null) {
                ((HsqldbColumn) column).normalizeGeneratedAttributes();
            }
            validateColumn(column);
            if (column.isAutoIncrement()) {
                identityCount++;
            }
            definitions.add(columnDefinition(column, renamedColumns));
        }
        if (identityCount > 1) {
            throw new IllegalArgumentException("Hsqldb supports only one IDENTITY column");
        }
        if (StringUtil.isNotBlank(constraints)) {
            definitions.add(HsqldbGeneratorUtil.replaceColumnReferences(
                    constraints.trim(), renamedColumns));
        }
        StringBuilder sql = new StringBuilder("CREATE TABLE ")
                .append(HsqldbGeneratorUtil.qualified(schema, name)).append(" (\n  ");
        sql.append(String.join(",\n  ", definitions)).append("\n)");
        return sql.append(";").toString();
    }

    /**
     * 生成表与字段注释 SQL。
     *
     * @param schema  模式名称
     * @param tableName 表名称
     * @param comment 表注释
     * @param columns 字段列表
     * @return 注释 SQL 列表
     */
    public static List<String> commentSql(String schema, String tableName,
                                          String comment, Collection<? extends DBColumn> columns) {
        List<String> sqlList = new ArrayList<>();
        String tableComment = commentOnTableSql(schema, tableName, comment);
        if (tableComment != null) {
            sqlList.add(tableComment);
        }
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                if (StringUtil.isBlank(column.getComment())) {
                    continue;
                }
                String columnComment = commentOnColumnSql(
                        schema, tableName, column.getName(), column.getComment());
                if (columnComment != null) {
                    sqlList.add(columnComment);
                }
            }
        }
        return sqlList;
    }

    /**
     * 获取commentOn表SQL
     *
     * @param schema 参数
     * @param tableName 表名称
     * @param comment 参数
     * @return 结果字符串
     */
    public static String commentOnTableSql(String schema, String tableName, String comment) {
        if (StringUtil.isBlank(comment)) {
            return null;
        }
        return "COMMENT ON TABLE " + HsqldbGeneratorUtil.qualified(schema, tableName)
                + " IS " + HsqldbGeneratorUtil.literal(comment.trim());
    }

    /**
     * 获取commentOn列SQL
     *
     * @param schema 参数
     * @param tableName 表名称
     * @param columnName 列名称
     * @param comment 参数
     * @return 结果字符串
     */
    public static String commentOnColumnSql(String schema, String tableName,
                                            String columnName, String comment) {
        if (StringUtil.isBlank(columnName)) {
            return null;
        }
        return "COMMENT ON COLUMN " + HsqldbGeneratorUtil.qualified(schema, tableName)
                + "." + HsqldbGeneratorUtil.quote(columnName)
                + " IS " + HsqldbGeneratorUtil.literal(StringUtil.blankToDefault(comment, ""));
    }

    /**
     * 获取字段定义
     *
     * @param column 字段对象
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column) {
        return columnDefinition(column, new LinkedHashMap<>());
    }

    /**
     * 获取字段定义
     *
     * @param column            字段对象
     * @param renamedColumns    字段重命名映射
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column, Map<String, String> renamedColumns) {
        StringBuilder sql = new StringBuilder(HsqldbGeneratorUtil.quote(column.getName()));
        if (StringUtil.isNotBlank(column.getType())) {
            sql.append(' ').append(dataType(column));
        }
        if (column.isAutoIncrement()) {
            sql.append(" GENERATED BY DEFAULT AS IDENTITY");
        }
        if (column.isGenerated()) {
            sql.append(" GENERATED ALWAYS AS (").append(HsqldbGeneratorUtil.replaceColumnReferences(
                    generatedExpression(column.getGeneratedExpression()), renamedColumns))
                    .append(')');
        }
        // HSQLDB 要求 DEFAULT 位于 NOT NULL / PRIMARY KEY 之前
        if (!column.isGenerated() && !column.isAutoIncrement()
                && StringUtil.isNotBlank(column.getDefaultValueString())) {
            sql.append(" DEFAULT ").append(column.getDefaultValueString().trim());
        }
        if (!column.isNullable() && !column.isPrimaryKey()) {
            sql.append(" NOT NULL");
        }
        if (column.isPrimaryKey()) {
            sql.append(" PRIMARY KEY");
        }
        if (((HsqldbColumn) column).isUnique()) {
            sql.append(" UNIQUE");
        }
        if (StringUtil.isNotBlank(((HsqldbColumn) column).getCheck())) {
            sql.append(" CHECK (").append(HsqldbGeneratorUtil.replaceColumnReferences(
                    ((HsqldbColumn) column).getCheck().trim(), renamedColumns)).append(')');
        }
        return sql.toString();
    }

    /**
     * 清理生成列表达式中的模式表限定前缀。HSQLDB 元数据返回如 {@code T1.GEN_TEST.ID+1}，重建 DDL 时需还原为列引用。
     *
     * @param expression 原始生成列表达式
     * @return 清理后的表达式
     */
    private static String generatedExpression(String expression) {
        String value = StringUtil.blankToDefault(expression, "").trim();
        return value.replaceAll(
                "(?i)(?:\"[^\"]+\"|[A-Za-z_][A-Za-z0-9_$]*)\\s*\\.\\s*(?:\"[^\"]+\"|[A-Za-z_][A-Za-z0-9_$]*)\\s*\\.\\s*",
                "");
    }

    /**
     * 获取包含精度和小数位的 Hsqldb 数据类型。
     *
     * @param column 字段
     * @return 数据类型
     */
    public static String dataType(DBColumn column) {
        String type = column.getType().trim();
        if (type.contains("(") || !column.supportSize()) {
            return type;
        }
        Integer size = column.getSize();
        if (size == null) {
            String normalized = ShellHsqldbColumnUtil.normalizeType(type);
            if ("CHARACTER VARYING".equals(normalized) || "BINARY VARYING".equals(normalized)
                    || "VARCHAR_IGNORECASE".equals(normalized)) {
                size = 255;
            } else if ("CHARACTER".equals(normalized) || "BINARY".equals(normalized)) {
                size = 1;
            }
        }
        if (size == null) {
            return type;
        }
        StringBuilder value = new StringBuilder(type).append('(').append(size);
        boolean supportsScale = column.supportDigits()
                && !"DECFLOAT".equals(ShellHsqldbColumnUtil.normalizeType(type));
        if (supportsScale && column.getDigits() != null) {
            value.append(',').append(column.getDigits());
        }
        return value.append(')').toString();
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
     * 校验列
     *
     * @param column 列
     */
    private static void validateColumn(DBColumn column) {
        if (column == null) {
            throw new IllegalArgumentException("Hsqldb column is null");
        }
        HsqldbGeneratorUtil.requireName(column.getName());
        if (column.isGenerated() && StringUtil.isNotBlank(column.getDefaultValueString())) {
            throw new IllegalArgumentException("Generated column cannot have a default value");
        }
        if (column.isGenerated() && (column.isPrimaryKey() || ((HsqldbColumn) column).isUnique() || column.isAutoIncrement())) {
            throw new IllegalArgumentException("Generated column cannot be a key or identity column");
        }
        if (column.isGenerated()) {
            if (StringUtil.isBlank(column.getGeneratedExpression())) {
                throw new IllegalArgumentException("Generated column expression is empty");
            }
        }
    }
}
