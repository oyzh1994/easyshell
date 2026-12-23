package cn.oyzh.easyshell.tabs.ipmi;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiLLMTools;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.module.ModuleLease;
import cn.oyzh.easyshell.module.ModuleManaged;
import cn.oyzh.easyshell.tabs.ShellTermTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.event.Event;
import javafx.scene.Cursor;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * IPMI 标签页
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiTab extends ShellTermTab implements ModuleManaged, LLMTabCapability {

    /**
     * 模块租约：标签页存活期间保持 IPMI 模块加载器存活
     */
    private ModuleLease moduleLease;

    /**
     * 标签页标识
     */
    private final String tabId = UUIDUtil.uuidSimple();

    @Override
    protected String url() {
        return "/tabs/ipmi/shellIpmiTab.fxml";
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
            ex.printStackTrace();
        }
    }

    @Override
    protected String getTabTitle() {
        return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
    }

    @Override
    public ShellIpmiTabController controller() {
        return (ShellIpmiTabController) super.controller();
    }

    @Override
    public ShellIpmiClient client() {
        return this.controller().getClient();
    }

    @Override
    public void runSnippet(String content) throws Exception {
        this.controller().runSnippet(content);
    }

    /**
     * 标签页关闭：父类完成控制器销毁和客户端异步关闭后归还模块租约。
     *
     * @param event 事件
     */
    @Override
    protected void onTabClosed(Event event) {
        try {
            super.onTabClosed(event);
        } finally {
            ModuleLease lease = this.moduleLease;
            this.moduleLease = null;
            if (lease != null) {
                lease.close();
            }
        }
    }

    @Override
    public void onModuleLease(ModuleLease lease) {
        this.moduleLease = lease;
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
    public Supplier<ShellIpmiLLMTools> getToolsFunc() {
        return () -> {
            ShellIpmiLLMTools llmTools = new ShellIpmiLLMTools();
            llmTools.setClient(this.controller().getClient());
            return llmTools;
        };
    }

    /**
     * 创建 IPMI 标签页
     *
     * @param connect 连接
     * @return IPMI 标签页
     */
    public static ShellIpmiTab of(ShellConnect connect) {
        ShellIpmiTab tab = new ShellIpmiTab();
        tab.init(connect);
        return tab;
    }
}
