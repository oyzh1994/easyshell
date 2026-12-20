package cn.oyzh.easyshell.access.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;
import cn.oyzh.easyshell.access.object.AccessColumn;
import cn.oyzh.easyshell.access.object.AccessIndex;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Microsoft Access 修改表 SQL 生成器。
 * <p>
 * 仅新增普通列时使用 {@code ALTER TABLE ADD COLUMN}；涉及删列、改列、主键/自增变化、
 * 索引/检查/外键变更或表重命名时，采用临时表重建脚本（建临时表 → 复制数据 → 删旧表 → 改名 → 重建索引）。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    /**
     * 构造 AccessTableAlertSqlGenerator 实例
     */
    public AccessTableAlertSqlGenerator() {
        super(DBDialect.ACCESS);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(param.getTable().originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), param.getTable().getName());
        if (!AccessDdlUtil.rebuildRequired(param)) {
            StringBuilder builder = new StringBuilder();
            if (param.getColumns() != null) {
                for (DBColumn column : param.getColumns()) {
                    if (column == null || column.isDeleted() || !column.isCreated()) {
                        continue;
                    }
                    builder.append("ALTER TABLE ").append(AccessDdlUtil.quote(originalName))
                            .append(" ADD COLUMN ").append(AccessDdlUtil.columnDefinition(column))
                            .append(";\n");
                }
            }
            this.sqlBuilder.append(builder.toString().trim());
            return;
        }
        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        StringBuilder script = new StringBuilder();
        List<DBColumn> retainedColumns = AccessDdlUtil.effectiveColumns(param.getColumns());
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<? extends DBForeignKey> foreignKeys = param.hasForeignKey() ? param.getForeignKeys() : null;
        List<DBIndex> uniqueIndexes = new ArrayList<>();
        List<DBIndex> plainIndexes = new ArrayList<>();
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                if (AccessDdlUtil.isUniqueConstraintIndex(index)) {
                    AccessIndex copy = new AccessIndex();
                    copy.copyIndex(index);
                    copy.setTableName(temporaryName);
                    uniqueIndexes.add(copy);
                } else {
                    plainIndexes.add(index);
                }
            }
        }
        script.append(AccessTableCreateSqlGenerator.createTable(temporaryName, retainedColumns, checks,
                        foreignKeys, uniqueIndexes))
                .append(";\n");
        List<String> targetColumns = new ArrayList<>();
        List<String> sourceColumns = new ArrayList<>();
        for (DBColumn column : retainedColumns) {
            if (!column.isCreated()) {
                String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
                targetColumns.add(AccessDdlUtil.quote(column.getName()));
                sourceColumns.add(AccessDdlUtil.quote(sourceName));
            }
        }
        if (!targetColumns.isEmpty()) {
            script.append("INSERT INTO ").append(AccessDdlUtil.quote(temporaryName))
                    .append(" (").append(String.join(", ", targetColumns)).append(")\nSELECT ")
                    .append(String.join(", ", sourceColumns)).append(" FROM ")
                    .append(AccessDdlUtil.quote(originalName)).append(";\n");
        }
        script.append("DROP TABLE ").append(AccessDdlUtil.quote(originalName)).append(";\n");
        script.append("ALTER TABLE ").append(AccessDdlUtil.quote(temporaryName))
                .append(" RENAME TO ").append(AccessDdlUtil.quote(tableName)).append(";\n");
        for (DBIndex index : plainIndexes) {
            AccessIndex copy = new AccessIndex();
            copy.copyIndex(index);
            copy.setTableName(tableName);
            String definition = AccessDdlUtil.indexDefinition(copy, tableName);
            if (StringUtil.isNotBlank(definition)) {
                script.append(definition).append(";\n");
            }
        }
        this.sqlBuilder.append(script.toString().trim());
    }
}
