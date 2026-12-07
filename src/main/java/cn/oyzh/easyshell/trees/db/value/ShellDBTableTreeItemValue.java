package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * 数据库树Table节点值
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBTableTreeItemValue extends RichTreeItemValue {

    /**
     * 构造数据库树Table节点值
     *
     * @param item Table节点
     */
    public ShellDBTableTreeItemValue(ShellDBTableTreeItem<?, ?, ?, ?> item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ?, ?> item() {
        return (ShellDBTableTreeItem<?, ?, ?, ?>) super.item();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new TableSVGGlyph());
        }
        return super.graphic();
    }

    @Override
    public String name() {
        return this.item().tableName();
    }
}
