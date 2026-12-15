package cn.oyzh.easyshell.h2.generator.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.h2.object.H2Check;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.util.h2.ShellH2ColumnUtil;
import cn.oyzh.fx.db.generator.DBSqlGenerator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * H2创建表SQL生成器
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class H2TableCreateSqlGenerator extends DBSqlGenerator {
    public H2TableCreateSqlGenerator( ) {
        super(DBDialect.H2);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建表参数
     */
    private void _generate(DBTableCreateParam<?> param) {
        this.sqlBuilder.append(createTable(
                StringUtil.blankToDefault(param.getTable().getSchema(), param.getTable().getDbName()),
                param.tableName(), new ArrayList<>(param.getColumns()),
                this.constraints(param)));
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (!index.isDeleted() && StringUtil.isNotBlank(index.getDefinition())) {
                    this.sqlList.add(((H2Index) index).normalizedDefinition(null, param.tableName()));
                }
            }
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (!trigger.isDeleted() && StringUtil.isNotBlank(trigger.getDefinition())) {
                    this.sqlList.add(((H2Trigger) trigger).normalizedDefinition(null, param.tableName()));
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
        if (StringUtil.isNotBlank(((H2Table) param.getTable()).getConstraints())) {
            definitions.add(((H2Table) param.getTable()).getConstraints().trim());
        }
        if (param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && !check.isDeleted() && !check.isInvalid()) {
                    definitions.add(((H2Check) check).toConstraintSql());
                }
            }
        }
        if (param.getForeignKeys() != null) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey != null && !foreignKey.isDeleted() && !foreignKey.isInvalid()) {
                    definitions.add(((H2ForeignKey) foreignKey).toConstraintSql());
                }
            }
        }
        return String.join(",\n", definitions);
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
        return new H2TableCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建表参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBTableCreateParam<?> param) {
        return new H2TableCreateSqlGenerator().generateSingle(param);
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
        H2GeneratorUtil.requireName(name);
        // UI 新建表时「新增后删除」的字段仍会随 deleteItems 传入，建表定义必须忽略它们。
        List<? extends DBColumn> effective = columns == null ? List.of()
                : columns.stream().filter(column -> column != null && !column.isDeleted()).toList();
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("H2 table requires at least one column");
        }
        List<String> definitions = new ArrayList<>();
        Map<String, String> renamedColumns = renamedColumns(effective);
        int identityCount = 0;
        for (DBColumn column : effective) {
            if (column != null) {
                ((H2Column) column).normalizeGeneratedAttributes();
            }
            validateColumn(column);
            if (column.isAutoIncrement()) {
                identityCount++;
            }
            definitions.add(columnDefinition(column, renamedColumns));
        }
        if (identityCount > 1) {
            throw new IllegalArgumentException("H2 supports only one IDENTITY column");
        }
        if (StringUtil.isNotBlank(constraints)) {
            definitions.add(H2GeneratorUtil.replaceColumnReferences(
                    constraints.trim(), renamedColumns));
        }
        StringBuilder sql = new StringBuilder("CREATE TABLE ")
                .append(H2GeneratorUtil.qualified(schema, name)).append(" (\n  ");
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
        return "COMMENT ON TABLE " + H2GeneratorUtil.qualified(schema, tableName)
                + " IS " + H2GeneratorUtil.literal(comment.trim());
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
        return "COMMENT ON COLUMN " + H2GeneratorUtil.qualified(schema, tableName)
                + "." + H2GeneratorUtil.quote(columnName)
                + " IS " + H2GeneratorUtil.literal(StringUtil.blankToDefault(comment, null));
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
        StringBuilder sql = new StringBuilder(H2GeneratorUtil.quote(column.getName()));
        if (StringUtil.isNotBlank(column.getType())) {
            sql.append(' ').append(dataType(column));
        }
        if (column.isAutoIncrement()) {
            sql.append(" GENERATED BY DEFAULT AS IDENTITY");
        }
        if (column.isPrimaryKey()) {
            sql.append(" PRIMARY KEY");
        }
        if (!column.isNullable() && !column.isPrimaryKey()) {
            sql.append(" NOT NULL");
        }
        if (((H2Column) column).isUnique()) {
            sql.append(" UNIQUE");
        }
        if (!column.isGenerated() && StringUtil.isNotBlank(column.getDefaultValueString())) {
            sql.append(" DEFAULT ").append(column.getDefaultValueString().trim());
        }
        if (StringUtil.isNotBlank(((H2Column) column).getCheck())) {
            sql.append(" CHECK (").append(H2GeneratorUtil.replaceColumnReferences(
                    ((H2Column) column).getCheck().trim(), renamedColumns)).append(')');
        }
        if (column.isGenerated()) {
            sql.append(" GENERATED ALWAYS AS (").append(H2GeneratorUtil.replaceColumnReferences(
                    StringUtil.blankToDefault(column.getGeneratedExpression(), "").trim(), renamedColumns))
                    .append(')');
        }
        return sql.toString();
    }

    /**
     * 获取包含精度和小数位的 H2 数据类型。
     *
     * @param column 字段
     * @return 数据类型
     */
    public static String dataType(DBColumn column) {
        String type = column.getType().trim();
        if (type.contains("(") || column.getSize() == null || !column.supportSize()) {
            return type;
        }
        StringBuilder value = new StringBuilder(type).append('(').append(column.getSize());
        boolean supportsScale = column.supportDigits()
                && !"DECFLOAT".equals(ShellH2ColumnUtil.normalizeType(type));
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
            throw new IllegalArgumentException("H2 column is null");
        }
        H2GeneratorUtil.requireName(column.getName());
        if (column.isGenerated() && StringUtil.isNotBlank(column.getDefaultValueString())) {
            throw new IllegalArgumentException("Generated column cannot have a default value");
        }
        if (column.isGenerated() && (column.isPrimaryKey() || ((H2Column) column).isUnique() || column.isAutoIncrement())) {
            throw new IllegalArgumentException("Generated column cannot be a key or identity column");
        }
        if (column.isGenerated()) {
            if (StringUtil.isBlank(column.getGeneratedExpression())) {
                throw new IllegalArgumentException("Generated column expression is empty");
            }
        }
    }
}
