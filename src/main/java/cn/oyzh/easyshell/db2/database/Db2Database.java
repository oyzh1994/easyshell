package cn.oyzh.easyshell.db2.database;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.object.DBObjectUtil;
import javafx.beans.property.SimpleStringProperty;

/**
 * Db2数据库
 * <p>
 * DB2 一个连接只对应一个库，库维度仅作为树上的入口保留，因此这里只保留库名称、
 * 所属实例与注释等展示性信息，不提供排序规则/字符集等实例级参数。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class Db2Database extends DBObject implements DBDatabase {

    /**
     * 获取所属实例
     *
     * @return 所属实例
     */
    public String getInstance() {
        return this.getDataString("instance");
    }

    /**
     * 设置所属实例
     *
     * @param instance 所属实例
     */
    public void setInstance(String instance) {
        DBObjectUtil.setString(this, "instance", instance);
    }

    /**
     * 获取所属实例属性
     *
     * @return 所属实例属性
     */
    public SimpleStringProperty instanceProperty() {
        return DBObjectUtil.stringProperty(this, "instance");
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
