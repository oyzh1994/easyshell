package cn.oyzh.easyshell.trees.etcdv3.auth;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.UserSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcdv3用户管理节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3AuthTreeItemValue extends RichTreeItemValue {

    /**
     * 构造用户管理节点值
     *
     * @param item 用户管理节点
     */
    public ShellEtcdV3AuthTreeItemValue(ShellEtcdV3AuthTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdV3AuthTreeItem item() {
        return (ShellEtcdV3AuthTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.etcdv3AuthNode();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new UserSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}