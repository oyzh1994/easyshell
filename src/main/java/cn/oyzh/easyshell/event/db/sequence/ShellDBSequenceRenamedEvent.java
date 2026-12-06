package cn.oyzh.easyshell.event.db.sequence;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库序列已重命名事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBSequenceRenamedEvent extends Event<String> implements ShellDBObjectChangedEvent {
    /**
     * 数据库节点
     */
    private ShellDBSequenceTreeItem<?, ?,?, ?> dbItem;

    /**
     * 新序列名称
     */
    private String newSequenceName;

    /**
     * 获取NewSequence名称
     *
     * @return 获取到的NewSequence名称
     */
    public String getNewSequenceName() {
        return newSequenceName;
    }

    /**
     * 设置NewSequence名称
     *
     * @param newSequenceName newSequence名称
     */
    public void setNewSequenceName(String newSequenceName) {
        this.newSequenceName = newSequenceName;
    }

    /**
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String sequenceName() {
        return this.data();
    }

    /**
     * 获取数据库节点
     *
     * @return 数据库节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBTreeItem<?, ?> getDbItem() {
        return this.dbItem == null ? null : ((ShellDBTreeItem) this.dbItem).scopeItem();
    }

    /**
     * 设置数据库Item
     *
     * @param dbItem 数据库Item
     */
    public void setDbItem(ShellDBSequenceTreeItem<?, ?, ?, ?> dbItem) {
        this.dbItem = dbItem;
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
        return ShellDBObjectAction.RENAMED;
    }
}
