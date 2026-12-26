package cn.oyzh.easyshell.tabs.etcdv3.home;

import cn.oyzh.fx.plus.gui.svg.glyph.protol.EtcdSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * etcdv3主页标签页
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3HomeTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcdv3/home/shellEtcdV3HomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new EtcdSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellEtcdV3HomeTabController controller() {
        return (ShellEtcdV3HomeTabController) super.controller();
    }
}