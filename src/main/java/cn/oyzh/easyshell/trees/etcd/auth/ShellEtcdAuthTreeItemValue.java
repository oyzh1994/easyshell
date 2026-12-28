package cn.oyzh.easyshell.trees.etcd.auth;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.UserSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;

/**
 * etcd用户管理节点值
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdAuthTreeItemValue extends RichTreeItemValue {

    /**
     * 构造用户管理节点值
     *
     * @param item 用户管理节点
     */
    public ShellEtcdAuthTreeItemValue(ShellEtcdAuthTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellEtcdAuthTreeItem item() {
        return (ShellEtcdAuthTreeItem) super.item();
    }

    @Override
    public String name() {
        return ShellI18nHelper.etcdAuthNode();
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