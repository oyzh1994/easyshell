package cn.oyzh.easyshell.iris.generator.table;

import java.util.ArrayList;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.List;
import java.util.Objects;

/**
 * InterSystems IRIS表结构修改SQL生成器
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    public IrisTableAlertSqlGenerator() {
        super(DBDialect.IRIS);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        IrisTable table = (IrisTable) param.getTable();
        String schema = StringUtil.isNotBlank(param.schema()) ? param.schema() : table.getSchema();
        String oldTableSql = ShellIrisHelper.qualify(schema, param.tableName());
        String currentTableName = param.tableName();
        if (table.isNameChanged() && StringUtil.isNotBlank(table.originalName())) {
            String target = table.getName().matches("[A-Za-z_][A-Za-z0-9_]*") ? table.getName() : ShellIrisHelper.quote(table.getName());
            this.sqlList.add("ALTER TABLE " + oldTableSql + " RENAME " + target);
        }
        if (param.columnChanged()) {
            this.columnHandle(param, oldTableSql);
        }
        if (param.primaryKeyChanged()) {
            if (param.isExistPrimaryKey() || CollectionUtil.isNotEmpty(param.getPrimaryKeys())) {
                this.sqlList.add("ALTER TABLE " + oldTableSql + " DROP PRIMARY KEY");
            }
            List<String> pks = new ArrayList<>();
            if (param.primaryKeys() != null) {
                for (DBColumn column : param.primaryKeys()) {
                    if (column != null && !column.isDeleted()) {
                        pks.add(ShellIrisHelper.quote(column.getName()));
                    }
                }
            }
            if (!pks.isEmpty()) {
                this.sqlList.add("ALTER TABLE " + oldTableSql + " ADD PRIMARY KEY (" + String.join(", ", pks) + ")");
            }
        }
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null) {
                    continue;
                }
                if (DBObjectList.isDeleted(index)) {
                    this.sqlList.add("DROP INDEX " + ShellIrisHelper.quote(StringUtil.blankToDefault(index.originalName(), index.getName())) + " ON " + oldTableSql);
                }
            }
            for (DBIndex index : param.getIndexes()) {
                if (index == null || DBObjectList.isDeleted(index)) {
                    continue;
                }
                if (DBObjectList.isChanged(index) && !DBObjectList.isCreated(index)) {
                    String oldName = StringUtil.blankToDefault(index.originalName(), index.getName());
                    this.sqlList.add("DROP INDEX " + ShellIrisHelper.quote(oldName) + " ON " + oldTableSql);
                    this.sqlList.add(createIndexSql(index, oldTableSql));
                } else if (DBObjectList.isCreated(index)) {
                    this.sqlList.add(createIndexSql(index, oldTableSql));
                }
            }
        }
        if (param.hasForeignKey()) {
            for (DBForeignKey fk : param.getForeignKeys()) {
                if (fk == null) {
                    continue;
                }
                if (DBObjectList.isDeleted(fk) || (DBObjectList.isChanged(fk) && !DBObjectList.isCreated(fk))) {
                    String oldName = StringUtil.blankToDefault(fk.originalName(), fk.getName());
                    this.sqlList.add("ALTER TABLE " + oldTableSql + " DROP CONSTRAINT " + ShellIrisHelper.quote(oldName));
                }
                if (DBObjectList.isCreated(fk) || (DBObjectList.isChanged(fk) && !DBObjectList.isDeleted(fk))) {
                    if (DBObjectList.isCreated(fk)) {
                        this.sqlList.add("ALTER TABLE " + oldTableSql + " ADD " + ShellIrisHelper.foreignKeyDefinitionSql(fk, schema));
                    }
                }
            }
            for (DBForeignKey fk : param.getForeignKeys()) {
                if (fk != null && DBObjectList.isChanged(fk) && !DBObjectList.isDeleted(fk) && !DBObjectList.isCreated(fk)) {
                    this.sqlList.add("ALTER TABLE " + oldTableSql + " ADD " + ShellIrisHelper.foreignKeyDefinitionSql(fk, schema));
                }
            }
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger == null) {
                    continue;
                }
                if (DBObjectList.isDeleted(trigger)) {
                    this.sqlList.add("DROP TRIGGER IF EXISTS " + ShellIrisHelper.qualify(schema, StringUtil.blankToDefault(trigger.originalName(), trigger.getName())));
                    continue;
                }
                if (DBObjectList.isCreated(trigger) || DBObjectList.isChanged(trigger) || trigger.isDefinitionChanged() || trigger.isPolicyChanged()) {
                    if (trigger.isNameChanged() && StringUtil.isNotBlank(trigger.originalName())) {
                        this.sqlList.add("DROP TRIGGER IF EXISTS " + ShellIrisHelper.qualify(schema, trigger.originalName()));
                    }
                    this.sqlList.add(ShellIrisHelper.buildTriggerCreateSql(schema, trigger.getName(), currentTableName,
                            ShellIrisHelper.triggerTiming(trigger), ShellIrisHelper.triggerEvents(trigger), trigger.getDefinition()));
                }
            }
        }
    }

    private void columnHandle(DBTableAlertParam<?> param, String tableSql) {
        for (DBColumn column : param.getColumns()) {
            if (column == null) {
                continue;
            }
            if (DBObjectList.isChanged(column) && column.isNameChanged() && StringUtil.isNotBlank(column.originalName())) {
                String newName = column.getName().matches("[A-Za-z_][A-Za-z0-9_]*") ? column.getName() : ShellIrisHelper.quote(column.getName());
                this.sqlList.add("ALTER TABLE " + tableSql + " ALTER COLUMN " + ShellIrisHelper.quote(column.originalName()) + " RENAME " + newName);
            }
        }
        for (DBColumn column : param.getColumns()) {
            if (column != null && DBObjectList.isDeleted(column)) {
                String dropName = StringUtil.blankToDefault(column.originalName(), column.getName());
                this.sqlList.add("ALTER TABLE " + tableSql + " DROP COLUMN " + ShellIrisHelper.quote(dropName));
            }
        }
        for (DBColumn column : param.getColumns()) {
            if (column != null && DBObjectList.isCreated(column)) {
                this.sqlList.add("ALTER TABLE " + tableSql + " ADD COLUMN " + ShellIrisHelper.columnDefinition(column, true));
            }
        }
        for (DBColumn column : param.getColumns()) {
            if (column == null || !DBObjectList.isChanged(column) || DBObjectList.isCreated(column) || DBObjectList.isDeleted(column)) {
                continue;
            }
            String prefix = "ALTER TABLE " + tableSql + " ALTER COLUMN " + ShellIrisHelper.quote(column.getName());
            boolean typeChanged = !StringUtil.equalsIgnoreCase(column.originalType(), column.getType())
                    || !Objects.equals(column.originalSize(), column.getSize())
                    || !Objects.equals(column.originalDigits(), column.getDigits());
            if (typeChanged) {
                this.sqlList.add(prefix + " " + ShellIrisHelper.columnType(column.getType(), column.getSize(), column.getDigits()));
            }
            if (column.isNullableChanged()) {
                this.sqlList.add(prefix + (column.isNullable() ? " NULL" : " NOT NULL"));
            }
            if (column.isDefaultValueChanged()) {
                String def = ShellIrisHelper.defaultValueSql(column);
                if (def.isEmpty()) {
                    this.sqlList.add(prefix + " DROP DEFAULT");
                } else {
                    this.sqlList.add(prefix + def);
                }
            }
        }
    }

    public static String createIndexSql(DBIndex index, String tableSql) {
        StringBuilder builder = new StringBuilder("CREATE ");
        boolean bitmap = "BITMAP".equalsIgnoreCase(index.getMethod()) || "BITMAP".equalsIgnoreCase(index.getType());
        if (index.isUnique() && !bitmap) {
            builder.append("UNIQUE ");
        }
        if (bitmap) {
            builder.append("BITMAP ");
        }
        builder.append("INDEX ").append(ShellIrisHelper.quote(index.getName()))
                .append(" ON ").append(tableSql).append(" (")
                .append(ShellIrisHelper.joinQuoted(ShellIrisHelper.indexColumnNames(index))).append(")");
        return builder.toString();
    }
}
