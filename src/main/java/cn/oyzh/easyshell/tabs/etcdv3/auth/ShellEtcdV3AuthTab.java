package cn.oyzh.easyshell.tabs.etcdv3.auth;

import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.UserSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;

/**
 * etcdv3用户管理标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3AuthTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcdv3/auth/shellEtcdV3AuthTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdv3AuthTitle();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new UserSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    /**
     * 初始化
     *
     * @param client etcdv3客户端
     */
    public void init(ShellEtcdV3Client client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellEtcdV3AuthTabController controller() {
        return (ShellEtcdV3AuthTabController) super.controller();
    }
}