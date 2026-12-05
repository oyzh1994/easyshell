package cn.oyzh.easyshell.event.db.function;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库函数已重命名事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBFunctionRenamedEvent extends Event<String> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 新函数名称
     */
    private String newFunctionName;

    /**
     * 获取NewFunction名称
     *
     * @return 获取到的NewFunction名称
     */
    public String getNewFunctionName() {
        return newFunctionName;
    }

    /**
     * 设置NewFunction名称
     *
     * @param newFunctionName newFunction名称
     */
    public void setNewFunctionName(String newFunctionName) {
        this.newFunctionName = newFunctionName;
    }

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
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
