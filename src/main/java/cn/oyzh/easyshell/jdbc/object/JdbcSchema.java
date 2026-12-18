package cn.oyzh.easyshell.jdbc.object;

import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBObject;

/**
 * 通用 JDBC 模式（schema）模型。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class JdbcSchema extends DBObject implements DBSchema {

    /**
     * 构造JdbcSchema实例
     */
    public JdbcSchema() {
    }

    /**
     * 构造JdbcSchema实例
     *
     * @param dbName 数据库名称
     * @param name   模式名称
     */
    public JdbcSchema(String dbName, String name) {
        this.setDbName(dbName);
        this.setName(name);
    }
}
