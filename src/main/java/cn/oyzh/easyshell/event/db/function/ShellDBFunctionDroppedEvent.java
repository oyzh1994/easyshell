package cn.oyzh.easyshell.event.db.function;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.event.Event;

/**
 * 数据库函数已删除事件
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBFunctionDroppedEvent extends Event<ShellDBFunctionTreeItem<?, ?, ?, ?>> {
    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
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
}
