package cn.oyzh.easyshell.event.db.sequence;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库序列已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBSequenceDroppedEvent extends Event<ShellDBSequenceTreeItem<?, ?, ?, ?>> implements ShellDBObjectChangedEvent {
    /**
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String sequenceName() {
        return this.data() == null ? null : this.data().objectName();
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBTreeItem<?, ?> getDbItem() {
        return this.data() == null ? null : ((ShellDBTreeItem) this.data()).scopeItem();
    }

    @Override
    public DBDialect dialect() {
        return this.getDbItem() == null ? null : this.getDbItem().dialect();
    }

    @Override
    public ShellDBObjectKind objectKind() {
        return ShellDBObjectKind.SEQUENCE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.DROPPED;
    }
}
