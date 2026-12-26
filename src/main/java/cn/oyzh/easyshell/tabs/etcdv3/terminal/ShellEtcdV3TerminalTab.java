package cn.oyzh.easyshell.tabs.etcdv3.terminal;

import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * etcdv3终端标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3TerminalTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/etcdv3/terminal/shellEtcdV3TerminalTab.fxml";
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
    public void init(ShellEtcdV3Client client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellEtcdV3TerminalTabController controller() {
        return (ShellEtcdV3TerminalTabController) super.controller();
    }
}