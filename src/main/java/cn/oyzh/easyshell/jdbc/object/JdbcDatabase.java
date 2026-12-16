package cn.oyzh.easyshell.jdbc.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;

/**
 * 通用 JDBC 数据库（catalog）模型。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class JdbcDatabase extends DBObject implements DBDatabase {

    /**
     * 数据库名称
     */
    public JdbcDatabase() {
    }

    /**
     * 构造JdbcDatabase实例
     *
     * @param name 数据库名称
     */
    public JdbcDatabase(String name) {
        this.setName(name);
    }
}
