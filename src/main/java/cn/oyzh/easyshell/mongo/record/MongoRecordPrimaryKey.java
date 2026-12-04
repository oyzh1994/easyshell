package cn.oyzh.easyshell.mongo.record;

import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * Mongo 记录主键
 * <p>
 * MongoDB 以 _id 作为主键，此处仅用于满足记录查询参数的泛型约束。
 *
 * @author oyzh
 * @since 2026-12-04
 */
public class MongoRecordPrimaryKey extends DBRecordPrimaryKey<MongoColumn> {
}
