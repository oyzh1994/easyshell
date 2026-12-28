package cn.oyzh.easyshell.tabs.etcd.terminal;

import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * etcd终端标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdTerminalTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcd/terminal/shellEtcdTerminalTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.terminal();
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TerminalSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellEtcdClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellEtcdTerminalTabController controller() {
        return (ShellEtcdTerminalTabController) super.controller();
    }
}