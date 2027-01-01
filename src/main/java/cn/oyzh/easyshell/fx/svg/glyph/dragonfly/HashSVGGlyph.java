package cn.oyzh.easyshell.fx.svg.glyph.dragonfly;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Dragonfly Hash 数据类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HashSVGGlyph extends SVGGlyph {

    /**
     * 构造 Dragonfly Hash 数据类型图标
     */
    public HashSVGGlyph() {
        super("/font/dragonfly/hash.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Dragonfly Hash 数据类型图标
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
