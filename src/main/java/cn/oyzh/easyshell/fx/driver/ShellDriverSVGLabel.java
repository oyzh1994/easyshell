package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DriverSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;

/**
 * 头部 JDBC 驱动入口图标。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverSVGLabel extends SVGLabel {

    /**
     * 构造ShellDriverSVGLabel实例
     */
    public ShellDriverSVGLabel() {
        this.setGraphic(new DriverSVGGlyph());
    }

    @Override
    public void initNode() {
        this.setText(ShellI18nHelper.driver());
        super.initNode();
    }
}
