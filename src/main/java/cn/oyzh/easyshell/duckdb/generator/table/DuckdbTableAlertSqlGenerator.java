package cn.oyzh.easyshell.duckdb.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.duckdb.object.DuckdbColumn;
import cn.oyzh.easyshell.duckdb.object.DuckdbIndex;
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
 * DuckDB 修改表 SQL 生成器。
 * <p>
 * 仅新增普通列时使用 {@code ALTER TABLE ADD COLUMN}；涉及删列、改列、主键/自增变化、
 * 索引/检查/外键变更或表重命名时，采用临时表重建脚本（建临时表 → 复制数据 → 删旧表 → 改名 → 重建索引）。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    /**
     * 构造 DuckdbTableAlertSqlGenerator 实例
     */
    public DuckdbTableAlertSqlGenerator() {
        super(DBDialect.DUCKDB);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(param.getTable().originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), param.getTable().getName());
        if (!DuckdbDdlUtil.rebuildRequired(param)) {
            StringBuilder builder = new StringBuilder();
            if (param.getColumns() != null) {
                for (DBColumn column : param.getColumns()) {
                    if (column == null || column.isDeleted() || !column.isCreated()) {
                        continue;
                    }
                    builder.append("ALTER TABLE ").append(DuckdbDdlUtil.quote(originalName))
                            .append(" ADD COLUMN ").append(DuckdbDdlUtil.columnDefinition(column))
                            .append(";\n");
                }
            }
            List<String> statements = new ArrayList<>();
            String columnSql = builder.toString().trim();
            if (StringUtil.isNotBlank(columnSql)) {
                statements.add(columnSql);
            }
            if (param.hasTrigger()) {
                statements.addAll(DuckdbDdlUtil.triggerDiffStatements(
                        param.getSchema(), originalName, param.getTriggers()));
            }
            this.appendStatements(statements);
            return;
        }
        String temporaryName = "__easyshell_new_" + UUID.randomUUID().toString().replace("-", "");
        StringBuilder script = new StringBuilder();
        List<DBColumn> retainedColumns = DuckdbDdlUtil.effectiveColumns(param.getColumns());
        List<? extends DBCheck> checks = param.hasCheck() ? param.getChecks() : null;
        List<? extends DBForeignKey> foreignKeys = param.hasForeignKey() ? param.getForeignKeys() : null;
        List<DBIndex> uniqueIndexes = new ArrayList<>();
        List<DBIndex> plainIndexes = new ArrayList<>();
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                if (DuckdbDdlUtil.isUniqueConstraintIndex(index)) {
                    DuckdbIndex copy = new DuckdbIndex();
                    copy.copyIndex(index);
                    copy.setTableName(temporaryName);
                    uniqueIndexes.add(copy);
                } else {
                    plainIndexes.add(index);
                }
            }
        }
        script.append(DuckdbTableCreateSqlGenerator.createTable(temporaryName, retainedColumns, checks,
                        foreignKeys, uniqueIndexes))
                .append(";\n");
        List<String> targetColumns = new ArrayList<>();
        List<String> sourceColumns = new ArrayList<>();
        for (DBColumn column : retainedColumns) {
            if (!column.isCreated()) {
                String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
                targetColumns.add(DuckdbDdlUtil.quote(column.getName()));
                sourceColumns.add(DuckdbDdlUtil.quote(sourceName));
            }
        }
        if (!targetColumns.isEmpty()) {
            script.append("INSERT INTO ").append(DuckdbDdlUtil.quote(temporaryName))
                    .append(" (").append(String.join(", ", targetColumns)).append(")\nSELECT ")
                    .append(String.join(", ", sourceColumns)).append(" FROM ")
                    .append(DuckdbDdlUtil.quote(originalName)).append(";\n");
        }
        script.append("DROP TABLE ").append(DuckdbDdlUtil.quote(originalName)).append(";\n");
        script.append("ALTER TABLE ").append(DuckdbDdlUtil.quote(temporaryName))
                .append(" RENAME TO ").append(DuckdbDdlUtil.quote(tableName)).append(";\n");
        for (DBIndex index : plainIndexes) {
            DuckdbIndex copy = new DuckdbIndex();
            copy.copyIndex(index);
            copy.setTableName(tableName);
            // 不能沿用数据库回读的旧定义文本：设计页修改索引名称/列后，旧定义里仍是旧索引名与旧列，
            // 直接执行会按旧名重建，导致索引改名/改列保存后不生效。置空后按当前名称、列重新生成。
            copy.setDefinition(null);
            String definition = DuckdbDdlUtil.indexDefinition(copy, param.getSchema(), tableName);
            if (StringUtil.isNotBlank(definition)) {
                script.append(definition).append(";\n");
            }
        }
        if (param.hasTrigger()) {
            for (String triggerSql : DuckdbDdlUtil.triggerCreateStatements(
                    param.getSchema(), tableName, param.getTriggers())) {
                script.append(triggerSql).append(";\n");
            }
        }
        this.sqlBuilder.append(script.toString().trim());
    }

    private void appendStatements(List<String> statements) {
        if (statements == null || statements.isEmpty()) {
            return;
        }
        StringBuilder builder = new StringBuilder();
        for (String statement : statements) {
            if (StringUtil.isBlank(statement)) {
                continue;
            }
            builder.append(DuckdbDdlUtil.stripSemicolon(statement)).append(";\n");
        }
        this.sqlBuilder.append(builder.toString().trim());
    }
}
