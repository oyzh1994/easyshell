package cn.oyzh.easyshell.tabs.postgresql.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.PostgresqlSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * postgresql主页tab
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellPostgresqlHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "postgresql/home/shellPostgresqlHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        PostgresqlSVGGlyph graphic = (PostgresqlSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new PostgresqlSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public ShellPostgresqlHomeTabController controller() {
        return (ShellPostgresqlHomeTabController) super.controller();
    }
}
