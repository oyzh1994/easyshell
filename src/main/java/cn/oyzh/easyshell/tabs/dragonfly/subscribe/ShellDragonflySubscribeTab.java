package cn.oyzh.easyshell.tabs.dragonfly.subscribe;

import cn.oyzh.easyshell.fx.svg.glyph.SubscribeSVGGlyph;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * dragonfly订阅/发布标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflySubscribeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "dragonfly/subscribe/shellDragonflySubscribeTab.fxml";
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
     * @param client dragonfly客户端
     */
    public void init(ShellDragonflyClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellDragonflySubscribeTabController controller() {
        return (ShellDragonflySubscribeTabController) super.controller();
    }
}
