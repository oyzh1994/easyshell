package cn.oyzh.easyshell.event.db.procedure;

import cn.oyzh.easyshell.event.db.ShellDBObjectAction;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.Event;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库存储过程已重命名事件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBProcedureRenamedEvent extends Event<String> implements ShellDBObjectChangedEvent {
    /**
     * 数据库节点
     */
    private ShellDBTreeItem<?, ?> dbItem;

    /**
     * 新存储过程名称
     */
    private String newProcedureName;

    /**
     * 具体名称（DB2 重载过程用 SPECIFICNAME 唯一标识）
     */
    private String specificName;

    /**
     * 获取具体名称
     *
     * @return 具体名称
     */
    public String getSpecificName() {
        return specificName;
    }

    /**
     * 设置具体名称
     *
     * @param specificName 具体名称
     */
    public void setSpecificName(String specificName) {
        this.specificName = specificName;
    }

    /**
     * 获取NewProcedure名称
     *
     * @return 获取到的NewProcedure名称
     */
    public String getNewProcedureName() {
        return newProcedureName;
    }

    /**
     * 设置NewProcedure名称
     *
     * @param newProcedureName newProcedure名称
     */
    public void setNewProcedureName(String newProcedureName) {
        this.newProcedureName = newProcedureName;
    }

    /**
     * 获取存储过程名称
     *
     * @return 存储过程名称
     */
    public String procedureName() {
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
        return ShellDBObjectKind.PROCEDURE;
    }

    @Override
    public ShellDBObjectAction action() {
        return ShellDBObjectAction.RENAMED;
    }
}
