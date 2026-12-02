package cn.oyzh.easyshell.event.db.view;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库视图已重命名事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBViewRenamedEvent extends Event<String> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 新视图名称
     */
    private String newViewName;

    public String getNewViewName() {
        return newViewName;
    }

    public void setNewViewName(String newViewName) {
        this.newViewName = newViewName;
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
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

    public void setDbItem(ShellDBTreeItem<?, ?> dbItem) {
        this.dbItem = dbItem;
    }
}
