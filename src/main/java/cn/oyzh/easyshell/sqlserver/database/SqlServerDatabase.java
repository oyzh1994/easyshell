package cn.oyzh.easyshell.sqlserver.database;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.object.DBObjectUtil;
import javafx.beans.property.SimpleStringProperty;

/**
 * SqlServer数据库
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class SqlServerDatabase extends DBObject implements DBDatabase {

    /**
     * 获取所有者
     *
     * @return 所有者
     */
    public String getOwner() {
        return this.getDataString("owner");
    }

    /**
     * 设置所有者
     *
     * @param owner 所有者
     */
    public void setOwner(String owner) {
        DBObjectUtil.setString(this, "owner", owner);
    }

    /**
     * 获取所有者属性
     *
     * @return 所有者属性
     */
    public SimpleStringProperty ownerProperty() {
        return DBObjectUtil.stringProperty(this, "owner");
    }

    /**
     * 获取排序规则
     *
     * @return 排序规则
     */
    public String getCollation() {
        return this.getDataString("collation");
    }

    /**
     * 设置排序规则
     *
     * @param collation 排序规则
     */
    public void setCollation(String collation) {
        DBObjectUtil.setString(this, "collation", collation);
    }

    /**
     * 获取排序规则属性
     *
     * @return 排序规则属性
     */
    public SimpleStringProperty collationProperty() {
        return DBObjectUtil.stringProperty(this, "collation");
    }

    /**
     * 获取注释
     *
     * @return 注释
     */
    public String getComment() {
        return this.getDataString("comment");
    }

    /**
     * 设置注释
     *
     * @param comment 注释
     */
    public void setComment(String comment) {
        DBObjectUtil.setString(this, "comment", comment);
    }
}
