package cn.oyzh.easyshell.clickhouse.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.generator.ClickhouseDdlUtil;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.ArrayList;
import java.util.List;

/**
 * ClickHouse 修改表语句生成器。
 * <p>
 * ClickHouse 原生支持 ALTER TABLE 增删改列与重命名；修改表结构时按列差异生成
 * {@code ADD COLUMN / DROP COLUMN / RENAME COLUMN / MODIFY COLUMN}，并同步跳过索引与表重命名。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    public ClickhouseTableAlertSqlGenerator() {
        super(DBDialect.CLICKHOUSE);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String database = param.dbName();
        String originalName = StringUtil.blankToDefault(param.getTable().originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), param.getTable().getName());
        List<String> statements = new ArrayList<>();
        List<? extends DBColumn> columns = param.getColumns();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null) {
                    continue;
                }
                String qualified = ClickhouseDdlUtil.qualified(database, originalName);
                if (column.isDeleted()) {
                    statements.add("ALTER TABLE " + qualified + " DROP COLUMN IF EXISTS "
                            + ClickhouseDdlUtil.quote(column.getName()));
                    continue;
                }
                if (column.isCreated()) {
                    statements.add("ALTER TABLE " + qualified + " ADD COLUMN IF NOT EXISTS "
                            + ClickhouseDdlUtil.columnDefinition(column));
                    continue;
                }
                if (column.isColumnChanged()) {
                    String originalColumn = StringUtil.blankToDefault(column.originalName(), column.getName());
                    if (!StringUtil.equals(originalColumn, column.getName())) {
                        statements.add("ALTER TABLE " + qualified + " RENAME COLUMN "
                                + ClickhouseDdlUtil.quote(originalColumn) + " TO "
                                + ClickhouseDdlUtil.quote(column.getName()));
                    }
                    statements.add("ALTER TABLE " + qualified + " MODIFY COLUMN "
                            + ClickhouseDdlUtil.columnDefinition(column));
                }
            }
        }
        if (param.hasIndex() && param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null) {
                    continue;
                }
                if (index.isDeleted()) {
                    String sql = ClickhouseDdlUtil.dropIndexDefinition(database, originalName, index.originalName());
                    if (StringUtil.isBlank(sql)) {
                        sql = ClickhouseDdlUtil.dropIndexDefinition(database, originalName, index.getName());
                    }
                    if (StringUtil.isNotBlank(sql)) {
                        statements.add(sql);
                    }
                } else if (index.isCreated() || index.isNameChanged() || index.isColumnsChanged()) {
                    // ClickHouse 没有 RENAME INDEX / MODIFY INDEX，重命名或改表达式都必须先删旧索引再建新索引
                    if (!index.isCreated()) {
                        String oldIndexName = StringUtil.blankToDefault(index.originalName(), index.getName());
                        String drop = ClickhouseDdlUtil.dropIndexDefinition(database, originalName, oldIndexName);
                        if (StringUtil.isNotBlank(drop)) {
                            statements.add(drop);
                        }
                    }
                    String add = ClickhouseDdlUtil.addIndexDefinition(database, originalName, index);
                    if (StringUtil.isNotBlank(add)) {
                        statements.add(add);
                    }
                }
            }
        }
        if (!StringUtil.equals(originalName, tableName)) {
            statements.add("RENAME TABLE " + ClickhouseDdlUtil.qualified(database, originalName)
                    + " TO " + ClickhouseDdlUtil.qualified(database, tableName));
        }
        if (param.getTable() instanceof ClickhouseTable table) {
            String ttlSql = ClickhouseDdlUtil.ttlDefinition(database, tableName,
                    table.getOriginalDataString("ttl"), table.getTtl());
            if (StringUtil.isNotBlank(ttlSql)) {
                statements.add(ttlSql);
            }
            statements.addAll(ClickhouseDdlUtil.settingsDefinitions(database, tableName,
                    table.getOriginalDataString("settings"), table.getSettings()));
            if (table.isCommentChanged()) {
                statements.add(ClickhouseDdlUtil.commentDefinition(database, tableName, table.getComment()));
            }
        }
        StringBuilder script = new StringBuilder();
        for (String statement : statements) {
            if (StringUtil.isNotBlank(statement)) {
                script.append(ClickhouseDdlUtil.stripSemicolon(statement)).append(";\n");
            }
        }
        this.sqlBuilder.append(script.toString().trim());
    }
}