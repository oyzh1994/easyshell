package cn.oyzh.easyshell.tabs.memcached.node;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * memcached键标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeyTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/memcached/node/shellMemcachedKeyTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new KeySVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        ShellMemcachedKeyTabController controller = this.controller();
        if (controller != null && controller.key() != null) {
            String title = controller.key();
            ShellMemcachedClient client = controller.getClient();
            ShellConnect connect = client == null ? null : client.getShellConnect();
            if (connect != null) {
                title = title + "(" + connect.getName() + ")";
            }
            this.text(title);
        }
    }

    /**
     * 初始化
     *
     * @param client   memcached客户端
     * @param key      键
     * @param treeView 键树
     */
    public void init(ShellMemcachedClient client, String key, ShellMemcachedTreeView treeView) {
        this.controller().init(client, key, treeView);
        this.flush();
    }

    @Override
    public ShellMemcachedKeyTabController controller() {
        return (ShellMemcachedKeyTabController) super.controller();
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String key() {
        ShellMemcachedKeyTabController controller = this.controller();
        return controller == null ? null : controller.key();
    }

    /**
     * 是否有未保存数据
     *
     * @return 结果
     */
    public boolean hasUnsavedData() {
        ShellMemcachedKeyTabController controller = this.controller();
        return controller != null && controller.hasUnsavedData();
    }

    @Override
    protected void onTabCloseRequest(Event event) {
        if (this.hasUnsavedData() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            event.consume();
        } else {
            this.closeTab();
        }
    }
}