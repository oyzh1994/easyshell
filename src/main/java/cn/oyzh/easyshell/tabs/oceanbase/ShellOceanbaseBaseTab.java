package cn.oyzh.easyshell.tabs.oceanbase;

import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * OceanBase 数据库操作标签页基类
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellOceanbaseBaseTab extends RichTab {

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    public abstract ShellOceanbaseDatabaseTreeItem dbItem();

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String dbName() {
        return this.dbItem() == null ? null : this.dbItem().dbName();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        return this.dbItem() == null ? null :this.dbItem().connectName();
    }
}
