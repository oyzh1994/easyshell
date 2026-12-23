package cn.oyzh.easyshell.tabs.redis.subscribe;

import cn.oyzh.easyshell.fx.svg.glyph.SubscribeSVGGlyph;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * redis订阅/发布标签页
 *
 * @author oyzh
 * @since 2026-11-07
 */
public class ShellRedisSubscribeTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "redis/subscribe/shellRedisSubscribeTab.fxml";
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
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    /**
     * 初始化
     *
     * @param client redis客户端
     */
    public void init(ShellRedisClientV2 client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellRedisSubscribeTabController controller() {
        return (ShellRedisSubscribeTabController) super.controller();
    }
}
