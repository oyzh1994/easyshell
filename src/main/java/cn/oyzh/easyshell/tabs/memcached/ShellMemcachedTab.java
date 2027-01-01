package cn.oyzh.easyshell.tabs.memcached;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedLLMTools;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.scene.Cursor;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * memcached连接标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTab extends ShellConnectTab implements LLMTabCapability {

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
        return "/tabs/memcached/shellMemcachedTab.fxml";
    }

    @Override
    protected ShellMemcachedTabController controller() {
        return (ShellMemcachedTabController) super.controller();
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
    public ShellMemcachedClient client() {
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
    public Supplier<ShellMemcachedLLMTools> getToolsFunc() {
        return () -> {
            ShellMemcachedLLMTools llmTools = new ShellMemcachedLLMTools();
            llmTools.setClient(this.controller().getClient());
            return llmTools;
        };
    }

    /**
     * 创建memcached连接标签页
     *
     * @param connect 连接
     * @return memcached连接标签页
     */
    public static ShellMemcachedTab of(ShellConnect connect) {
        ShellMemcachedTab tab = new ShellMemcachedTab();
        tab.init(connect);
        return tab;
    }
}