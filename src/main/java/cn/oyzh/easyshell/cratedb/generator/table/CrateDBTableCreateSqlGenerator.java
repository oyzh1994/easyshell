package cn.oyzh.easyshell.cratedb.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * CrateDB 创建表 SQL 生成器。
 * <p>
 * 生成标准 {@code CREATE TABLE "schema"."table" (...)} 语句：字段（默认值/非空/生成列）、
 * 复合主键、检查约束以及内联索引（{@code INDEX "name" USING FULLTEXT/PLAIN (...)}）统一写在建表语句内。
 * CrateDB 不支持外键与 UNIQUE 约束，这两类定义会被忽略。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    /**
     * 构造 CrateDBTableCreateSqlGenerator 实例
     */
    public CrateDBTableCreateSqlGenerator() {
        super(DBDialect.CRATEDB);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<DBIndex> indexes = new ArrayList<>();
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && !index.isDeleted()) {
                    indexes.add(index);
                }
            }
        }
        String schema = param.getSchema();
        String tail = param.getTable() instanceof CrateDBTable table ? table.tableOptionsTail() : null;
        this.sqlBuilder.append(createTable(schema, param.tableName(), param.getColumns(), checks, indexes, tail)).append(';');
    }

    /**
     * 生成建表 SQL（不含结尾分号）
     *
     * @param schema  模式
     * @param name    表名称
     * @param columns 字段集合
     * @param checks  检查约束集合
     * @param indexes 索引集合
     * @return SQL
     */
    public static String createTable(String schema, String name, Collection<? extends DBColumn> columns,
                                     Collection<? extends DBCheck> checks, Collection<? extends DBIndex> indexes) {
        CrateDBDdlUtil.requireName(name);
        List<DBColumn> effective = CrateDBDdlUtil.effectiveColumns(columns == null ? null : new ArrayList<>(columns));
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("CrateDB table requires at least one column");
        }
        String indexError = CrateDBDdlUtil.invalidIndexMessage(indexes, effective);
        if (indexError != null) {
            throw new ShellException(indexError);
        }
        List<String> primaryKeys = new ArrayList<>();
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : effective) {
            CrateDBDdlUtil.requireName(column.getName());
            definitions.add(CrateDBDdlUtil.columnDefinition(column));
            if (column.isPrimaryKey()) {
                primaryKeys.add(column.getName());
            }
        }
        if (!primaryKeys.isEmpty()) {
            definitions.add("PRIMARY KEY (" + primaryKeys.stream().map(CrateDBDdlUtil::quote)
                    .collect(Collectors.joining(", ")) + ")");
        }
        if (checks != null) {
            for (DBCheck check : checks) {
                if (check == null || check.isDeleted()) {
                    continue;
                }
                String definition = CrateDBDdlUtil.checkDefinition(check);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        if (indexes != null) {
            for (DBIndex index : indexes) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String clause = CrateDBDdlUtil.indexClause(index);
                if (StringUtil.isNotBlank(clause)) {
                    definitions.add(clause);
                }
            }
        }
        return "CREATE TABLE " + CrateDBDdlUtil.qualified(schema, name) + " (\n    "
                + String.join(",\n    ", definitions) + "\n)";
    }

    /**
     * 生成带原始尾部的建表 SQL（用于重建表时保留 CLUSTERED BY / PARTITIONED BY / WITH 等设置）
     *
     * @param schema   模式
     * @param name     表名称
     * @param columns  字段集合
     * @param checks   检查约束集合
     * @param indexes  索引集合
     * @param rawTail  原始尾部
     * @return SQL
     */
    public static String createTable(String schema, String name, Collection<? extends DBColumn> columns,
                                     Collection<? extends DBCheck> checks, Collection<? extends DBIndex> indexes,
                                     String rawTail) {
        String sql = createTable(schema, name, columns, checks, indexes);
        if (StringUtil.isNotBlank(rawTail)) {
            sql += "\n" + rawTail.trim();
        }
        return sql;
    }
}
