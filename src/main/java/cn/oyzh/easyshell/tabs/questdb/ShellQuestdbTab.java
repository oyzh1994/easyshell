package cn.oyzh.easyshell.tabs.questdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.ShellQuestdbLLMTools;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * QuestDB 连接标签页。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbTab extends ShellConnectTab implements LLMTabCapability {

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
        return "/tabs/questdb/shellQuestdbTab.fxml";
    }

    @Override
    protected ShellQuestdbTabController controller() {
        return (ShellQuestdbTabController) super.controller();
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
    public ShellQuestdbClient client() {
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
    public Supplier<ShellQuestdbLLMTools> getToolsFunc() {
        return () -> {
            ShellQuestdbLLMTools tools = new ShellQuestdbLLMTools();
            tools.setClient(this.client());
            return tools;
        };
    }

    /**
     * 创建 QuestDB 标签页
     *
     * @param connect 连接
     * @return 标签页
     */
    public static ShellQuestdbTab of(ShellConnect connect) {
        ShellQuestdbTab tab = new ShellQuestdbTab();
        tab.init(connect);
        return tab;
    }
}
