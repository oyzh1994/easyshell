package cn.oyzh.easyshell.fx.svg.glyph.redis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Redis ZSet 类型图标
 *
 * @author oyzh
 * @since 2026-08-21
 */
public class ZSetSVGGlyph extends SVGGlyph {

    /**
     * 构造 Redis ZSet 类型图标
     */
    public ZSetSVGGlyph() {
        super("/font/redis/zset.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Redis ZSet 类型图标
     *
     * @param size 尺寸
     */
    public ZSetSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    // 已停用手工宽/高缩放：统一由 SVGGlyph#contentScaleX/contentScaleY 按路径包围盒等比适配
//    @Override
//    public double heightScaling() {
//        return 0.8;
//    }
}
