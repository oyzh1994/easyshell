package cn.oyzh.easyshell.fx.svg.glyph.tendis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Tendis String 类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class StringSVGGlyph extends SVGGlyph {

    /**
     * 构造 Tendis String 类型图标
     */
    public StringSVGGlyph() {
        super("/font/tendis/string.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Tendis String 类型图标
     *
     * @param size 尺寸
     */
    public StringSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    @Override
    public double sizeScaling() {
        return 0.8;
    }
}
