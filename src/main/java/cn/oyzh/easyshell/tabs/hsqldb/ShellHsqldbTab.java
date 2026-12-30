package cn.oyzh.easyshell.tabs.hsqldb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbLLMTools;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * Hsqldb 连接标签页。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class ShellHsqldbTab extends ShellConnectTab implements LLMTabCapability {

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
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    protected String url() {
        return "/tabs/hsqldb/shellHsqldbTab.fxml";
    }

    @Override
    protected ShellHsqldbTabController controller() {
        return (ShellHsqldbTabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            this.controller().init(connect);
            super.init(connect);
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab init failed", ex);
        }
    }

    /**
     * 获取客户端
     *
     * @return 处理结果
     */
    public ShellHsqldbClient client() {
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
    public Supplier<ShellHsqldbLLMTools> getToolsFunc() {
        return () -> {
            ShellHsqldbLLMTools tools = new ShellHsqldbLLMTools();
            tools.setClient(this.client());
            return tools;
        };
    }

    /**
     * 获取
     *
     * @param connect 参数
     * @return 处理结果
     */
    public static ShellHsqldbTab of(ShellConnect connect) {
        ShellHsqldbTab tab = new ShellHsqldbTab();
        tab.init(connect);
        return tab;
    }
}
