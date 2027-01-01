package cn.oyzh.easyshell.fx.svg.glyph.tendis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Tendis List 数据类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ListSVGGlyph extends SVGGlyph {

    /**
     * 构造 Tendis List 数据类型图标
     */
    public ListSVGGlyph() {
        super("/font/tendis/list.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Tendis List 数据类型图标
     *
     * @param size 图标尺寸
     */
    public ListSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    @Override
    public double heightScaling() {
        return 0.75;
    }
}
