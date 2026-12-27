package cn.oyzh.easyshell.tabs.s3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.file.ShellFileLLMTools;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.s3.ShellS3File;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.node.NodeLifeCycle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * s3标签页
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellS3Tab extends ShellConnectTab implements NodeLifeCycle, LLMTabCapability {

    //public ShellS3Tab(ShellConnect connect) {
    //    this.init(connect);
    //    ObjectWatcherManager.watch(this);
    //}

    @Override
    protected String url() {
        return "/tabs/s3/shellS3Tab.fxml";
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
    public ShellS3TabController controller() {
        return (ShellS3TabController) super.controller();
    }

    @Override
    public ShellS3ClientV2 client() {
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
    public Supplier<ShellFileLLMTools<ShellS3File>> getToolsFunc() {
        return () -> new ShellFileLLMTools<>(this.client());
    }

    @Override
    public void onNodeInitialize() {
        NodeLifeCycle.super.onNodeInitialize();
        // 更新一下内容
        StageAdapter adapter = StageManager.getAdapter(this.getWindow());
        if (adapter != null) {
            adapter.updateContentLater();
        }
    }

//    @Override
//    protected void onTabClosed(Event event) {
//        super.onTabClosed(event);
//        super.destroy();
//    }
    /**
     * 创建s3标签页
     *
     * @param connect 连接
     * @return s3标签页
     */
    public static ShellS3Tab of(ShellConnect connect) {
        ShellS3Tab tab = new ShellS3Tab();
        tab.init(connect);
        return tab;
    }
}
