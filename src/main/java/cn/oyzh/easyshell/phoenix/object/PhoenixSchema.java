package cn.oyzh.easyshell.phoenix.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Phoenix 模式（schema）。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class PhoenixSchema extends DBObject implements DBSchema {

    public PhoenixSchema() {
    }

    public PhoenixSchema(String name) {
        this.setName(name);
    }

    /**
     * 获取注释。
     *
     * @return 处理结果。
     */
    public String getComment() {
        return this.getDataString("comment");
    }

    /**
     * 设置注释。
     *
     * @param comment 注释。
     */
    public void setComment(String comment) {
        this.putData("comment", comment);
    }
}
