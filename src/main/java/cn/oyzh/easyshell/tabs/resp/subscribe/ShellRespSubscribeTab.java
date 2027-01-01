package cn.oyzh.easyshell.tabs.resp.subscribe;

import cn.oyzh.easyshell.fx.svg.glyph.SubscribeSVGGlyph;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * redis订阅/发布标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespSubscribeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "resp/subscribe/shellRespSubscribeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.subscribePublish();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new SubscribeSVGGlyph();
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
    public ShellRespSubscribeTabController controller() {
        return (ShellRespSubscribeTabController) super.controller();
    }
}
