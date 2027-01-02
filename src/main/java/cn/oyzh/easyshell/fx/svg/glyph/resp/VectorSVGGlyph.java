package cn.oyzh.easyshell.fx.svg.glyph.resp;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * RESP Vector 数据类型图标
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class VectorSVGGlyph extends SVGGlyph {

    /**
     * 构造 RESP Vector 数据类型图标
     */
    public VectorSVGGlyph() {
        super("/font/resp/vector.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 RESP Vector 数据类型图标
     *
     * @param size 图标尺寸
     */
    public VectorSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    @Override
    public double sizeScaling() {
        return 0.85;
    }
}
