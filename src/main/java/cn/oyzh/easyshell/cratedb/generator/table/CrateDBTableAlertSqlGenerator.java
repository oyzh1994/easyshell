package cn.oyzh.easyshell.cratedb.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.ArrayList;
import java.util.List;

/**
 * CrateDB 修改表 SQL 生成器。
 * <p>
 * CrateDB 的索引、检查约束与表设置都内联在 CREATE TABLE 中，且不支持修改列类型，
 * 因此仅“追加新列”时使用 {@code ALTER TABLE ADD COLUMN}；其余变更（删列、改列、改名、主键/索引/检查变更）
 * 统一采用临时表重建脚本：建临时表 → 复制数据 → 删旧表 → 临时表改名。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    /**
     * 重建临时表后缀
     */
    public static final String STAGING_SUFFIX = "__easyshell_new";

    /**
     * 构造 CrateDBTableAlertSqlGenerator 实例
     */
    public CrateDBTableAlertSqlGenerator() {
        super(DBDialect.CRATEDB);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(param.getTable().originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), param.getTable().getName());
        String schema = param.getSchema();
        boolean optionsChanged = param.getTable() instanceof CrateDBTable crateTable && crateTable.isTableOptionsChanged();
        if (addOnly(param, originalName, tableName) && !optionsChanged) {
            List<String> statements = new ArrayList<>();
            if (param.getColumns() != null) {
                for (DBColumn column : param.getColumns()) {
                    if (column == null || column.isDeleted() || !column.isCreated()) {
                        continue;
                    }
                    statements.add("ALTER TABLE " + CrateDBDdlUtil.qualified(schema, originalName)
                            + " ADD COLUMN " + CrateDBDdlUtil.columnDefinition(column));
                }
            }
            this.sqlBuilder.append(String.join(";\n", statements));
            if (!statements.isEmpty()) {
                this.sqlBuilder.append(';');
            }
            return;
        }
        List<DBColumn> columns = CrateDBDdlUtil.effectiveColumns(param.getColumns());
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<DBIndex> indexes = new ArrayList<>();
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index != null && !index.isDeleted()) {
                    indexes.add(index);
                }
            }
        }
        String staging = originalName + STAGING_SUFFIX;
        List<String> statements = new ArrayList<>();
        statements.add(CrateDBTableCreateSqlGenerator.createTable(schema, staging, columns, checks, indexes, tableTail(param.getTable())));
        List<String> targetColumns = new ArrayList<>();
        List<String> sourceColumns = new ArrayList<>();
        for (DBColumn column : columns) {
            if (column.isCreated() || column.isGenerated()) {
                continue;
            }
            String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
            targetColumns.add(CrateDBDdlUtil.quote(column.getName()));
            sourceColumns.add(CrateDBDdlUtil.quote(sourceName));
        }
        if (!targetColumns.isEmpty()) {
            statements.add("INSERT INTO " + CrateDBDdlUtil.qualified(schema, staging)
                    + " (" + String.join(", ", targetColumns) + ") SELECT "
                    + String.join(", ", sourceColumns) + " FROM "
                    + CrateDBDdlUtil.qualified(schema, originalName));
        }
        statements.add("DROP TABLE " + CrateDBDdlUtil.qualified(schema, originalName));
        statements.add("ALTER TABLE " + CrateDBDdlUtil.qualified(schema, staging)
                + " RENAME TO " + CrateDBDdlUtil.quote(tableName));
        this.sqlBuilder.append(String.join(";\n", statements)).append(';');
    }

    /**
     * 获取重建使用的表选项尾部
     *
     * @param table 表
     * @return 尾部子句
     */
    private static String tableTail(DBTable table) {
        if (table instanceof CrateDBTable crateTable) {
            if (crateTable.isTableOptionsChanged()) {
                return crateTable.tableOptionsTail();
            }
            if (StringUtil.isNotBlank(crateTable.getDefinition())) {
                return CrateDBDdlUtil.tableTail(crateTable.getDefinition());
            }
            return crateTable.tableOptionsTail();
        }
        return null;
    }

    /**
     * 是否仅追加新列
     *
     * @param param        参数
     * @param originalName 原表名
     * @param tableName    目标表名
     * @return 是否仅追加
     */
    private static boolean addOnly(DBTableAlertParam<?> param, String originalName, String tableName) {
        if (!StringUtil.equals(originalName, tableName)) {
            return false;
        }
        if (param.isExistPrimaryKey() || param.primaryKeyChanged()) {
            return false;
        }
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column == null) {
                    continue;
                }
                if (column.isDeleted()) {
                    return false;
                }
                if (column.isCreated()) {
                    if (column.isPrimaryKey()) {
                        return false;
                    }
                    continue;
                }
                if (column.isColumnChanged() || column.isNameChanged() || column.isPrimaryKeyChanged()) {
                    return false;
                }
            }
        }
        if (CollectionUtil.isNotEmpty(param.getIndexes())) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null) {
                    continue;
                }
                if (index.isDeleted() || index.isCreated() || index.isColumnsChanged() || index.isNameChanged()
                        || index.isMethodChanged()) {
                    return false;
                }
            }
        }
        if (CollectionUtil.isNotEmpty(param.getChecks())) {
            for (DBCheck check : param.getChecks()) {
                if (check == null) {
                    continue;
                }
                if (check.isDeleted() || check.isCreated() || check.isClauseChanged() || check.isNameChanged()) {
                    return false;
                }
            }
        }
        if (CollectionUtil.isNotEmpty(param.getForeignKeys())) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey != null && !foreignKey.isDeleted()) {
                    return false;
                }
            }
        }
        return true;
    }
}
