package cn.oyzh.easyshell.tabs.etcd.node;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * etcd键标签页
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdKeyTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcd/node/shellEtcdKeyTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new KeySVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        ShellEtcdKeyTabController controller = this.controller();
        if (controller != null && controller.key() != null) {
            String title = controller.key();
            ShellEtcdClient client = controller.getClient();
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
     * @param client   etcd客户端
     * @param key      键
     * @param treeView 键树
     */
    public void init(ShellEtcdClient client, String key, ShellEtcdTreeView treeView) {
        this.controller().init(client, key, treeView);
        this.flush();
    }

    @Override
    public ShellEtcdKeyTabController controller() {
        return (ShellEtcdKeyTabController) super.controller();
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String key() {
        ShellEtcdKeyTabController controller = this.controller();
        return controller == null ? null : controller.key();
    }

    /**
     * 是否有未保存数据
     *
     * @return 结果
     */
    public boolean hasUnsavedData() {
        ShellEtcdKeyTabController controller = this.controller();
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