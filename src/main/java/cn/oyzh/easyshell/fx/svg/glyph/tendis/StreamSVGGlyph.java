package cn.oyzh.easyshell.fx.svg.glyph.tendis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Tendis Stream 类型图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class StreamSVGGlyph extends SVGGlyph {

    /**
     * 构造 Tendis Stream 类型图标
     */
    public StreamSVGGlyph() {
        super("/font/tendis/stream.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Tendis Stream 类型图标
     *
     * @param size 尺寸
     */
    public StreamSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }
}
