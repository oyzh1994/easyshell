package cn.oyzh.easyshell.fx.svg.glyph.resp;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * RESP 键图标
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class KeysSVGGlyph extends SVGGlyph {

    /**
     * 构造 RESP 键图标
     */
    public KeysSVGGlyph() {
        super("/font/resp/keys.svg");
    }

    /**
     * 构造指定尺寸的 RESP 键图标
     *
     * @param size 图标尺寸
     */
    public KeysSVGGlyph(String size) {
        this();
        super.setSizeStr(size);
    }
}
