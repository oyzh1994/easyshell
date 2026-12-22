package cn.oyzh.easyshell.tabs.vnc;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.easyshell.vnc.ShellVNCClient;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;

/**
 * vnc tab（基于org.jfxvnc:jfxvnc 2.x）
 *
 * @author oyzh
 * @since 2025-05-23
 */
public class ShellVNCTab extends ShellConnectTab {

    @Override
    protected String url() {
        return "/tabs/vnc/shellVNCTab.fxml";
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
    public void init(ShellConnect connect) {
        try {
            // 初始化shell连接
            this.controller().init(connect);
            // 刷新图标
            super.init(connect);
        } catch (Exception ex) {
            JulLog.error("init vnc tab failed", ex);
        }
    }

    @Override
    protected String getTabTitle() {
        return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    public ShellVNCTabController controller() {
        return (ShellVNCTabController) super.controller();
    }

    @Override
    public ShellVNCClient client() {
        return this.controller().client();
    }

    /**
     * 创建vnc标签页
     *
     * @param connect 连接
     * @return vnc标签页
     */
    public static ShellVNCTab of(ShellConnect connect) {
        ShellVNCTab tab = new ShellVNCTab();
        tab.init(connect);
        return tab;
    }
}
