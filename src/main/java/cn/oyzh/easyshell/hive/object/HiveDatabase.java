package cn.oyzh.easyshell.hive.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Hive 数据库。
 * <p>
 * Hive 的 database 同时承担 schema 层级（{@code SHOW DATABASES} / {@code USE db}），
 * 对象名以 {@code `db`.`table`} 形式限定。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveDatabase extends DBObject implements DBDatabase {

    /**
     * 获取存储位置
     *
     * @return 存储位置
     */
    public String getLocation() {
        return this.getDataString("location");
    }

    /**
     * 设置存储位置
     *
     * @param location 存储位置
     */
    public void setLocation(String location) {
        this.putData("location", location);
    }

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
