package cn.oyzh.easyshell.event.db.view;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.view.DBView;

/**
 * 数据库视图已新增事件
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBViewAddedEvent extends Event<DBView> implements ShellDBObjectChangedEvent {

    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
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

    @Override
    public DBDialect getDialect() {
        return this.dbItem == null ? null : this.dbItem.getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.VIEW;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.ADDED;
    }
}
