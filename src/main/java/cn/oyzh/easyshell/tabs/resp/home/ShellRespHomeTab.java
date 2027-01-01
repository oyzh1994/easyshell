package cn.oyzh.easyshell.tabs.resp.home;

import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.tabs.resp.ShellRespTabPane;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * resp主页标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespHomeTab extends RichTab {

    /**
     * 默认协议（未挂载到带客户端的标签面板时使用）
     */
    private String protocol;

    /**
     * 当前图标对应的协议
     */
    private String flushedProtocol;

    public ShellRespHomeTab() {
    }

    /**
     * 构造指定协议的主页标签
     *
     * @param protocol 协议
     */
    public ShellRespHomeTab(String protocol) {
        this.protocol = protocol;
    }

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "resp/home/shellRespHomeTab.fxml";
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.info();
    }

    @Override
    public void flushGraphic() {
        String type = this.protocol == null ? "redis" : this.protocol;
        if (this.getTabPane() instanceof ShellRespTabPane pane && pane.getClient() != null) {
            type = pane.getClient().protocol().key();
        }
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null || !type.equalsIgnoreCase(this.flushedProtocol)) {
            graphic = ShellOsTypeComboBox.getGlyph(type);
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
            this.flushedProtocol = type;
        }
    }

    @Override
    public ShellRespHomeTabController controller() {
        return (ShellRespHomeTabController) super.controller();
    }
}
