package cn.oyzh.easyshell.access.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;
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
 * Microsoft Access 创建表 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    /**
     * 构造 AccessTableCreateSqlGenerator 实例
     */
    public AccessTableCreateSqlGenerator() {
        super(DBDialect.ACCESS);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<? extends DBForeignKey> foreignKeys = param.hasForeignKey() ? param.getForeignKeys() : null;
        this.sqlBuilder.append(createTable(param.tableName(), param.getColumns(), checks, foreignKeys)).append(';');
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String definition = AccessDdlUtil.indexDefinition(index, param.tableName());
                if (StringUtil.isNotBlank(definition)) {
                    this.sqlList.add(definition + ";");
                }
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
        AccessDdlUtil.requireName(name);
        List<DBColumn> effective = AccessDdlUtil.effectiveColumns(columns == null ? List.of()
                : new ArrayList<>(columns));
        if (CollectionUtil.isEmpty(effective)) {
            throw new IllegalArgumentException("Access table requires at least one column");
        }
        for (DBColumn column : effective) {
            AccessDdlUtil.requireName(column.getName());
        }
        List<String> primaryKeys = effective.stream()
                .filter(DBColumn::isPrimaryKey)
                .map(DBColumn::getName)
                .toList();
        boolean compositePrimaryKey = primaryKeys.size() > 1;
        List<String> definitions = new ArrayList<>();
        for (DBColumn column : effective) {
            definitions.add(AccessDdlUtil.columnDefinition(column, !compositePrimaryKey));
        }
        if (compositePrimaryKey) {
            definitions.add("PRIMARY KEY (" + primaryKeys.stream()
                    .map(AccessDdlUtil::quote).collect(Collectors.joining(", ")) + ")");
        }
        if (checks != null) {
            for (DBCheck check : checks) {
                String definition = AccessDdlUtil.checkDefinition(check);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        if (foreignKeys != null) {
            for (DBForeignKey foreignKey : foreignKeys) {
                String definition = AccessDdlUtil.foreignKeyDefinition(foreignKey);
                if (definition != null) {
                    definitions.add(definition);
                }
            }
        }
        return "CREATE TABLE " + AccessDdlUtil.quote(name) + " (\n    "
                + String.join(",\n    ", definitions) + "\n)";
    }
}
