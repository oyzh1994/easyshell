package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Hsqldb 模式。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbSchema extends DBObject implements DBSchema {

    private String owner;

    public HsqldbSchema() {
    }

    public HsqldbSchema(String name) {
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
