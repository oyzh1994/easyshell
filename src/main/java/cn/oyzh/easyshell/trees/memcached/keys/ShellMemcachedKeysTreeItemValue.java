package cn.oyzh.easyshell.trees.memcached.keys;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.file.FolderSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * memcached键空间分类节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeysTreeItemValue extends RichTreeItemValue {

    /**
     * 构造memcached键空间分类节点值
     *
     * @param item 节点
     */
    public ShellMemcachedKeysTreeItemValue(ShellMemcachedKeysTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellMemcachedKeysTreeItem item() {
        return (ShellMemcachedKeysTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.memcachedKeys();
    }

    @Override
    public String extra() {
        int count = this.item().getKeyCount();
        return StringUtil.isEmpty(super.extra()) ? "(" + count + ")" : super.extra();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new FolderSVGGlyph());
        }
        return super.graphic();
    }
}
