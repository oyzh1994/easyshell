package cn.oyzh.easyshell.tabs.etcd.home;

import cn.oyzh.easyshell.fx.svg.glyph.protocol.EtcdSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * etcd主页标签页
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdHomeTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcd/home/shellEtcdHomeTab.fxml";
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
    public ShellEtcdHomeTabController controller() {
        return (ShellEtcdHomeTabController) super.controller();
    }
}