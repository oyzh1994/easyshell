package cn.oyzh.easyshell.fx.svg.glyph.tendis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Tendis JSON 数据类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class JsonSVGGlyph extends SVGGlyph {

    /**
     * 构造 Tendis JSON 数据类型图标
     */
    public JsonSVGGlyph() {
        super("/font/tendis/json.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Tendis JSON 数据类型图标
     *
     * @param size 图标尺寸
     */
    public JsonSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    @Override
    public double sizeScaling() {
        return 0.85;
    }
}
