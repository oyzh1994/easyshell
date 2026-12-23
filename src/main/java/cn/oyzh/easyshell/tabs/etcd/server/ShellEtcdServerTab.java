package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.ServerSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;

/**
 * etcd服务端标签页
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdServerTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcd/server/shellEtcdServerTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdServer();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new ServerSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    /**
     * 初始化
     *
     * @param client etcd客户端
     */
    public void init(ShellEtcdClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellEtcdServerTabController controller() {
        return (ShellEtcdServerTabController) super.controller();
    }
}