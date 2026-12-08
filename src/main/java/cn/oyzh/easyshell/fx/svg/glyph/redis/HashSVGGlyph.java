package cn.oyzh.easyshell.fx.svg.glyph.redis;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * Redis Hash 数据类型图标
 *
 * @author oyzh
 * @since 2026-08-21
 */
public class HashSVGGlyph extends SVGGlyph {

    /**
     * 构造 Redis Hash 数据类型图标
     */
    public HashSVGGlyph() {
        super("/font/redis/hash.svg");
        this.setStrokeWidth(1.8);
    }

    /**
     * 构造指定尺寸的 Redis Hash 数据类型图标
     *
     * @param size 图标尺寸
     */
    public HashSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }

    // 已停用手工缩放：统一由 SVGGlyph#contentScaleX/contentScaleY 按路径包围盒等比适配
//    @Override
//    public double sizeScaling() {
//        return 0.9;
//    }
}
