package cn.oyzh.easyshell.tabs.jdbc.home;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.tabs.jdbc.ShellJdbcTabPane;
import cn.oyzh.fx.gui.svg.glyph.database.AccessSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * 通用 JDBC 主页标签页。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "jdbc/home/shellJdbcHomeTab.fxml";
    }

    @Override
    public ShellJdbcHomeTabController controller() {
        return (ShellJdbcHomeTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            ShellJdbcClient client = this.getTabPane() instanceof ShellJdbcTabPane pane ? pane.getClient() : null;
            graphic = client instanceof ShellAccessClient ? new AccessSVGGlyph() : new DatabaseSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }
}
