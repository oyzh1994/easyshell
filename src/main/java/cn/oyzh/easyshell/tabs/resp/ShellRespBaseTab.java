package cn.oyzh.easyshell.tabs.resp;

import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.trees.resp.database.ShellRespDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * redis数据库操作标签页基类
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellRespBaseTab extends RichTab {

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    public abstract ShellRespDatabaseTreeItem dbItem();

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public int dbIndex() {
        ShellRespDatabaseTreeItem dbItem = this.dbItem();
        return dbItem == null ? 0 : dbItem.dbIndex();
    }

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    public String dbName() {
        ShellRespDatabaseTreeItem dbItem = this.dbItem();
        return dbItem == null ? null : dbItem.value();
    }

    /**
     * 获取redis客户端
     *
     * @return redis客户端
     */
    public ShellRespClient client() {
        ShellRespDatabaseTreeItem dbItem = this.dbItem();
        return dbItem == null ? null : dbItem.client();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        ShellRespClient client = this.client();
        return client == null ? null : client.connectName();
    }
}
