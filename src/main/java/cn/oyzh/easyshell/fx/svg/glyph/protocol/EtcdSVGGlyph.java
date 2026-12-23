package cn.oyzh.easyshell.fx.svg.glyph.protocol;

import cn.oyzh.fx.plus.controls.svg.SVGGlyph;

/**
 * etcd 协议图标
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class EtcdSVGGlyph extends SVGGlyph {

    /**
     * 构造 etcd 协议图标
     */
    public EtcdSVGGlyph() {
        super("/font/protocol/etcd.svg");
    }

    /**
     * 构造指定尺寸的 etcd 协议图标
     *
     * @param size 尺寸
     */
    public EtcdSVGGlyph(String size) {
        this();
        this.setSizeStr(size);
    }
}