package cn.oyzh.easyshell.tabs.smb;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.file.ShellFileLLMTools;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.module.ModuleLease;
import cn.oyzh.easyshell.module.ModuleManaged;
import cn.oyzh.easyshell.smb.ShellSMBClient;
import cn.oyzh.easyshell.smb.ShellSMBFile;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.event.Event;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * smb标签页
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellSMBTab extends ShellConnectTab implements LLMTabCapability, ModuleManaged {

    /**
     * 模块租约：标签页存活期间保持 SMB 模块加载器存活
     */
    private ModuleLease moduleLease;

    //public ShellSMBTab(ShellConnect connect) {
    //    this.init(connect);
    //    ObjectWatcherManager.watch(this);
    //}

    @Override
    protected String url() {
        return "/tabs/smb/shellSMBTab.fxml";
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
    public ShellSMBTabController controller() {
        return (ShellSMBTabController) super.controller();
    }

    @Override
    public ShellSMBClient client() {
        return this.controller().client();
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
    public Supplier<ShellFileLLMTools<ShellSMBFile>> getToolsFunc() {
        return () -> new ShellFileLLMTools<>(this.client());
    }

    //    @Override
    //    protected void onTabClosed(Event event) {
    //        super.onTabClosed(event);
    //        this.destroy();
    //    }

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

    /**
     * 创建实例
     *
     * @param connect 连接
     * @return 实例对象
     */
    public static ShellSMBTab of(ShellConnect connect) {
        ShellSMBTab tab = new ShellSMBTab();
        tab.init(connect);
        return tab;
    }
}
