package cn.oyzh.easyshell.trees.etcdv3.key;

import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TimeSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * etcdv3键节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3KeyTreeItemValue extends RichTreeItemValue {

    /**
     * 是否显示完整路径（etcdv3独立设置）
     */
    private final boolean showNodePath = ShellSettingStore.SETTING.isShowEtcdV3NodePath();

    /**
     * 当前图标对应的租约状态
     */
    private Boolean graphicLease;

    /**
     * 构造etcdv3键节点值
     *
     * @param item 键节点
     */
    public ShellEtcdV3KeyTreeItemValue(ShellEtcdV3KeyTreeItem item) {
        super(item);
        super.setRichMode(true);
    }

    @Override
    public ShellEtcdV3KeyTreeItem item() {
        return (ShellEtcdV3KeyTreeItem) super.item();
    }

    @Override
    public String name() {
        if (this.showNodePath) {
            return this.item().key();
        }
        return this.item().displayName();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

    @Override
    public SVGGlyph graphic() {
        boolean lease = this.item().hasLease();
        if (super.graphic() == null || !Boolean.valueOf(lease).equals(this.graphicLease)) {
            SVGGlyph glyph;
            if (lease) {
                glyph = new TimeSVGGlyph();
            } else {
                glyph = new KeySVGGlyph();
            }
            glyph.disableTheme();
            super.graphic(glyph);
            this.graphicLease = lease;
        }
        return super.graphic();
    }
}