package cn.oyzh.easyshell.tabs.resp.server;

import cn.oyzh.easyshell.resp.ShellRespClient;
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
 * @since 2027-01-01
 */
public class ShellRespServerTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "resp/server/shellRespServerTab.fxml";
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
    public void init(ShellRespClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellRespServerTabController controller() {
        return (ShellRespServerTabController) super.controller();
    }
}
