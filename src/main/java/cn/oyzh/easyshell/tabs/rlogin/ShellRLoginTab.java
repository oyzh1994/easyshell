package cn.oyzh.easyshell.tabs.rlogin;
import cn.oyzh.common.log.JulLog;
import java.util.Locale;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.rlogin.ShellRLoginClient;
import cn.oyzh.easyshell.tabs.ShellTermTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

/**
 * rlogin tab
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellRLoginTab extends ShellTermTab {

    //public ShellRLoginTab(ShellConnect connect) {
    //    this.init(connect);
    //    ObjectWatcherManager.watch(this);
    //}

    @Override
    protected String url() {
        return "/tabs/rlogin/shellRLoginTab.fxml";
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

    /**
     * 初始化
     *
     * @param connect 连接
     */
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
    protected String getTabTitle() {
        return this.controller().shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    public ShellRLoginTabController controller() {
        return (ShellRLoginTabController) super.controller();
    }

    @Override
    public ShellRLoginClient client() {
        return this.controller().getClient();
    }

    @Override
    public void runSnippet(String content) throws Exception {
        this.controller().runSnippet(content);
    }
    /**
     * 创建rlogin标签页
     *
     * @param connect 连接
     * @return rlogin标签页
     */
    public static ShellRLoginTab of(ShellConnect connect) {
        ShellRLoginTab tab = new ShellRLoginTab();
        tab.init(connect);
        return tab;
    }
}
