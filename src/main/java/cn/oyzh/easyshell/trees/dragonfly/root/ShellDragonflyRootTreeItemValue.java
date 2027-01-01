package cn.oyzh.easyshell.trees.dragonfly.root;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * dragonfly根节点值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyRootTreeItemValue extends RichTreeItemValue {

    /**
     * 构造dragonfly根节点值
     *
     * @param item 根节点
     */
    public ShellDragonflyRootTreeItemValue(ShellDragonflyRootTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDragonflyRootTreeItem item() {
        return (ShellDragonflyRootTreeItem) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() != null && super.graphic().isWaiting()) {
            return super.graphic();
        }
        if (super.graphic() == null) {
            super.graphic(new DatabaseSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    @Override
    public String name() {
        try {
            ShellConnect connect = this.item().shellConnect();
            if (connect != null) {
                return connect.getName();
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyRootTreeItemValue.", ex);
        }
        return I18nHelper.database();
    }
}
