package cn.oyzh.easyshell.db2.schema;


import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBDatabaseObject;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2数据库模式
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class Db2Schema extends DBObject implements DBSchema {

    /** 新建用户密码或修改后的用户密码 */
    private String password;

    /**
     * 获取密码
     *
     * @return 获取到的密码
     */
    public String getPassword() {
        return password;
    }

    /**
     * 设置密码
     *
     * @param password 密码
     */
    public void setPassword(String password) {
        this.password = password;
    }
}
