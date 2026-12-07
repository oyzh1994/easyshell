package cn.oyzh.easyshell.event.db.table;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库表已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBTableDroppedEvent extends Event<ShellDBTableTreeItem<?, ?, ?, ?>> implements ShellDBObjectChangedEvent {

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.data() == null ? null : this.data().objectName();
    }

    /**
     * 获取数据库节点
     * <p>
     * 与其它对象删除事件一致，从事件数据沿父链解析作用域节点。
     *
     * @return 数据库节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBTreeItem<?, ?> getDbItem() {
        return this.data() == null ? null : ((ShellDBTreeItem) this.data()).scopeItem();
    }

    @Override
    public DBDialect getDialect() {
        return this.getDbItem() == null ? null : this.getDbItem().getDialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.TABLE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.DROPPED;
    }
}
