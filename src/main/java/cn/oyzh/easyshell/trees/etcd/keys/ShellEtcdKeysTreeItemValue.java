package cn.oyzh.easyshell.trees.etcd.keys;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.file.FolderSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * etcd键空间分类节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdKeysTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd键空间分类节点值
     *
     * @param item 键空间分类节点
     */
    public ShellEtcdKeysTreeItemValue(ShellEtcdKeysTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdKeysTreeItem item() {
        return (ShellEtcdKeysTreeItem) super.item();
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
            super.graphic(new FolderSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}