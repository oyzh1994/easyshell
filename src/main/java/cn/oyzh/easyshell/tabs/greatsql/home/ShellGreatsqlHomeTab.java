package cn.oyzh.easyshell.tabs.greatsql.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.GreatsqlSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * GreatSQL 主页标签页
 *
 * @author oyzh
 * @since 2025-11-10
 */
public class ShellGreatsqlHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "greatsql/home/shellGreatsqlHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        GreatsqlSVGGlyph graphic = (GreatsqlSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new GreatsqlSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellGreatsqlHomeTabController controller() {
        return (ShellGreatsqlHomeTabController) super.controller();
    }
}
