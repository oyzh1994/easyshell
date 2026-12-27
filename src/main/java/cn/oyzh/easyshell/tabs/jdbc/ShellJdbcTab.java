package cn.oyzh.easyshell.tabs.jdbc;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcLLMTools;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * 通用 JDBC 连接标签页。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcTab extends ShellConnectTab implements LLMTabCapability {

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
        return "/tabs/jdbc/shellJdbcTab.fxml";
    }

    @Override
    protected ShellJdbcTabController controller() {
        return (ShellJdbcTabController) super.controller();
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
    public ShellJdbcClient client() {
        return this.controller().getClient();
    }

    /**
     * 获取Tab标识。
     *
     * @return 处理结果。
     */
    public String getTabId() {
        return this.tabId;
    }

    /**
     * 获取Tab名称。
     *
     * @return 处理结果。
     */
    public String getTabName() {
        return this.getTabTitle();
    }

    @Override
    public Supplier<ShellJdbcLLMTools> getToolsFunc() {
        return () -> {
            ShellJdbcLLMTools tools = new ShellJdbcLLMTools();
            tools.setClient(this.client());
            return tools;
        };
    }

    /**
     * 创建通用 JDBC 标签页
     *
     * @param connect 连接
     * @return 标签页
     */
    public static ShellJdbcTab of(ShellConnect connect) {
        ShellJdbcTab tab = new ShellJdbcTab();
        tab.init(connect);
        return tab;
    }
}
