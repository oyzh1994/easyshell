package cn.oyzh.easyshell.trino.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Trino 数据库。
 * <p>
 * Trino 的 database 对应 catalog 层级（{@code SHOW CATALOGS}），catalog 由服务端连接器配置定义，
 * SQL 层不能创建或删除；对象名以 {@code "catalog"."schema"."table"} 形式限定。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoDatabase extends DBObject implements DBDatabase {

    /**
     * 获取所有者
     *
     * @return 所有者
     */
    public String getOwner() {
        return this.getDataString("owner");
    }

    /**
     * 设置所有者
     *
     * @param owner 所有者
     */
    public void setOwner(String owner) {
        this.putData("owner", owner);
    }
}
