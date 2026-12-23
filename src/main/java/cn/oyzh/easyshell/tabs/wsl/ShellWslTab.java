package cn.oyzh.easyshell.tabs.wsl;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.svg.glyph.os.LinuxSVGGlyph;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.tabs.ShellTermTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;

/**
 * WSL 终端tab
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslTab extends ShellTermTab {

    @Override
    protected String url() {
        return "/tabs/wsl/shellWslTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new LinuxSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            this.controller().init(connect);
            super.init(connect);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    @Override
    public ShellWslTabController controller() {
        return (ShellWslTabController) super.controller();
    }

    @Override
    public ShellBaseClient client() {
        return this.controller().getClient();
    }

    @Override
    public void runSnippet(String content) throws Exception {
        this.controller().runSnippet(content);
    }

    /**
     * 创建实例
     *
     * @param connect 连接
     * @return 实例对象
     */
    public static ShellWslTab of(ShellConnect connect) {
        ShellWslTab tab = new ShellWslTab();
        tab.init(connect);
        return tab;
    }
}
