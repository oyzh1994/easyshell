package cn.oyzh.easyshell.trees.etcdv3.folder;

import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TimeSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.file.FolderSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import javafx.scene.paint.Color;

/**
 * etcdv3目录节点值
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3FolderTreeItemValue extends RichTreeItemValue {

    /**
     * 是否显示完整路径（etcdv3独立设置）
     */
    private final boolean showNodePath = ShellSettingStore.SETTING.isShowEtcdV3NodePath();

    /**
     * 当前图标对应的节点类型
     */
    private Boolean graphicKey;

    /**
     * 当前图标对应的租约状态
     */
    private Boolean graphicLease;

    /**
     * 构造etcdv3目录节点值
     *
     * @param item 树节点
     */
    public ShellEtcdV3FolderTreeItemValue(ShellEtcdV3FolderTreeItem item) {
        super(item);
        super.setRichMode(true);
    }

    @Override
    public ShellEtcdV3FolderTreeItem item() {
        return (ShellEtcdV3FolderTreeItem) super.item();
    }

    @Override
    public String name() {
        if (this.showNodePath) {
            return this.item().path();
        }
        return this.item().displayName();
    }

    @Override
    public String extra() {
        int count = this.item().keyCount();
        return count > 0 ? "(" + count + ")" : super.extra();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }

    @Override
    public SVGGlyph graphic() {
        boolean key = this.item().hasKey();
        boolean lease = key && this.item().hasLease();
        if (super.graphic() == null || !Boolean.valueOf(key).equals(this.graphicKey)
                || (key && !Boolean.valueOf(lease).equals(this.graphicLease))) {
            SVGGlyph glyph;
            if (!key) {
                glyph = new FolderSVGGlyph();
            } else if (lease) {
                glyph = new TimeSVGGlyph();
            } else {
                glyph = new KeySVGGlyph();
            }
            glyph.disableTheme();
            super.graphic(glyph);
            this.graphicKey = key;
            this.graphicLease = lease;
        }
        return super.graphic();
    }
}