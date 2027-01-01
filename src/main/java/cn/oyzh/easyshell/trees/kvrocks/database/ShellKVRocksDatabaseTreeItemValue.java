package cn.oyzh.easyshell.trees.kvrocks.database;

import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * KVRocks DB值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksDatabaseTreeItemValue extends RichTreeItemValue {

    /**
     * 构造redis数据库节点值
     *
     * @param item 数据库节点
     */
    public ShellKVRocksDatabaseTreeItemValue(ShellKVRocksDatabaseTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellKVRocksDatabaseTreeItem item() {
        return (ShellKVRocksDatabaseTreeItem) super.item();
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
