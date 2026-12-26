package cn.oyzh.easyshell.trees.etcdv3.keys;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.file.FolderSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * etcdv3键空间分类节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3KeysTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcdv3键空间分类节点值
     *
     * @param item 键空间分类节点
     */
    public ShellEtcdV3KeysTreeItemValue(ShellEtcdV3KeysTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdV3KeysTreeItem item() {
        return (ShellEtcdV3KeysTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.etcdv3Keys();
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