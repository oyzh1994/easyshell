package cn.oyzh.easyshell.fx.svg.glyph.dragonfly;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Dragonfly List 数据类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ListSVGGlyph extends SVGGlyph {

    /**
     * 构造 Dragonfly List 数据类型图标
     */
    public ListSVGGlyph() {
        super("/font/dragonfly/list.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Dragonfly List 数据类型图标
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
