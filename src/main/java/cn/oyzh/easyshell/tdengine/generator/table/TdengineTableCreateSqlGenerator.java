package cn.oyzh.easyshell.tdengine.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdengine.generator.TdengineDdlUtil;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableCreateParam;

/**
 * TDengine 建表语句生成器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineTableCreateSqlGenerator extends DBTableCreateSqlGenerator {

    public TdengineTableCreateSqlGenerator() {
        super(DBDialect.TDENGINE);
    }

    @Override
    protected void generateInner(DBTableCreateParam<?> param) {
        String database = param.dbName();
        String tableName = param.tableName();
        TdengineTable table = param.getTable() instanceof TdengineTable value ? value : null;
        if (table != null && table.isChild()) {
            throw new IllegalArgumentException("TDengine child table creation is not supported");
        }
        String definition = TdengineDdlUtil.tableDefinition(tableName, table, param.getColumns());
        this.sqlBuilder.append(definition).append(';');
        if (param.hasIndex()) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null || index.isDeleted()) {
                    continue;
                }
                String sql = TdengineDdlUtil.addIndexDefinition(database, tableName, index);
                if (StringUtil.isNotBlank(sql)) {
                    this.sqlList.add(sql + ";");
                }
            }
        }
    }
}
