package cn.oyzh.easyshell.duckdb.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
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
 * DuckDB 创建表 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    /**
     * 构造 DuckdbTableCreateSqlGenerator 实例
     */
    public DuckdbTableCreateSqlGenerator() {
        super(DBDialect.DUCKDB);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<? extends DBForeignKey> foreignKeys = param.hasForeignKey() ? param.getForeignKeys() : null;
        List<DBIndex> uniqueIndexes = new ArrayList<>();
        List<DBIndex> plainIndexes = new ArrayList<>();
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                if (DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                    uniqueIndexes.add(index);
                } else {
                    plainIndexes.add(index);
                }
            }
        }
        for (String sequenceSql : DuckdbDdlUtil.autoIncrementSequenceStatements(null, param.tableName(), param.getColumns())) {
            this.sqlBuilder.append(sequenceSql).append(";\n");
        }
        this.sqlBuilder.append(createTable(param.tableName(), param.getColumns(), checks,
                foreignKeys, uniqueIndexes)).append(';');
        // 普通索引在建表后单独创建（唯一索引已作为 UNIQUE 约束内联）
        for (DBIndex index : plainIndexes) {
            String definition = DuckdbDdlUtil.indexDefinition(index, param.tableName());
            if (StringUtil.isNotBlank(definition)) {
                this.sqlList.add(definition + ";");
            }
        }
    }

    /**
     * 生成建表 SQL（不含结尾分号，可直接执行）
     *
     * @param name         表名称
     * @param columns      字段集合
     * @param checks       检查约束集合
     * @param foreignKeys  外键集合
     * @return SQL
     */
    public static String createTable(String name, Collection<? extends DBColumn> columns,
                                     Collection<? extends DBCheck> checks,
                                     Collection<? extends DBForeignKey> foreignKeys) {
        return createTable(name, columns, checks, foreignKeys, null);
    }

    /**
     * 生成建表 SQL（不含结尾分号，可直接执行）
     * <p>
     * 唯一索引统一以表级 UNIQUE 约束内联，使 UCanDuckdb（HSQLDB 后端）能将其作为外键引用目标；
     * 普通索引仍由调用方在建表后单独创建。
     *
     * @param name          表名称
     * @param columns       字段集合
     * @param checks        检查约束集合
     * @param foreignKeys   外键集合
     * @param uniqueIndexes 唯一索引集合（输出为 UNIQUE 约束）
     * @return SQL
     */
    public static String createTable(String name, Collection<? extends DBColumn> columns,
                                     Collection<? extends DBCheck> checks,
                                     Collection<? extends DBForeignKey> foreignKeys,
                                     Collection<? extends DBIndex> uniqueIndexes) {
        DuckdbDdlUtil.requireName(name);
        List<DBColumn> effective = DuckdbDdlUtil.effectiveColumns(columns == null ? List.of()
                : new ArrayList<>(columns));
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("Duckdb table requires at least one column");
        }
        for (DBColumn column : effective) {
            DuckdbDdlUtil.requireName(column.getName());
        }
        List<String> primaryKeys = effective.stream()
                .filter(DBColumn::isPrimaryKey)
                .map(DBColumn::getName)
                .toList();
        boolean compositePrimaryKey = primaryKeys.size() > 1;
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : effective) {
            definitions.add(DuckdbDdlUtil.columnDefinition(column, !compositePrimaryKey, null, name));
        }
        if (compositePrimaryKey) {
            definitions.add("PRIMARY KEY (" + primaryKeys.stream()
                    .map(DuckdbDdlUtil::quote).collect(Collectors.joining(", ")) + ")");
        }
        if (checks != null) {
            for (DBCheck check : checks) {
                String definition = DuckdbDdlUtil.checkDefinition(check);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        if (uniqueIndexes != null) {
            for (DBIndex index : uniqueIndexes) {
                String definition = DuckdbDdlUtil.uniqueConstraintDefinition(index);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        if (foreignKeys != null) {
            for (DBForeignKey foreignKey : foreignKeys) {
                String definition = DuckdbDdlUtil.foreignKeyDefinition(foreignKey);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        return "CREATE TABLE " + DuckdbDdlUtil.quote(name) + " (\n    "
                + String.join(",\n    ", definitions) + "\n)";
    }
}
