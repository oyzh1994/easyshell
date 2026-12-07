package cn.oyzh.easyshell.event.db.view;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库视图已重命名事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBViewRenamedEvent extends Event<String> implements ShellDBObjectChangedEvent {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 新视图名称
     */
    private String newViewName;

    /**
     * 获取New视图名称
     *
     * @return 获取到的New视图名称
     */
    public String getNewViewName() {
        return newViewName;
    }

    /**
     * 设置New视图名称
     *
     * @param newViewName new视图名称
     */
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

    /**
     * 设置数据库Item
     *
     * @param dbItem 数据库Item
     */
    public void setDbItem(ShellDBTreeItem<?, ?> dbItem) {
        this.dbItem = dbItem;
    }

    @Override
    public DBDialect getDialect() {
        return this.getDbItem() == null ? null : this.getDbItem().getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.VIEW;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.RENAMED;
    }
}
