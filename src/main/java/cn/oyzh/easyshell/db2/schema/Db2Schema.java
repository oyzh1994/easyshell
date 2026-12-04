package cn.oyzh.easyshell.db2.schema;


import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBDatabaseObject;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2数据库模式
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2Schema extends DBObject implements DBSchema {

    /** 新建用户密码或修改后的用户密码 */
    private String password;

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
