package cn.oyzh.easyshell.trees.etcd.root;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.EtcdSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcd树根节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdRootTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd树根节点值
     *
     * @param item 根节点
     */
    public ShellEtcdRootTreeItemValue(ShellEtcdRootTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdRootTreeItem item() {
        return (ShellEtcdRootTreeItem) super.item();
    }

    @Override
    public String name() {
        try {
            ShellConnect connect = this.item().connect();
            if (connect != null) {
                return connect.getName();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new EtcdSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}