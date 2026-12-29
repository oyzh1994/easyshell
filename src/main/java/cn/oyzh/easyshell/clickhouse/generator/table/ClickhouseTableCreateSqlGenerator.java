package cn.oyzh.easyshell.clickhouse.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.generator.ClickhouseDdlUtil;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.List;

/**
 * ClickHouse 建表语句生成器。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    public ClickhouseTableCreateSqlGenerator() {
        super(DBDialect.CLICKHOUSE);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        String database = param.dbName();
        String tableName = param.tableName();
        DBColumns<? extends DBColumn> columns = param.getColumns();
        ClickhouseTable table = param.getTable() instanceof ClickhouseTable value ? value : null;
        String engine = table == null ? "MergeTree" : table.getEngine();
        String orderBy = table == null ? null : table.getOrderBy();
        String partitionBy = table == null ? null : table.getPartitionBy();
        String primaryKey = table == null ? null : table.getPrimaryKeyExpression();
        String sampleBy = table == null ? null : table.getSampleBy();
        String ttl = table == null ? null : table.getTtl();
        String settings = table == null ? null : table.getSettings();
        String comment = table == null ? null : table.getComment();
        List<? extends DBColumn> columnList = columns == null ? List.of() : columns.sortOfPosition();
        String definition = ClickhouseDdlUtil.tableDefinition(database, tableName, columnList,
                engine, orderBy, partitionBy, primaryKey, sampleBy, ttl, settings, comment);
        this.sqlBuilder.append(definition).append(';');
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String sql = ClickhouseDdlUtil.addIndexDefinition(database, tableName, index);
                if (StringUtil.isNotBlank(sql)) {
                    this.sqlList.add(sql + ";");
                }
            }
        }
    }
}