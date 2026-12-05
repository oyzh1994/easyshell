package cn.oyzh.easyshell.event.mongo.view;

import cn.oyzh.easyshell.mongo.view.MongoView;
import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.event.Event;

/**
 * MongoDB 视图设计事件。
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoViewDesignEvent extends Event<MongoView> {

    private ShellMongoDatabaseTreeItem dbItem;

    /**
     * 获取视图名称
     *
     * @return 结果字符串
     */
    public String viewName() {
        return this.data().getName();
    }

    /**
     * 获取数据库Item
     *
     * @return 获取到的数据库Item
     */
    public ShellMongoDatabaseTreeItem getDbItem() {
        return dbItem;
    }

    /**
     * 设置数据库Item
     *
     * @param dbItem 数据库Item
     */
    public void setDbItem(ShellMongoDatabaseTreeItem dbItem) {
        this.dbItem = dbItem;
    }
}
