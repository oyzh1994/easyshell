package cn.oyzh.easyshell.derby.object;

import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Derby 模式。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class DerbySchema extends DBObject implements DBSchema {

    private String owner;

    public DerbySchema() {
    }

    public DerbySchema(String name) {
        this.setName(name);
    }

    /**
     * 获取Owner
     *
     * @return 获取到的Owner
     */
    public String getOwner() {
        return this.owner;
    }

    /**
     * 设置Owner
     *
     * @param owner 参数
     */
    public void setOwner(String owner) {
        this.owner = owner;
    }
}
