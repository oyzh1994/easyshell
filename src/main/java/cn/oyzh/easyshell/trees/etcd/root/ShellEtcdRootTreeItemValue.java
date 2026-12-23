package cn.oyzh.easyshell.trees.etcd.root;

import cn.oyzh.easyshell.fx.svg.glyph.protocol.EtcdSVGGlyph;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * etcd键空间根节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdRootTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd键空间根节点值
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
        return ShellI18nHelper.etcdKeys();
    }

    @Override
    public String extra() {
        return "(" + this.item().getKeyCount() + ")";
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new EtcdSVGGlyph());
        }
        return super.graphic();
    }
}