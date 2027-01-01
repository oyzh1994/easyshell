package cn.oyzh.easyshell.tabs.garnet.server;

import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * redis服务器信息标签页
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetServerTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "garnet/server/shellGarnetServerTab.fxml";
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
     * @param client redis客户端
     */
    public void init(ShellGarnetClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellGarnetServerTabController controller() {
        return (ShellGarnetServerTabController) super.controller();
    }
}
