package cn.oyzh.easyshell.tabs.iris;
import cn.oyzh.common.log.JulLog;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.ShellIrisLLMTools;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * Iris数据库连接标签页，负责承载Iris数据库的主界面与客户端
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisTab extends ShellConnectTab implements LLMTabCapability {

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
        return "/tabs/iris/shellIrisTab.fxml";
    }

    @Override
    protected ShellIrisTabController controller() {
        return (ShellIrisTabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            this.controller().init(connect);
            super.init(connect);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    @Override
    public ShellIrisClient client() {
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
    public Supplier<ShellIrisLLMTools> getToolsFunc() {
        return () -> {
            ShellIrisLLMTools llmTools = new ShellIrisLLMTools();
            llmTools.setClient(this.client());
            return llmTools;
        };
    }

    /**
     * 创建实例
     *
     * @param connect 连接
     * @return 实例对象
     */
    public static ShellIrisTab of(ShellConnect connect) {
        ShellIrisTab tab = new ShellIrisTab();
        tab.init(connect);
        return tab;
    }
}
