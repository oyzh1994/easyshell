package cn.oyzh.easyshell.mongo.user;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;

import java.util.List;

/**
 *
 * @author oyzh
 * @since 2026-07-02
 */
public class MongoUser implements ObjectCopier<MongoUser>, ObjectComparator<MongoUser> {

    private String db;

    private String user;

    private String password;

    private List<MongoUserRole> roles;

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
     * 获取用户
     *
     * @return 获取到的用户
     */
    public String getUser() {
        return user;
    }

    /**
     * 设置用户
     *
     * @param user 用户
     */
    public void setUser(String user) {
        this.user = user;
    }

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

    /**
     * 获取Roles
     *
     * @return 获取到的Roles
     */
    public List<MongoUserRole> getRoles() {
        return roles;
    }

    /**
     * 设置Roles
     *
     * @param roles 参数
     */
    public void setRoles(List<MongoUserRole> roles) {
        this.roles = roles;
    }

    @Override
    public void copy(MongoUser t1) {
        if (t1 != null) {
            this.setRoles(t1.getRoles());
            this.setPassword(t1.getPassword());
        }
    }

    @Override
    public boolean compare(MongoUser t1) {
        if (t1 == null) {
            return false;
        }
        if (t1 == this) {
            return true;
        }
        if (!StringUtil.equals(this.getDb(), t1.getDb())) {
            return false;
        }
        return StringUtil.equals(this.getUser(), t1.getUser());
    }
}
