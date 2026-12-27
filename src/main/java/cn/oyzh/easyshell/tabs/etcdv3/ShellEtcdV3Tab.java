package cn.oyzh.easyshell.tabs.etcdv3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;

/**
 * etcdv3连接标签页
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3Tab extends ShellConnectTab {

    @Override
    public String getTabTitle() {
        return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = ShellOsTypeComboBox.getGlyph(this.shellConnect().getOsType());
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/shellEtcdV3Tab.fxml";
    }

    @Override
    protected ShellEtcdV3TabController controller() {
        return (ShellEtcdV3TabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            // 初始化shell连接
            this.controller().init(connect);
            // 刷新图标
            super.init(connect);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    @Override
    public ShellEtcdV3Client client() {
        return this.controller().getClient();
    }

    /**
     * 创建etcdv3连接标签页
     *
     * @param connect 连接
     * @return etcdv3连接标签页
     */
    public static ShellEtcdV3Tab of(ShellConnect connect) {
        ShellEtcdV3Tab tab = new ShellEtcdV3Tab();
        tab.init(connect);
        return tab;
    }
}