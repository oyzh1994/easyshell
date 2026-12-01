package cn.oyzh.easyshell.db2.schema;


import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.fx.db.DBSchema;

/**
 * Db2数据库模式
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2Schema implements DBSchema {

    /**
     * 模式名称
     */
    private String name;

    /** 新建用户密码或修改后的用户密码 */
    private String password;

    @Override
    public String getName() {
        return name;
    }

    @Override
    public void setName(String name) {
        name = StringUtil.trim(name);
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
