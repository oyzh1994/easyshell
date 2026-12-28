package cn.oyzh.easyshell.tabs.clickhouse;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseLLMTools;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * ClickHouse 连接标签页。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseTab extends ShellConnectTab implements LLMTabCapability {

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
        return "/tabs/clickhouse/shellClickhouseTab.fxml";
    }

    @Override
    protected ShellClickhouseTabController controller() {
        return (ShellClickhouseTabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            this.controller().init(connect);
            super.init(connect);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellClickhouseClient client() {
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
    public Supplier<ShellClickhouseLLMTools> getToolsFunc() {
        return () -> {
            ShellClickhouseLLMTools tools = new ShellClickhouseLLMTools();
            tools.setClient(this.client());
            return tools;
        };
    }

    /**
     * 创建 Clickhouse 标签页
     *
     * @param connect 连接
     * @return 标签页
     */
    public static ShellClickhouseTab of(ShellConnect connect) {
        ShellClickhouseTab tab = new ShellClickhouseTab();
        tab.init(connect);
        return tab;
    }
}
