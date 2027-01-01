package cn.oyzh.easyshell.fx.svg.glyph.tendis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Tendis ZSet 类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ZSetSVGGlyph extends SVGGlyph {

    /**
     * 构造 Tendis ZSet 类型图标
     */
    public ZSetSVGGlyph() {
        super("/font/tendis/zset.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Tendis ZSet 类型图标
     *
     * @param size 尺寸
     */
    public ZSetSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    @Override
    public double heightScaling() {
        return 0.8;
    }
}
