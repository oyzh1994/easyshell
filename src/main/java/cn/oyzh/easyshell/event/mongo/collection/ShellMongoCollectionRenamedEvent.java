package cn.oyzh.easyshell.event.mongo.collection;

import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * mongodb集合已重命名事件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoCollectionRenamedEvent extends Event<String> implements EventFormatter {

    /**
     * 数据库节点
     */
    private ShellMongoDatabaseTreeItem dbItem;

    /**
     * 新集合名称
     */
    private String newCollectionName;

    /**
     * 获取NewCollection名称
     *
     * @return 获取到的NewCollection名称
     */
    public String getNewCollectionName() {
        return newCollectionName;
    }

    /**
     * 设置NewCollection名称
     *
     * @param newCollectionName newCollection名称
     */
    public void setNewCollectionName(String newCollectionName) {
        this.newCollectionName = newCollectionName;
    }

    /**
     * 获取集合名称
     *
     * @return 集合名称
     */
    public String tableName() {
        return this.data();
    }

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String dbName() {
        return this.dbItem.dbName();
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

    @Override
    public String eventFormat() {
return ShellI18nHelper.eventCollectionRenamed(this.tableName(), this.getNewCollectionName());
    }

}
