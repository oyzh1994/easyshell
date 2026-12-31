package cn.oyzh.easyshell.derby.generator.table;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.derby.object.DerbyCheck;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyForeignKey;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Derby创建表SQL生成器
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class DerbyTableCreateSqlGenerator extends DBTableCreateSqlGenerator {
    public DerbyTableCreateSqlGenerator( ) {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        this.sqlBuilder.append(createTable(
                StringUtil.blankToDefault(param.getTable().getSchema(), param.getTable().getDbName()),
                param.tableName(), new ArrayList<>(param.getColumns()),
                this.constraints(param)));
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (!index.isDeleted() && StringUtil.isNotBlank(index.getDefinition())) {
                    this.sqlList.add(((DerbyIndex) index).normalizedDefinition(null, param.tableName()));
                }
            }
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (!trigger.isDeleted() && StringUtil.isNotBlank(trigger.getDefinition())) {
                    this.sqlList.add(((DerbyTrigger) trigger).normalizedDefinition(null, param.tableName()));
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
        if (StringUtil.isNotBlank(((DerbyTable) param.getTable()).getConstraints())) {
            definitions.add(((DerbyTable) param.getTable()).getConstraints().trim());
        }
        if (param.getChecks() != null) {
            for (DBCheck check : param.getChecks()) {
                if (check != null && !check.isDeleted() && !check.isInvalid()) {
                    definitions.add(((DerbyCheck) check).toConstraintSql());
                }
            }
        }
        if (param.getForeignKeys() != null) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey != null && !foreignKey.isDeleted() && !foreignKey.isInvalid()) {
                    definitions.add(((DerbyForeignKey) foreignKey).toConstraintSql());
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
        DerbyGeneratorUtil.requireName(name);
        // UI 新建表时「新增后删除」的字段仍会随 deleteItems 传入，建表定义必须忽略它们。
        List<? extends DBColumn> effective = columns == null ? List.of()
                : columns.stream().filter(column -> column != null && !column.isDeleted()).toList();
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("Derby table requires at least one column");
        }
        List<String> definitions = new ArrayList<>();
        Map<String, String> renamedColumns = renamedColumns(effective);
        int identityCount = 0;
        for (DBColumn column : effective) {
            if (column != null) {
                ((DerbyColumn) column).normalizeGeneratedAttributes();
            }
            validateColumn(column);
            if (column.isAutoIncrement()) {
                identityCount++;
            }
            definitions.add(columnDefinition(column, renamedColumns));
        }
        if (identityCount > 1) {
            throw new IllegalArgumentException("Derby supports only one IDENTITY column");
        }
        if (StringUtil.isNotBlank(constraints)) {
            definitions.add(DerbyGeneratorUtil.replaceColumnReferences(
                    constraints.trim(), renamedColumns));
        }
        StringBuilder sql = new StringBuilder("CREATE TABLE ")
                .append(DerbyGeneratorUtil.qualified(schema, name)).append(" (\n  ");
        sql.append(String.join(",\n  ", definitions)).append("\n)");
        return sql.append(";").toString();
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
        return columnDefinition(column, renamedColumns, true);
    }

    /**
     * 获取字段定义。
     *
     * @param column            字段对象
     * @param renamedColumns    字段重命名映射
     * @param includeCheck      是否内联输出列级 CHECK（表改名时需拆到改名之后）
     * @return 字段定义
     */
    public static String columnDefinition(DBColumn column, Map<String, String> renamedColumns,
                                          boolean includeCheck) {
        StringBuilder sql = new StringBuilder(DerbyGeneratorUtil.quote(column.getName()));
        if (StringUtil.isNotBlank(column.getType())) {
            sql.append(' ').append(dataType(column));
        }
        if (column.isAutoIncrement()) {
            sql.append(" GENERATED BY DEFAULT AS IDENTITY");
            DerbyColumn derbyColumn = (DerbyColumn) column;
            Long start = derbyColumn.getIdentityStart();
            Long increment = derbyColumn.getIdentityIncrement();
            if (start != null || increment != null) {
                sql.append(" (");
                if (start != null) {
                    sql.append("START WITH ").append(start);
                }
                if (increment != null) {
                    if (start != null) {
                        sql.append(' ');
                    }
                    sql.append("INCREMENT BY ").append(increment);
                }
                sql.append(')');
            }
        }
        if (column.isPrimaryKey()) {
            sql.append(" PRIMARY KEY");
        }
        if (!column.isNullable() && !column.isPrimaryKey()) {
            sql.append(" NOT NULL");
        }
        if (((DerbyColumn) column).isUnique()) {
            sql.append(" UNIQUE");
        }
        if (!column.isGenerated() && !column.isAutoIncrement()
                && StringUtil.isNotBlank(column.getDefaultValueString())) {
            sql.append(" DEFAULT ").append(column.getDefaultValueString().trim());
        }
        if (includeCheck && StringUtil.isNotBlank(((DerbyColumn) column).getCheck())) {
            sql.append(" CHECK (").append(DerbyGeneratorUtil.replaceColumnReferences(
                    ((DerbyColumn) column).getCheck().trim(), renamedColumns)).append(')');
        }
        if (column.isGenerated()) {
            sql.append(" GENERATED ALWAYS AS (").append(DerbyGeneratorUtil.replaceColumnReferences(
                    StringUtil.blankToDefault(column.getGeneratedExpression(), "").trim(), renamedColumns))
                    .append(')');
        }
        return sql.toString();
    }

    /**
     * 获取包含精度和小数位的 Derby 数据类型。
     *
     * @param column 字段
     * @return 数据类型
     */
    public static String dataType(DBColumn column) {
        String type = column.getType().trim();
        String bitDataSuffix = " FOR BIT DATA";
        boolean bitData = type.toUpperCase(java.util.Locale.ROOT).endsWith(bitDataSuffix);
        String baseType = bitData
                ? type.substring(0, type.length() - bitDataSuffix.length()).trim() : type;
        if (baseType.contains("(") || column.getSize() == null || !column.supportSize()) {
            return type;
        }
        StringBuilder value = new StringBuilder(baseType).append('(').append(column.getSize());
        boolean supportsScale = column.supportDigits()
                && !"DECFLOAT".equals(ShellDerbyColumnUtil.normalizeType(type));
        if (supportsScale && column.getDigits() != null) {
            value.append(',').append(column.getDigits());
        }
        value.append(')');
        if (bitData) {
            value.append(bitDataSuffix);
        }
        return value.toString();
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
            throw new IllegalArgumentException("Derby column is null");
        }
        DerbyGeneratorUtil.requireName(column.getName());
        if (column.isGenerated() && StringUtil.isNotBlank(column.getDefaultValueString())) {
            throw new IllegalArgumentException("Generated column cannot have a default value");
        }
        if (column.isGenerated() && (column.isPrimaryKey() || ((DerbyColumn) column).isUnique() || column.isAutoIncrement())) {
            throw new IllegalArgumentException("Generated column cannot be a key or identity column");
        }
        if (column.isGenerated()) {
            if (StringUtil.isBlank(column.getGeneratedExpression())) {
                throw new IllegalArgumentException("Generated column expression is empty");
            }
        }
    }
}
