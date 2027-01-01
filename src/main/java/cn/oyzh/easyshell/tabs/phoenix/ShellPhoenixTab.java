package cn.oyzh.easyshell.tabs.phoenix;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixLLMTools;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * Phoenix 连接标签页。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixTab extends ShellConnectTab implements LLMTabCapability {

    private final String tabId = UUIDUtil.uuidSimple();

    @Override
    public String getTabTitle() {
        return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = ShellOsTypeComboBox.getGlyph(this.shellConnect().getOsType());
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    protected String url() {
        return "/tabs/phoenix/shellPhoenixTab.fxml";
    }

    @Override
    protected ShellPhoenixTabController controller() {
        return (ShellPhoenixTabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            this.controller().init(connect);
            super.init(connect);
        } catch (Exception ex) {
            JulLog.error("Failed to initialize Phoenix tab", ex);
        }
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellPhoenixClient client() {
        return this.controller().getClient();
    }

    @Override
    public String getTabId() {
        return this.tabId;
    }

    @Override
    public String getTabName() {
        return this.getTabTitle();
    }

    @Override
    public Supplier<ShellPhoenixLLMTools> getToolsFunc() {
        return () -> {
            ShellPhoenixLLMTools tools = new ShellPhoenixLLMTools();
            tools.setClient(this.client());
            return tools;
        };
    }

    /**
     * 创建 Phoenix 标签页
     *
     * @param connect 连接
     * @return 标签页
     */
    public static ShellPhoenixTab of(ShellConnect connect) {
        ShellPhoenixTab tab = new ShellPhoenixTab();
        tab.init(connect);
        return tab;
    }
}
