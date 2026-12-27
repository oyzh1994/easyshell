package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.object.DBObject;

/**
 * DuckDB 模式（schema）。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DuckdbSchema extends DBObject implements DBSchema {

    public DuckdbSchema() {
    }

    public DuckdbSchema(String name) {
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