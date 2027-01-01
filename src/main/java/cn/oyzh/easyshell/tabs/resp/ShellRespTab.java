package cn.oyzh.easyshell.tabs.resp;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.resp.ShellRespLLMTools;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * redis标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespTab extends ShellConnectTab implements LLMTabCapability {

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
        return "/tabs/resp/shellRespTab.fxml";
    }

    @Override
    protected ShellRespTabController controller() {
        return (ShellRespTabController) super.controller();
    }

    @Override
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
    public ShellRespClient client() {
        return this.controller().getClient();
    }

    private final String tabId = UUIDUtil.uuidSimple();

    @Override
    public String getTabId() {
        return this.tabId;
    }

    @Override
    public String getTabName() {
        return this.getTabTitle();
    }

    @Override
    public Supplier<ShellRespLLMTools> getToolsFunc() {
        return () -> {
            ShellRespLLMTools llmTools = new ShellRespLLMTools();
            llmTools.setClient(this.client());
            return llmTools;
        };
    }

    //    @Override
    //    protected void onTabClosed(Event event) {
    //        super.onTabClosed(event);
    //        this.destroy();
    //    }
    /**
     * 创建redis标签页
     *
     * @param connect shell连接
     * @return redis标签页
     */
    public static ShellRespTab of(ShellConnect connect) {
        ShellRespTab tab = new ShellRespTab();
        tab.init(connect);
        return tab;
    }
}
