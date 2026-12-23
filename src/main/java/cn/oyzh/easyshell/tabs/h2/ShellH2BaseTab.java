package cn.oyzh.easyshell.tabs.h2;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * H2 数据库操作标签页基类
 *
 * @author oyzh
 * @since 2026-11-03
 */
public abstract class ShellH2BaseTab extends RichTab {

    /**
     * 获取数据库树节点
     * <p>
     * 根节点与模式节点都可能是标签页的归属节点，统一按基类返回。
     *
     * @return 数据库树节点
     */
    public abstract ShellDBTreeItem<?, ShellH2Client> dbItem();

    /**
     * 获取H2客户端
     *
     * @return H2客户端
     */
    public ShellH2Client client() {
        return this.dbItem() == null ? null : this.dbItem().client();
    }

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
        return this.dbItem() == null ? null : this.dbItem().connectName();
    }
}
