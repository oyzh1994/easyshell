package cn.oyzh.easyshell.firebird.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.firebird.ShellFirebirdHelper;
import cn.oyzh.easyshell.firebird.object.FirebirdTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Firebird建表SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    public FirebirdTableCreateSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        FirebirdTable table = (FirebirdTable) param.getTable();
        String tableName = param.tableName();
        String tableSql = DBUtil.wrap(tableName, this.getDialect());
        StringBuilder builder = new StringBuilder("CREATE TABLE ").append(tableSql).append(" (");
        boolean hasItem = false;
        // 字段
        if (param.hasColumns()) {
            for (DBColumn column : param.getColumns()) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                builder.append("\n    ")
                        .append(ShellFirebirdHelper.columnDefinition(column, true, true))
                        .append(",");
                hasItem = true;
                if (StringUtil.isNotBlank(column.getComment())) {
                    this.sqlList.add("COMMENT ON COLUMN " + tableSql + "."
                            + DBUtil.wrap(column.getName(), this.getDialect()) + " IS "
                            + DBUtil.wrapData(column.getComment(), this.getDialect()));
                }
            }
        }
        // 主键
        if (CollectionUtil.isNotEmpty(param.primaryKeys())) {
            builder.append("\n    PRIMARY KEY (");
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
            builder.append("),");
            hasItem = true;
        }
        // 外键
        if (param.hasForeignKey()) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey == null || foreignKey.isDeleted()) {
                    continue;
                }
                builder.append("\n    CONSTRAINT ")
                        .append(DBUtil.wrap(foreignKey.getName(), this.getDialect()))
                        .append(" FOREIGN KEY (");
                appendWrappedNames(builder, foreignKey.getColumns());
                builder.append(") REFERENCES ")
                        .append(DBUtil.wrap(foreignKey.getReferencedTable(), this.getDialect()))
                        .append(" (");
                appendWrappedNames(builder, foreignKey.getReferencedColumns());
                builder.append(")");
                if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())) {
                    builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy().toUpperCase());
                }
                if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())) {
                    builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy().toUpperCase());
                }
                builder.append(",");
                hasItem = true;
            }
        }
        // 检查约束
        if (param.hasCheck()) {
            for (DBCheck check : param.getChecks()) {
                if (check == null || check.isDeleted()) {
                    continue;
                }
                builder.append("\n    CONSTRAINT ")
                        .append(DBUtil.wrap(check.getName(), this.getDialect()))
                        .append(" CHECK (")
                        .append(check.getClause())
                        .append("),");
                hasItem = true;
            }
        }
        if (hasItem) {
            StringUtil.deleteLast(builder, ",");
        }
        builder.append("\n)");
        this.sqlBuilder.append(builder);
        // 索引
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                if (!DBObjectList.isCreated(index) && !DBObjectList.isChanged(index)) {
                    continue;
                }
                StringBuilder indexSql = new StringBuilder("CREATE ");
                if (index.isUnique()) {
                    indexSql.append("UNIQUE ");
                }
                indexSql.append("INDEX ")
                        .append(DBUtil.wrap(index.getName(), this.getDialect()))
                        .append(" ON ").append(tableSql).append(" (");
                ListHolder holder = new ListHolder(index.getColumns());
                boolean first = true;
                for (DBIndexColumn column : index.getColumns()) {
                    if (!first) {
                        indexSql.append(", ");
                    }
                    first = false;
                    indexSql.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
                }
                indexSql.append(")");
                this.sqlList.add(indexSql.toString());
            }
        }
        // 自增序列触发器模式
        if (param.hasColumns()) {
            for (DBColumn column : param.getColumns()) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                this.sqlList.addAll(ShellFirebirdHelper.sequenceTriggerSql(tableName, column));
            }
        }
        // 触发器
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger == null || trigger.isDeleted() || trigger.getDefinition() == null) {
                    continue;
                }
                this.sqlList.add(ShellFirebirdHelper.triggerCreateSql(trigger, tableName));
                if (!ShellTriggerHelper.isEnabled(trigger)) {
                    String enabledSql = ShellTriggerHelper.enabledSql(this.getDialect(), param.getSchema(),
                            tableName, trigger.getName(), false);
                    if (StringUtil.isNotBlank(enabledSql)) {
                        this.sqlList.add(enabledSql);
                    }
                }
            }
        }
        // 表注释
        if (StringUtil.isNotBlank(table.getComment())) {
            this.sqlList.add("COMMENT ON TABLE " + tableSql + " IS "
                    + DBUtil.wrapData(table.getComment(), this.getDialect()));
        }
    }

    /**
     * 追加包装后的字段名
     *
     * @param builder 构建器
     * @param names   字段名列表
     */
    private void appendWrappedNames(StringBuilder builder, java.util.List<String> names) {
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

    /**
     * 列表占位，避免无用变量告警
     */
    private static final class ListHolder {
        private final Object value;

        private ListHolder(Object value) {
            this.value = value;
        }
    }
}