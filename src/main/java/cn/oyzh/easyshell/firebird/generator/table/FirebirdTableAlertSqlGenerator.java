package cn.oyzh.easyshell.firebird.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Firebird表结构修改SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    public FirebirdTableAlertSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        FirebirdTable table = (FirebirdTable) param.getTable();
        String tableName = param.tableName();
        String tableSql = DBUtil.wrap(tableName, this.getDialect());
        // 字段
        if (param.columnChanged()) {
            this.columnHandle(param, tableName, tableSql);
        }
        // 主键
        if (param.primaryKeyChanged()) {
            this.primaryKeyHandle(param, tableName, tableSql);
        }
        // 索引
        if (param.hasIndex()) {
            this.indexHandle(param, tableName, tableSql);
        }
        // 外键
        if (param.hasForeignKey()) {
            this.foreignKeyHandle(param, tableSql);
        }
        // 检查约束
        if (param.hasCheck()) {
            this.checkHandle(param, tableSql);
        }
        // 触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param, tableName);
        }
        // 表注释
        if (table.isCommentChanged()) {
            this.sqlList.add(commentSql("TABLE", tableSql, null, table.getComment()));
        }
    }

    private void columnHandle(DBTableAlertParam<?> param, String tableName, String tableSql) {
        // 改名
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && column.isNameChanged()
                    && StringUtil.isNotBlank(column.originalName())) {
                this.sqlList.add("ALTER TABLE " + tableSql + " ALTER "
                        + DBUtil.wrap(column.originalName(), this.getDialect()) + " TO "
                        + DBUtil.wrap(column.getName(), this.getDialect()));
            }
        }
        // 删除
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isDeleted(column)) {
                String dropName = StringUtil.blankToDefault(column.originalName(), column.getName());
                this.sqlList.add("ALTER TABLE " + tableSql + " DROP "
                        + DBUtil.wrap(dropName, this.getDialect()));
            }
        }
        // 新增
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isCreated(column)) {
                this.sqlList.add("ALTER TABLE " + tableSql + " ADD "
                        + ShellFirebirdHelper.columnDefinition(column, true, true));
                this.sqlList.addAll(ShellFirebirdHelper.sequenceTriggerSql(tableName, column));
                if (StringUtil.isNotBlank(column.getComment())) {
                    this.sqlList.add(commentSql("COLUMN", tableSql,
                            DBUtil.wrap(column.getName(), this.getDialect()), column.getComment()));
                }
            }
        }
        // 修改
        for (DBColumn column : param.getColumns()) {
            if (!DBObjectList.isChanged(column)) {
                continue;
            }
            String colSql = DBUtil.wrap(column.getName(), this.getDialect());
            String prefix = "ALTER TABLE " + tableSql + " ALTER " + colSql;
            boolean typeChanged = !StringUtil.equalsIgnoreCase(column.originalType(), column.getType())
                    || !java.util.Objects.equals(column.originalSize(), column.getSize())
                    || !java.util.Objects.equals(column.originalDigits(), column.getDigits());
            if (typeChanged) {
                this.sqlList.add(prefix + " TYPE " + ShellFirebirdHelper.columnType(column));
            }
            if (column.isNullableChanged()) {
                this.sqlList.add(prefix + (column.isNullable() ? " DROP NOT NULL" : " SET NOT NULL"));
            }
            if (column.isDefaultValueChanged()) {
                String defaultValue = ShellFirebirdHelper.defaultValueSql(column);
                if (defaultValue == null) {
                    this.sqlList.add(prefix + " DROP DEFAULT");
                } else {
                    this.sqlList.add(prefix + " SET DEFAULT " + defaultValue);
                }
            }
            if (column.isAutoIncrementChanged()) {
                if (column.isAutoIncrement()) {
                    // Firebird 不支持对已有列 ADD GENERATED ... AS IDENTITY，新增自增统一改为序列 + 触发器
                    String sequenceName = ShellFirebirdHelper.shorten(tableName + "_" + column.getName() + "_SEQ", 63);
                    String triggerName = ShellFirebirdHelper.shorten("BI_" + tableName + "_" + column.getName(), 63);
                    String wrapSeq = DBUtil.wrap(sequenceName, getDialect());
                    String wrapTable = DBUtil.wrap(tableName, getDialect());
                    String wrapColumn = DBUtil.wrap(column.getName(), getDialect());
                    this.sqlList.add("CREATE SEQUENCE " + wrapSeq + " START WITH 1 INCREMENT BY 1");
                    this.sqlList.add("CREATE OR ALTER TRIGGER " + DBUtil.wrap(triggerName, getDialect())
                            + " FOR " + wrapTable + " ACTIVE BEFORE INSERT POSITION 0 AS BEGIN "
                            + "IF (NEW." + wrapColumn + " IS NULL) THEN NEW." + wrapColumn
                            + " = NEXT VALUE FOR " + wrapSeq + "; END");
                } else {
                    this.sqlList.add(prefix + " DROP IDENTITY");
                }
            }
            if (column.isCommentChanged()) {
                this.sqlList.add(commentSql("COLUMN", tableSql, colSql, column.getComment()));
            }
        }
    }

    private void primaryKeyHandle(DBTableAlertParam<?> param, String tableName, String tableSql) {
        if (param.isExistPrimaryKey() && param.getPrimaryKeys() != null) {
            for (String primaryKey : param.getPrimaryKeys()) {
                this.sqlList.add("ALTER TABLE " + tableSql + " DROP CONSTRAINT "
                        + DBUtil.wrap(primaryKey, this.getDialect()));
            }
        }
        if (param.primaryKeys() != null && !param.primaryKeys().isEmpty()) {
            StringBuilder builder = new StringBuilder("ALTER TABLE ").append(tableSql)
                    .append(" ADD CONSTRAINT ")
                    .append(DBUtil.wrap(ShellFirebirdHelper.shorten("PK_" + tableName, 63), this.getDialect()))
                    .append(" PRIMARY KEY (");
            boolean first = true;
            for (DBColumn column : param.primaryKeys()) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                if (!first) {
                    builder.append(", ");
                }
                first = false;
                builder.append(DBUtil.wrap(column.getName(), this.getDialect()));
            }
            builder.append(")");
            this.sqlList.add(builder.toString());
        }
    }

    private void indexHandle(DBTableAlertParam<?> param, String tableName, String tableSql) {
        for (DBIndex index : param.getIndexes()) {
            if (index == null) {
                continue;
            }
            if (DBObjectList.isDeleted(index)) {
                this.sqlList.add("DROP INDEX " + DBUtil.wrap(index.originalName(), this.getDialect()));
            }
        }
        for (DBIndex index : param.getIndexes()) {
            if (index == null) {
                continue;
            }
            if (DBObjectList.isCreated(index)) {
                this.sqlList.add(this.createIndexSql(index, tableSql));
            }
        }
        for (DBIndex index : param.getIndexes()) {
            if (index == null || !DBObjectList.isChanged(index)) {
                continue;
            }
            String oldName = StringUtil.blankToDefault(index.originalName(), index.getName());
            this.sqlList.add("DROP INDEX " + DBUtil.wrap(oldName, this.getDialect()));
            this.sqlList.add(this.createIndexSql(index, tableSql));
        }
    }

    private String createIndexSql(DBIndex index, String tableSql) {
        StringBuilder builder = new StringBuilder("CREATE ");
        if (index.isUnique()) {
            builder.append("UNIQUE ");
        }
        builder.append("INDEX ")
                .append(DBUtil.wrap(index.getName(), this.getDialect()))
                .append(" ON ").append(tableSql).append(" (");
        boolean first = true;
        for (DBIndexColumn column : index.getColumns()) {
            if (!first) {
                builder.append(", ");
            }
            first = false;
            builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
        }
        return builder.append(")").toString();
    }

    private void foreignKeyHandle(DBTableAlertParam<?> param, String tableSql) {
        for (DBForeignKey foreignKey : param.getForeignKeys()) {
            if (foreignKey == null) {
                continue;
            }
            if (DBObjectList.isDeleted(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                String oldName = StringUtil.blankToDefault(foreignKey.originalName(), foreignKey.getName());
                this.sqlList.add("ALTER TABLE " + tableSql + " DROP CONSTRAINT "
                        + DBUtil.wrap(oldName, this.getDialect()));
            }
            if (DBObjectList.isCreated(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                StringBuilder builder = new StringBuilder("ALTER TABLE ").append(tableSql)
                        .append(" ADD CONSTRAINT ")
                        .append(DBUtil.wrap(foreignKey.getName(), this.getDialect()))
                        .append(" FOREIGN KEY (");
                appendNames(builder, foreignKey.getColumns());
                builder.append(") REFERENCES ")
                        .append(DBUtil.wrap(foreignKey.getReferencedTable(), this.getDialect()))
                        .append(" (");
                appendNames(builder, foreignKey.getReferencedColumns());
                builder.append(")");
                if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())) {
                    builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy().toUpperCase());
                }
                if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())) {
                    builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy().toUpperCase());
                }
                this.sqlList.add(builder.toString());
            }
        }
    }

    private void appendNames(StringBuilder builder, java.util.List<String> names) {
        if (names == null) {
            return;
        }
        boolean first = true;
        for (String name : names) {
            if (!first) {
                builder.append(", ");
            }
            first = false;
            builder.append(DBUtil.wrap(name, this.getDialect()));
        }
    }

    private void checkHandle(DBTableAlertParam<?> param, String tableSql) {
        for (DBCheck check : param.getChecks()) {
            if (check == null) {
                continue;
            }
            if (DBObjectList.isDeleted(check) || DBObjectList.isChanged(check)) {
                String oldName = StringUtil.blankToDefault(check.originalName(), check.getName());
                this.sqlList.add("ALTER TABLE " + tableSql + " DROP CONSTRAINT "
                        + DBUtil.wrap(oldName, this.getDialect()));
            }
            if (DBObjectList.isCreated(check) || DBObjectList.isChanged(check)) {
                this.sqlList.add("ALTER TABLE " + tableSql + " ADD CONSTRAINT "
                        + DBUtil.wrap(check.getName(), this.getDialect()) + " CHECK (" + check.getClause() + ")");
            }
        }
    }

    private void triggerHandle(DBTableAlertParam<?> param, String tableName) {
        for (DBTrigger trigger : param.getTriggers()) {
            if (trigger == null) {
                continue;
            }
            if (DBObjectList.isDeleted(trigger)) {
                this.sqlList.add("DROP TRIGGER "
                        + DBUtil.wrap(StringUtil.blankToDefault(trigger.originalName(), trigger.getName()), this.getDialect()));
            }
            if (ShellTriggerHelper.isCreateRequired(trigger) && trigger.getDefinition() != null) {
                this.sqlList.add(ShellFirebirdHelper.triggerCreateSql(trigger, tableName));
                if (DBObjectList.isChanged(trigger) && trigger.isNameChanged()
                        && StringUtil.isNotBlank(trigger.originalName())) {
                    this.sqlList.add("DROP TRIGGER "
                            + DBUtil.wrap(trigger.originalName(), this.getDialect()));
                }
            }
            if (ShellTriggerHelper.shouldApplyEnabledSql(trigger)) {
                String sql = ShellTriggerHelper.enabledSql(this.getDialect(), param.getSchema(), tableName,
                        trigger.getName(), ShellTriggerHelper.isEnabled(trigger));
                if (StringUtil.isNotBlank(sql)) {
                    this.sqlList.add(sql);
                }
            }
        }
    }

    private String commentSql(String type, String tableSql, String columnSql, String comment) {
        String target = tableSql + (columnSql == null ? "" : "." + columnSql);
        if (StringUtil.isBlank(comment)) {
            return "COMMENT ON " + type + " " + target + " IS NULL";
        }
        return "COMMENT ON " + type + " " + target + " IS "
                + DBUtil.wrapData(comment, this.getDialect());
    }
}