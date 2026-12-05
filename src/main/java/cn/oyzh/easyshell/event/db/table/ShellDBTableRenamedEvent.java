package cn.oyzh.easyshell.event.db.table;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库表已重命名事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBTableRenamedEvent extends Event<String> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 新表名称
     */
    private String newTableName;

    /**
     * 获取New表名称
     *
     * @return 获取到的New表名称
     */
    public String getNewTableName() {
        return newTableName;
    }

    /**
     * 设置New表名称
     *
     * @param newTableName new表名称
     */
    public void setNewTableName(String newTableName) {
        this.newTableName = newTableName;
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.data();
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    public ShellDBTreeItem<?, ?> getDbItem() {
        return dbItem;
    }

    /**
     * 设置数据库Item
     *
     * @param dbItem 数据库Item
     */
    public void setDbItem(ShellDBTreeItem<?, ?> dbItem) {
        this.dbItem = dbItem;
    }
}
