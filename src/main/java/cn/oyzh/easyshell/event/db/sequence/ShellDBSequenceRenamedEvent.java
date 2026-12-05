package cn.oyzh.easyshell.event.db.sequence;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库序列已重命名事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBSequenceRenamedEvent extends Event<String> {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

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
