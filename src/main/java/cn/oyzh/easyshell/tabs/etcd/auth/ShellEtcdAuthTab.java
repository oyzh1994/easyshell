package cn.oyzh.easyshell.tabs.etcd.auth;

import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.UserSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import javafx.scene.Cursor;

/**
 * etcd用户管理标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdAuthTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcd/auth/shellEtcdAuthTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdAuthTitle();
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
     * @param client etcd客户端
     */
    public void init(ShellEtcdClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellEtcdAuthTabController controller() {
        return (ShellEtcdAuthTabController) super.controller();
    }
}