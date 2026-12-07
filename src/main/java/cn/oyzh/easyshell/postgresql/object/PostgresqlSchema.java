package cn.oyzh.easyshell.postgresql.object;


import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBDatabaseObject;
import cn.oyzh.fx.db.object.DBObject;

/**
 * PostgreSQL数据库模式
 *
 * <p>PostgreSQL 的模式隶属于库，因此同时维护所属库名称，作为模式的完整标识。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class PostgresqlSchema extends DBObject implements DBSchema, DBDatabaseObject {
}
