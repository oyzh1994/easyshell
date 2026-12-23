package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

import java.util.function.Supplier;

/**
 * 数据库树根节点值
 * <p>
 * 名称与图标由供应商提供，消除各数据库重复的根节点值类。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBRootTreeItemValue extends RichTreeItemValue {

    /**
     * 名称供应商
     */
    private final Supplier<String> nameSupplier;

    /**
     * 图标供应商
     */
    private final Supplier<SVGGlyph> glyphSupplier;

    /**
     * 构造数据库树根节点值
     *
     * @param nameSupplier  名称供应商
     * @param glyphSupplier 图标供应商
     */
    public ShellDBRootTreeItemValue(Supplier<String> nameSupplier, Supplier<SVGGlyph> glyphSupplier) {
        this.nameSupplier = nameSupplier;
        this.glyphSupplier = glyphSupplier;
    }

    @Override
    public String name() {
        return this.nameSupplier == null ? null : this.nameSupplier.get();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null && this.glyphSupplier != null) {
            SVGGlyph glyph = this.glyphSupplier.get();
            super.graphic(glyph);
        }
        return super.graphic();
    }
}
