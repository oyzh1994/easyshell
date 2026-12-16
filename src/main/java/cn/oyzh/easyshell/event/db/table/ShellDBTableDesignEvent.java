package cn.oyzh.easyshell.event.db.table;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.table.DBTable;

/**
 * 数据库表设计事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBTableDesignEvent extends Event<DBTable> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 需要选中的表设计页签标识
     */
    private String subTabId;

    /**
     * 需要选中的子对象名称
     */
    private String itemName;

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.data() == null ? null : this.data().getName();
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

    /**
     * 获取需要选中的表设计页签标识
     *
     * @return 页签标识
     */
    public String getSubTabId() {
        return this.subTabId;
    }

    /**
     * 设置需要选中的表设计页签标识
     *
     * @param subTabId 页签标识
     */
    public void setSubTabId(String subTabId) {
        this.subTabId = subTabId;
    }

    /**
     * 获取需要选中的子对象名称
     *
     * @return 子对象名称
     */
    public String getItemName() {
        return this.itemName;
    }

    /**
     * 设置需要选中的子对象名称
     *
     * @param itemName 子对象名称
     */
    public void setItemName(String itemName) {
        this.itemName = itemName;
    }
}
