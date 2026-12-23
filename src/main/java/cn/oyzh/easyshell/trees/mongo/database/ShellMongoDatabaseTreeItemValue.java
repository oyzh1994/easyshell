package cn.oyzh.easyshell.trees.mongo.database;

import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

/**
 * database值
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMongoDatabaseTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库节点值
     *
     * @param item 数据库节点
     */
    public ShellMongoDatabaseTreeItemValue(ShellMongoDatabaseTreeItem item) {
        super(item);
        super.setRichMode(true);
    }

    @Override
    public ShellMongoDatabaseTreeItem item() {
        return (ShellMongoDatabaseTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().dbName();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new DatabaseSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }

    @Override
    public Color graphicColor() {
        if (!this.item().isChildEmpty()) {
            return Color.GREEN;
        }
        return super.graphicColor();
    }
}
