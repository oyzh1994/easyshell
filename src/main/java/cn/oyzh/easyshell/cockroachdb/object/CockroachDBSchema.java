package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBDatabaseObject;
import cn.oyzh.fx.db.object.DBObject;

/**
 * CockroachDB数据库模式
 *
 * <p>CockroachDB 的模式隶属于库，因此同时维护所属库名称，作为模式的完整标识。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBSchema extends DBObject implements DBSchema, DBDatabaseObject {
}
