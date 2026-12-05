package cn.oyzh.easyshell.mongo.user;

/**
 *
 * @author oyzh
 * @since 2026-07-02
 */
public class MongoUserRole {

    private String db;

    private String role;

    /**
     * 获取数据库
     *
     * @return 获取到的数据库
     */
    public String getDb() {
        return db;
    }

    /**
     * 设置数据库
     *
     * @param db 数据库
     */
    public void setDb(String db) {
        this.db = db;
    }

    /**
     * 获取Role
     *
     * @return 获取到的Role
     */
    public String getRole() {
        return role;
    }

    /**
     * 设置Role
     *
     * @param role 参数
     */
    public void setRole(String role) {
        this.role = role;
    }
}
