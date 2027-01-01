package cn.oyzh.easyshell.tabs.cockroachdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBLLMTools;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.function.Supplier;
import java.util.Locale;

/**
 * CockroachDB数据库连接标签页，负责承载CockroachDB数据库的主界面与客户端
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBTab extends ShellConnectTab implements LLMTabCapability {

    //public ShellCockroachDBTab(ShellConnect connect) {
    //    super();
    //    this.init(connect);
    //    ObjectWatcherManager.watch(this);
    //}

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
        return "/tabs/cockroachdb/shellCockroachDBTab.fxml";
    }

    @Override
    protected ShellCockroachDBTabController controller() {
        return (ShellCockroachDBTabController) super.controller();
    }

    @Override
    public void init(ShellConnect connect) {
        try {
            // 初始化shell连接
            this.controller().init(connect);
            // 刷新图标
            super.init(connect);
        } catch (Exception ex) {
            JulLog.warn("CockroachDB operation failed", ex);
        }
    }

    @Override
    public ShellCockroachDBClient client() {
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
    public Supplier<ShellCockroachDBLLMTools> getToolsFunc() {
        return () -> {
            ShellCockroachDBLLMTools llmTools = new ShellCockroachDBLLMTools();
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
     * 创建实例
     *
     * @param connect 连接
     * @return 实例对象
     */
    public static ShellCockroachDBTab of(ShellConnect connect) {
        ShellCockroachDBTab tab = new ShellCockroachDBTab();
        tab.init(connect);
        return tab;
    }
}
