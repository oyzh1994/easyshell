package cn.oyzh.easyshell.fx.svg.glyph.tendis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Tendis 图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TendisSVGGlyph extends SVGGlyph {

    /**
     * 构造 Tendis 图标
     */
    public TendisSVGGlyph() {
        super("/font/tendis/tendis.svg");
    }

    /**
     * 构造指定尺寸的 Tendis 图标
     *
     * @param size 尺寸
     */
    public TendisSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }
}
