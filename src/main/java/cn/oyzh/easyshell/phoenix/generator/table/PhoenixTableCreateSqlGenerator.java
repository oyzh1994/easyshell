package cn.oyzh.easyshell.phoenix.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Phoenix 创建表 SQL 生成器。
 * <p>
 * 生成标准 {@code CREATE TABLE "schema"."table" (...)} 语句：字段定义、显式命名的主键约束
 * {@code CONSTRAINT "PK" PRIMARY KEY (...)} 以及括号后的表选项。Phoenix 不支持
 * CHECK、FOREIGN KEY、UNIQUE 约束，索引需要独立 {@code CREATE INDEX} 创建，均不内联在建表语句中。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    /**
     * 构造 PhoenixTableCreateSqlGenerator 实例
     */
    public PhoenixTableCreateSqlGenerator() {
        super(DBDialect.PHOENIX);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        String schema = param.getSchema();
        String tail = param.getTable() instanceof PhoenixTable table ? table.tableOptionsTail() : null;
        StringBuilder sql = new StringBuilder(createTable(schema, param.tableName(), param.getColumns(), null, null, tail)).append(';');
        // Phoenix 索引不内联在建表语句中，需要在校验并创建表之后追加独立的 CREATE INDEX
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String indexSql = PhoenixDdlUtil.indexStatement(index, schema, param.tableName());
                if (StringUtil.isNotBlank(indexSql)) {
                    sql.append("\n").append(indexSql);
                }
            }
        }
        this.sqlBuilder.append(sql);
    }

    /**
     * 生成建表 SQL（不含结尾分号）
     *
     * @param schema  模式
     * @param name    表名称
     * @param columns 字段集合
     * @param checks  检查约束集合（Phoenix 不支持，忽略）
     * @param indexes 索引集合（Phoenix 独立创建，忽略）
     * @return SQL
     */
    public static String createTable(String schema, String name, Collection<? extends DBColumn> columns,
                                     Collection<? extends DBCheck> checks, Collection<? extends DBIndex> indexes) {
        return createTable(schema, name, columns, checks, indexes, null);
    }

    /**
     * 生成带原始表选项的建表 SQL（不含结尾分号）
     *
     * @param schema   模式
     * @param name     表名称
     * @param columns  字段集合
     * @param checks   检查约束集合（Phoenix 不支持，忽略）
     * @param indexes  索引集合（Phoenix 独立创建，忽略）
     * @param rawTail  表选项尾部（如 IMMUTABLE_ROWS=true, SALT_BUCKETS=4）
     * @return SQL
     */
    public static String createTable(String schema, String name, Collection<? extends DBColumn> columns,
                                     Collection<? extends DBCheck> checks, Collection<? extends DBIndex> indexes,
                                     String rawTail) {
        PhoenixDdlUtil.requireName(name);
        List<DBColumn> effective = PhoenixDdlUtil.effectiveColumns(columns == null ? null : new ArrayList<>(columns));
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("Phoenix table requires at least one column");
        }
        List<String> primaryKeys = new ArrayList<>();
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : effective) {
            PhoenixDdlUtil.requireName(column.getName());
            definitions.add(PhoenixDdlUtil.columnDefinition(column));
            if (column.isPrimaryKey()) {
                primaryKeys.add(column.getName());
            }
        }
        if (primaryKeys.isEmpty()) {
            throw new IllegalArgumentException("Phoenix table requires a primary key");
        }
        definitions.add("CONSTRAINT \"PK\" PRIMARY KEY (" + primaryKeys.stream().map(PhoenixDdlUtil::quote)
                .collect(Collectors.joining(", ")) + ")");
        String sql = "CREATE TABLE " + PhoenixDdlUtil.qualified(schema, name) + " (\n    "
                + String.join(",\n    ", definitions) + "\n)";
        if (StringUtil.isNotBlank(rawTail)) {
            sql += " " + rawTail.trim();
        }
        return sql;
    }
}
