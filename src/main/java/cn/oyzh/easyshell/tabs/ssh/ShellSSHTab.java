package cn.oyzh.easyshell.tabs.ssh;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.ShellSSHLLMTools;
import cn.oyzh.easyshell.tabs.ShellTermTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * ssh-组件tab
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellSSHTab extends ShellTermTab implements LLMTabCapability {

    //public ShellSSHTab(ShellConnect connect) {
    //    this.init(connect);
    //    ObjectWatcherManager.watch(this);
    //}

    @Override
    protected String url() {
//        ShellSetting setting = ShellSettingStore.SETTING;
        // 效率模式
//        if (setting.isEfficiencyMode()) {
        return "/tabs/ssh/shellSSHTab2.fxml";
//        }
//        return "/tabs/ssh/shellSSHTab.fxml";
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
    protected String getTabTitle() {
        return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    protected ShellSSHTabController controller() {
        return (ShellSSHTabController) super.controller();
    }

    @Override
    public ShellSSHClient client() {
        return this.controller().getClient();
    }

    // @Override
    // public void onNodeInitialize() {
    //     NodeLifeCycle.super.onNodeInitialize();
    //     // 更新一下内容
    //     StageAdapter adapter = StageManager.getAdapter(this.window());
    //     if (adapter != null) {
    //         adapter.updateContentLater();
    //     }
    // }

    @Override
    public void runSnippet(String content) throws Exception {
        this.controller().runSnippet(content);
    }

//    @Override
//    protected void onTabClosed(Event event) {
//        super.onTabClosed(event);
//        this.destroy();
//    }

    /**
     * 创建ssh tab
     *
     * @param connect 连接
     * @return ssh tab
     */
    public static ShellSSHTab of(ShellConnect connect) {
        ShellSSHTab tab = new ShellSSHTab();
        tab.init(connect);
        return tab;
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
    public Supplier<ShellSSHLLMTools> getToolsFunc() {
        return () -> {
            ShellSSHLLMTools llmTools = new ShellSSHLLMTools();
            llmTools.setClient(this.client());
            return llmTools;
        };
    }
}
