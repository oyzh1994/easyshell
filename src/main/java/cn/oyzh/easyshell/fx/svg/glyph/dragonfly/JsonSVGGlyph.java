package cn.oyzh.easyshell.fx.svg.glyph.dragonfly;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Dragonfly JSON 数据类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class JsonSVGGlyph extends SVGGlyph {

    /**
     * 构造 Dragonfly JSON 数据类型图标
     */
    public JsonSVGGlyph() {
        super("/font/dragonfly/json.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Dragonfly JSON 数据类型图标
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
