package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.object.DBObjectUtil;
import javafx.beans.property.SimpleStringProperty;

/**
 * CockroachDB数据库
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBDatabase extends DBObject implements DBDatabase {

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
     * 获取字符集编码
     *
     * @return 字符集编码
     */
    public String getEncoding() {
        return this.getDataString("encoding");
    }

    /**
     * 设置字符集编码
     *
     * @param encoding 字符集编码
     */
    public void setEncoding(String encoding) {
        DBObjectUtil.setString(this, "encoding", encoding);
    }

    /**
     * 获取字符集编码属性
     *
     * @return 字符集编码属性
     */
    public SimpleStringProperty encodingProperty() {
        return DBObjectUtil.stringProperty(this, "encoding");
    }

    /**
     * 获取排序规则
     *
     * @return 排序规则
     */
    public String getCollate() {
        return this.getDataString("collate");
    }

    /**
     * 设置排序规则
     *
     * @param collate 排序规则
     */
    public void setCollate(String collate) {
        DBObjectUtil.setString(this, "collate", collate);
    }

    /**
     * 获取字符分类
     *
     * @return 字符分类
     */
    public String getCtype() {
        return this.getDataString("ctype");
    }

    /**
     * 设置字符分类
     *
     * @param ctype 字符分类
     */
    public void setCtype(String ctype) {
        DBObjectUtil.setString(this, "ctype", ctype);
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

    /**
     * 是否为模板库
     *
     * @return 结果
     */
    public boolean isTemplate() {
        return Boolean.TRUE.equals(this.getDataBoolean("template"));
    }

    /**
     * 设置是否为模板库
     *
     * @param template 是否为模板库
     */
    public void setTemplate(boolean template) {
        DBObjectUtil.setBoolean(this, "template", template);
    }
}
