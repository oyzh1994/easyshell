package cn.oyzh.easyshell.fx.svg.glyph.tendis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Tendis Hash 数据类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HashSVGGlyph extends SVGGlyph {

    /**
     * 构造 Tendis Hash 数据类型图标
     */
    public HashSVGGlyph() {
        super("/font/tendis/hash.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Tendis Hash 数据类型图标
     *
     * @param size 图标尺寸
     */
    public HashSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    @Override
    public double sizeScaling() {
        return 0.9;
    }
}
