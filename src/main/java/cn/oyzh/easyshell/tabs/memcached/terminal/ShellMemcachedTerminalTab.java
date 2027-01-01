package cn.oyzh.easyshell.tabs.memcached.terminal;

import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * memcached终端标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTerminalTab extends RichTab {

    @Override
    protected String url() {
        return "/tabs/memcached/terminal/shellMemcachedTerminalTab.fxml";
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
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellMemcachedClient client) {
        this.controller().init(client);
        this.flush();
    }

    @Override
    public ShellMemcachedTerminalTabController controller() {
        return (ShellMemcachedTerminalTabController) super.controller();
    }
}