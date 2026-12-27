package cn.oyzh.easyshell.tabs.local;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.local.ShellLocalLLMTools;
import cn.oyzh.easyshell.tabs.ShellTermTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * 本地终端tab
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellLocalTab extends ShellTermTab implements LLMTabCapability {

    //public ShellLocalTab(ShellConnect connect) {
    //    this.init(connect);
    //    ObjectWatcherManager.watch(this);
    //}

    @Override
    protected String url() {
        return "/tabs/local/shellLocalTab.fxml";
    }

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
    public ShellLocalTabController controller() {
        return (ShellLocalTabController) super.controller();
    }

    @Override
    public ShellBaseClient client() {
        return this.controller().getClient();
    }

    @Override
    public void runSnippet(String content) throws Exception {
        this.controller().runSnippet(content);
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
    public Supplier<ShellLocalLLMTools> getToolsFunc() {
        return () -> {
            ShellLocalLLMTools llmTools = new ShellLocalLLMTools();
            llmTools.setClient(this.controller().getClient());
            return llmTools;
        };
    }

//    @Override
//    protected void onTabClosed(Event event) {
//        super.onTabClosed(event);
//        this.destroy();
//    }
    /**
     * 创建实例
     *
     * @param connect 连接
     * @return 实例对象
     */
    public static ShellLocalTab of(ShellConnect connect) {
        ShellLocalTab tab = new ShellLocalTab();
        tab.init(connect);
        return tab;
    }
}
