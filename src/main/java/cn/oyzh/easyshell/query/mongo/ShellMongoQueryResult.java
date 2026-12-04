package cn.oyzh.easyshell.query.mongo;

import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.util.mongo.ShellMongoRecordUtil;
import cn.oyzh.fx.db.query.DBQueryResult;

import java.util.Collections;
import java.util.List;

/**
 * mongo查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellMongoQueryResult extends DBQueryResult {

    @Override
    public DBColumns<MongoColumn> getColumns() {
        return (DBColumns<MongoColumn>) super.getColumns();
    }

    @Override
    public List<MongoRecord> getRecords() {
        return (List<MongoRecord>) super.getRecords();
    }

    /**
     * 解析结果
     *
     * @param records 行列表
     */
    public void parseResult(List<MongoRecord> records) {
        this.records = records;
        this.columns = ShellMongoRecordUtil.columns(records);
    }
}
