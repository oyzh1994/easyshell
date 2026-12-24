package cn.oyzh.easyshell.tabs.opengauss;

import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * OpenGauss数据库基础标签页，提供数据库树节点、模式名称与连接名称等通用能力
 *
 * @author oyzh
 * @since 2026-09-02
 */
public abstract class ShellOpenGaussBaseTab extends RichTab {

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    public abstract ShellOpenGaussSchemaTreeItem dbItem() ;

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
