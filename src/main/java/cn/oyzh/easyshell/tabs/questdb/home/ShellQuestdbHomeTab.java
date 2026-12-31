package cn.oyzh.easyshell.tabs.questdb.home;

import cn.oyzh.fx.plus.gui.svg.glyph.database.QuestDBSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * QuestDB 主页标签页。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbHomeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "questdb/home/shellQuestdbHomeTab.fxml";
    }

    @Override
    public ShellQuestdbHomeTabController controller() {
        return (ShellQuestdbHomeTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new QuestDBSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }
}
