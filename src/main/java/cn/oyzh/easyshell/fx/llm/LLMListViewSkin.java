package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.skin.ListViewSkin;
import javafx.scene.control.skin.VirtualFlow;

/**
 * LLMListViewSkin 类。
 *
 * @author oyzh
 * @since 2026-11-02
 */
public final class LLMListViewSkin extends ListViewSkin<LLMMessage> {

    private LLMListViewVirtualFlow messageFlow;

    /**
     * 构造LLMListViewSkin实例
     *
     * @param control 控件
     */
    public LLMListViewSkin(ListView<LLMMessage> control) {
        super(control);
    }

    @Override
    protected VirtualFlow<ListCell<LLMMessage>> createVirtualFlow() {
        // createVirtualFlow 在父类构造期被调用，此时本类字段尚未赋值，按需从 skinnable 读取
        this.messageFlow = new LLMListViewVirtualFlow(() ->
                this.getSkinnable() instanceof LLMListView lv && lv.isAutoFollowEnabled());
        return this.messageFlow;
    }

    /**
     * 重置单元格大小Estimates
     */
    public void resetCellSizeEstimates() {
        if (this.messageFlow != null) {
            this.messageFlow.invalidateSizeEstimates();
        }
    }

    /**
     * 重新测量指定单元格。
     *
     * @param cell 单元格
     */
    public void refreshCellLayout(ListCell<LLMMessage> cell) {
        if (this.messageFlow != null) {
            this.messageFlow.refreshCellLayout(cell);
        }
    }

    /**
     * 获取VerticalScrollBar
     *
     * @return 获取到的VerticalScrollBar
     */
    public ScrollBar getVerticalScrollBar() {
        return this.messageFlow == null ? null : this.messageFlow.getVerticalScrollBar();
    }
}
