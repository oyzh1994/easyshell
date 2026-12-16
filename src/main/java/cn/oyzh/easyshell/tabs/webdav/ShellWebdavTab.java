package cn.oyzh.easyshell.tabs.webdav;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.file.ShellFileLLMTools;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.module.ModuleLease;
import cn.oyzh.easyshell.module.ModuleManaged;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.easyshell.webdav.ShellWebdavClient;
import cn.oyzh.easyshell.webdav.ShellWebdavFile;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.event.Event;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * webdav标签页
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellWebdavTab extends ShellConnectTab implements LLMTabCapability, ModuleManaged {

    /**
     * 模块租约：标签页存活期间保持 Webdav 模块加载器存活
     */
    private ModuleLease moduleLease;

    //public ShellWebdavTab(ShellConnect connect) {
    //    this.init(connect);
    //    ObjectWatcherManager.watch(this);
    //}

    @Override
    protected String url() {
        return "/tabs/webdav/shellWebdavTab.fxml";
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
    public ShellWebdavTabController controller() {
        return (ShellWebdavTabController) super.controller();
    }

    @Override
    public ShellWebdavClient client() {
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
    public Supplier<ShellFileLLMTools<ShellWebdavFile>> getToolsFunc() {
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
    public static ShellWebdavTab of(ShellConnect connect) {
        ShellWebdavTab tab = new ShellWebdavTab();
        tab.init(connect);
        return tab;
    }
}
