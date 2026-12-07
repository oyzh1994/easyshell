package cn.oyzh.easyshell.h2.object;

import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBObject;

/**
 * H2 模式。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class H2Schema extends DBObject implements DBSchema {

    private String owner;

    public H2Schema() {
    }

    public H2Schema(String name) {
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
