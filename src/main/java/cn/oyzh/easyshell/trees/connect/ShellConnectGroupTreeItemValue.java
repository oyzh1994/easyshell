package cn.oyzh.easyshell.trees.connect;

import cn.oyzh.easyshell.domain.ShellConnectTag;
import cn.oyzh.fx.plus.gui.svg.glyph.file.FolderSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.paint.Color;

import java.util.List;

/**
 * shell分组树节点值
 *
 * @author oyzh
 * @since 2025-02-14
 */
public class ShellConnectGroupTreeItemValue extends RichTreeItemValue {

    /**
     * 构造分组树节点值
     *
     * @param item 分组节点
     */
    public ShellConnectGroupTreeItemValue(ShellConnectGroupTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellConnectGroupTreeItem item() {
        return (ShellConnectGroupTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().value().getName();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(new FolderSVGGlyph());
        }
        return super.graphic();
    }

//    @Override
//    public Color graphicColor() {
//        if (this.item().isChildEmpty()) {
//            return super.graphicColor();
//        }
//        return Color.DEEPSKYBLUE;
//    }

    @Override
    public String extra() {
        if (this.item().isChildEmpty()) {
            return super.extra();
        }
        return "(" + this.item().getChildrenSize() + ")";
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

    @Override
    public List<Color> tagColors() {
        return ShellConnectTag.colors(this.item().value().getTags());
    }
}
