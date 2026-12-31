package cn.oyzh.easyshell.tabs.tdengine;

import cn.oyzh.easyshell.trees.tdengine.database.ShellTdengineDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * TDengine 数据库操作标签页基类
 *
 * @author oyzh
 * @since 2026-12-31
 */
public abstract class ShellTdengineBaseTab extends RichTab {

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    public abstract ShellTdengineDatabaseTreeItem dbItem();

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
