package cn.oyzh.easyshell.trees.etcd.key;

import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TimeSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * etcd键节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdKeyTreeItemValue extends RichTreeItemValue {

    /**
     * 是否显示完整路径（etcd独立设置）
     */
    private final boolean showNodePath = ShellSettingStore.SETTING.isShowEtcdNodePath();

    /**
     * 当前图标对应的租约状态
     */
    private Boolean graphicLease;

    /**
     * 构造etcd键节点值
     *
     * @param item 键节点
     */
    public ShellEtcdKeyTreeItemValue(ShellEtcdKeyTreeItem item) {
        super(item);
        super.setRichMode(true);
    }

    @Override
    public ShellEtcdKeyTreeItem item() {
        return (ShellEtcdKeyTreeItem) super.item();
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