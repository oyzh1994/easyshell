package cn.oyzh.easyshell.fx.svg.glyph.valkey;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Valkey List 数据类型图标
 *
 * @author oyzh
 * @since 2026-08-21
 */
public class ListSVGGlyph extends SVGGlyph {

    /**
     * 构造 Valkey List 数据类型图标
     */
    public ListSVGGlyph() {
        super("/font/valkey/list.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Valkey List 数据类型图标
     *
     * @param size 图标尺寸
     */
    public ListSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    // 已停用手工宽/高缩放：统一由 SVGGlyph#contentScaleX/contentScaleY 按路径包围盒等比适配
//    @Override
//    public double heightScaling() {
//        return 0.75;
//    }
}
