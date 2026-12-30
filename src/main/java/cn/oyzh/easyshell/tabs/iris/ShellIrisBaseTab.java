package cn.oyzh.easyshell.tabs.iris;

import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * Iris数据库基础标签页，提供数据库树节点、模式名称与连接名称等通用能力
 *
 * @author oyzh
 * @since 2026-12-30
 */
public abstract class ShellIrisBaseTab extends RichTab {

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    public abstract ShellIrisSchemaTreeItem dbItem() ;

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.dbItem()==null?null: this.dbItem().schema();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        return this.dbItem()==null?null: this.dbItem().connectName();
    }

}
