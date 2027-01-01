package cn.oyzh.easyshell.tabs.memcached.server;

import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;

/**
 * memcached服务端标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedServerTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/memcached/server/shellMemcachedServerTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.memcachedServer();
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
     * @param client memcached客户端
     */
    public void init(ShellMemcachedClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellMemcachedServerTabController controller() {
        return (ShellMemcachedServerTabController) super.controller();
    }
}