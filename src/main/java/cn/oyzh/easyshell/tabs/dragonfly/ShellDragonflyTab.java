package cn.oyzh.easyshell.tabs.dragonfly;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyLLMTools;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * dragonfly标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyTab extends ShellConnectTab implements LLMTabCapability {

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
        return "/tabs/dragonfly/shellDragonflyTab.fxml";
    }

    @Override
    protected ShellDragonflyTabController controller() {
        return (ShellDragonflyTabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            // 初始化shell连接
            this.controller().init(connect);
            // 刷新图标
            super.init(connect);
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyTab.", ex);
        }
    }

    @Override
    public ShellDragonflyClient client() {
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
    public Supplier<ShellDragonflyLLMTools> getToolsFunc() {
        return () -> {
            ShellDragonflyLLMTools llmTools = new ShellDragonflyLLMTools();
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
     * 创建dragonfly标签页
     *
     * @param connect shell连接
     * @return dragonfly标签页
     */
    public static ShellDragonflyTab of(ShellConnect connect) {
        ShellDragonflyTab tab = new ShellDragonflyTab();
        tab.init(connect);
        return tab;
    }
}
