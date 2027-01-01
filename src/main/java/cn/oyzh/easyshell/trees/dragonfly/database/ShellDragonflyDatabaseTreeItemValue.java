package cn.oyzh.easyshell.trees.dragonfly.database;

import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Dragonfly DB值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyDatabaseTreeItemValue extends RichTreeItemValue {

    /**
     * 构造dragonfly数据库节点值
     *
     * @param item 数据库节点
     */
    public ShellDragonflyDatabaseTreeItemValue(ShellDragonflyDatabaseTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDragonflyDatabaseTreeItem item() {
        return (ShellDragonflyDatabaseTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().value();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new DatabaseSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

}
