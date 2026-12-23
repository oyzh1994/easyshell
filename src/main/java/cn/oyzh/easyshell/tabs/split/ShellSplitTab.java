package cn.oyzh.easyshell.tabs.split;

import cn.oyzh.common.thread.ThreadLocalUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.tabs.ShellTermTab;
import cn.oyzh.fx.plus.gui.svg.glyph.SplitViewSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * shell终端分屏标签页
 *
 * @author oyzh
 * @since 2025-05-29
 */
public class ShellSplitTab extends ShellTermTab {

    /**
     * 分屏索引
     */
    private static final AtomicInteger INDEX = new AtomicInteger(0);

    //public ShellSplitTab(List<ShellConnect> connects) {
    //    super();
    //    this.flush();
    //    this.controller().init(connects);
    //    ObjectWatcherManager.watch(this);
    //}

    /**
     * 初始化
     *
     * @param connects 连接列表
     */
    public void init(List<ShellConnect> connects) {
        this.flush();
        this.controller().init(connects);
    }

    @Override
    protected String url() {
        String type = ThreadLocalUtil.getVal("type");
        // 默认
        if (StringUtil.isBlank(type)) {
            return "/tabs/split/shellSplitTab1.fxml";
        }
        return switch (type) {
            // 模式2
            case "type2" -> "/tabs/split/shellSplitTab2.fxml";
            // 模式3
            case "type3" -> "/tabs/split/shellSplitTab3.fxml";
            // 模式4
            case "type4" -> "/tabs/split/shellSplitTab4.fxml";
            // 模式5
            case "type5" -> "/tabs/split/shellSplitTab5.fxml";
            // 模式6
            case "type6" -> "/tabs/split/shellSplitTab6.fxml";
            // 模式7
            case "type7" -> "/tabs/split/shellSplitTab7.fxml";
            // 模式8
            case "type8" -> "/tabs/split/shellSplitTab8.fxml";
            // 模式1或者默认
            default -> "/tabs/split/shellSplitTab1.fxml";
        };
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new SplitViewSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    protected String getTabTitle() {
        return ShellI18nHelper.numberedLabel(I18nHelper.termSplitView(), INDEX.incrementAndGet());
    }

    @Override
    public ShellSplitTabController controller() {
        return (ShellSplitTabController) super.controller();
    }

    @Override
    public void runSnippet(String content) throws Exception {
        this.controller().runSnippet(content);
    }

    @Override
    public ShellBaseClient client() {
        return null;
    }

    //    @Override
//    protected void onTabClosed(Event event) {
//        super.onTabClosed(event);
//        this.destroy();
//    }

    /**
     * 创建分屏标签页
     *
     * @param connects 连接列表
     * @return 分屏标签页
     */
    public static ShellSplitTab of(List<ShellConnect> connects) {
        ShellSplitTab tab = new ShellSplitTab();
        tab.init(connects);
        return tab;
    }
}
