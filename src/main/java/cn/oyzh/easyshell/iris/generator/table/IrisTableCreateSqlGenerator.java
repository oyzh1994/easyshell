package cn.oyzh.easyshell.iris.generator.table;

import java.util.ArrayList;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.List;

/**
 * InterSystems IRIS建表SQL生成器
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    public IrisTableCreateSqlGenerator() {
        super(DBDialect.IRIS);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        IrisTable table = (IrisTable) param.getTable();
        String schema = StringUtil.isNotBlank(param.schema()) ? param.schema() : table.getSchema();
        String tableSql = ShellIrisHelper.qualify(schema, param.tableName());
        StringBuilder builder = new StringBuilder("CREATE TABLE ").append(tableSql).append(" (\n");
        List<String> items = new ArrayList<>();
        if (param.hasColumns()) {
            for (DBColumn column : param.getColumns()) {
                if (column == null || column.isDeleted()) {
                    continue;
                }
                items.add("    " + ShellIrisHelper.columnDefinition(column, true));
            }
        }
        if (CollectionUtil.isNotEmpty(param.primaryKeys())) {
            List<String> pks = new ArrayList<>();
            for (DBColumn column : param.primaryKeys()) {
                if (column != null && !column.isDeleted()) {
                    pks.add(ShellIrisHelper.quote(column.getName()));
                }
            }
            if (!pks.isEmpty()) {
                items.add("    PRIMARY KEY (" + String.join(", ", pks) + ")");
            }
        }
        if (param.hasForeignKey()) {
            for (DBForeignKey foreignKey : param.getForeignKeys()) {
                if (foreignKey == null || foreignKey.isDeleted()) {
                    continue;
                }
                items.add("    " + ShellIrisHelper.foreignKeyDefinitionSql(foreignKey, schema));
            }
        }
        builder.append(String.join(",\n", items)).append("\n)");
        this.sqlBuilder.append(builder);
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                this.sqlList.add(IrisTableAlertSqlGenerator.createIndexSql(index, tableSql));
            }
        }
        if (param.hasTrigger()) {
            for (DBTrigger trigger : param.getTriggers()) {
                if (trigger == null || trigger.isDeleted() || StringUtil.isBlank(trigger.getDefinition())) {
                    continue;
                }
                this.sqlList.add(ShellIrisHelper.buildTriggerCreateSql(schema, trigger.getName(), param.tableName(),
                        ShellIrisHelper.triggerTiming(trigger), ShellIrisHelper.triggerEvents(trigger), trigger.getDefinition()));
            }
        }
    }
}
