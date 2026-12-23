package cn.oyzh.easyshell.trees.mongo.root;

import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * mongodb 根节点值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoRootTreeItemValue extends RichTreeItemValue {

    @Override
    public String name() {
        return I18nHelper.database();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new DatabaseSVGGlyph());
        }
        return super.graphic();
    }
}
