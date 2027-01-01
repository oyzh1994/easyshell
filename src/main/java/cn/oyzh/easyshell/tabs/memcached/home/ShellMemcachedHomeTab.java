package cn.oyzh.easyshell.tabs.memcached.home;

import cn.oyzh.fx.plus.gui.svg.glyph.protol.MemcachedSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * memcached主页标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedHomeTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/memcached/home/shellMemcachedHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new MemcachedSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public ShellMemcachedHomeTabController controller() {
        return (ShellMemcachedHomeTabController) super.controller();
    }
}