package cn.oyzh.easyshell.trees.connect;

import cn.oyzh.easyshell.fx.svg.glyph.os.LinuxSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * shell连接根节点值
 *
 * @author oyzh
 * @since 2025-02-14
 */
public class ShellConnectRootTreeItemValue extends RichTreeItemValue {

    @Override
    public String name() {
        return I18nHelper.hostList();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new LinuxSVGGlyph());
        }
        return super.graphic();
    }
}
