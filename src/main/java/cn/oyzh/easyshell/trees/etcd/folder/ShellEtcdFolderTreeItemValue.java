package cn.oyzh.easyshell.trees.etcd.folder;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.file.FolderSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcd目录节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdFolderTreeItemValue extends RichTreeItemValue {

    /**
     * 构造etcd目录节点值
     *
     * @param item 目录节点
     */
    public ShellEtcdFolderTreeItemValue(ShellEtcdFolderTreeItem item) {
        super(item);
    }

    @Override
    public ShellEtcdFolderTreeItem item() {
        return (ShellEtcdFolderTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().prefix();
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