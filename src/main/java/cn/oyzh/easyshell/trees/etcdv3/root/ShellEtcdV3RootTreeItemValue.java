package cn.oyzh.easyshell.trees.etcdv3.root;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.EtcdSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcdv3树根节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3RootTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcdv3树根节点值
     *
     * @param item 根节点
     */
    public ShellEtcdV3RootTreeItemValue(ShellEtcdV3RootTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdV3RootTreeItem item() {
        return (ShellEtcdV3RootTreeItem) super.item();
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