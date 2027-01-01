package cn.oyzh.easyshell.tabs.dragonfly.server;

import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * dragonfly服务器信息标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyServerTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "dragonfly/server/shellDragonflyServerTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.server();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new ServerSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    /**
     * 初始化
     *
     * @param client dragonfly客户端
     */
    public void init(ShellDragonflyClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellDragonflyServerTabController controller() {
        return (ShellDragonflyServerTabController) super.controller();
    }
}
