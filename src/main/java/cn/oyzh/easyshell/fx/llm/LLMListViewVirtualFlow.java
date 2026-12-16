package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.layout.Region;

import java.util.function.BooleanSupplier;

public final class LLMListViewVirtualFlow extends VirtualFlow<ListCell<LLMMessage>> {

    /**
     * 是否处于自动贴底跟随状态
     */
    private final BooleanSupplier autoFollowSupplier;

    /**
     * 构造LLMListViewVirtualFlow实例
     *
     * @param autoFollowSupplier 自动贴底判断
     */
    public LLMListViewVirtualFlow(BooleanSupplier autoFollowSupplier) {
        this.autoFollowSupplier = autoFollowSupplier;
    }

    /**
     * 执行invalidate大小Estimates处理
     */
    public void invalidateSizeEstimates() {
        int cellCount = this.getCellCount();
        if (cellCount == 0) {
            return;
        }
        this.setCellCount(cellCount + 1);
        this.setCellCount(cellCount);
    }

    /**
     * 获取VerticalScrollBar
     *
     * @return 获取到的VerticalScrollBar
     */
    public ScrollBar getVerticalScrollBar() {
        return this.getVbar();
    }

    /**
     * 只重新测量指定单元格并重新布局当前可视区域。
     *
     * @param cell 单元格
     */
    public void refreshCellLayout(ListCell<LLMMessage> cell) {
        if (cell != null) {
            cell.setPrefHeight(Region.USE_COMPUTED_SIZE);
            cell.requestLayout();
        }
        this.requestLayout();
    }

    /**
     * 流式内容增长时，VirtualFlow 会按旧偏移完成本帧布局、同时更新滚动条，
     * 随后才由外部把滚动条拉到底；这会让当前帧仍按旧偏移绘制，观感上即「下探一帧再弹回」。
     * 这里在自动贴底状态下，把拉到底与重新布局合并进同一次布局，避免跨帧跳动。
     */
    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (this.autoFollowSupplier == null || !this.autoFollowSupplier.getAsBoolean()) {
            return;
        }
        ScrollBar bar = this.getVbar();
        if (bar == null) {
            return;
        }
        ListCell<LLMMessage> last = this.getLastVisibleCell();
        boolean overshoot = false;
        if (last != null && last.getIndex() == this.getCellCount() - 1) {
            double bottom = last.getLayoutY() + last.getLayoutBounds().getHeight();
            overshoot = bottom > this.getViewportLength() + 0.5;
        }
        // 真实虚拟滚动条 max 归一为 1；false 时（例如初始隐藏阶段 max 仍为 cellCount）
        // 不能按 value/max 写入，否则会驱动出越界 position 造成跨帧跳动。
        double max = bar.getMax();
        boolean normalized = Math.abs(max - 1.0) <= 1.0e-6;
        boolean scrollable = normalized && bar.isVisible()
                && bar.getVisibleAmount() > 0
                && max - bar.getVisibleAmount() > 1.0e-6;
        boolean needsFollow = scrollable && bar.getValue() < max - 1.0e-6;
        if (!overshoot && !needsFollow) {
            return;
        }
        if (LLMDiagnostics.ENABLED) {
            LLMDiagnostics.event("FLOW_FIX overshoot=" + overshoot + " needsFollow=" + needsFollow
                    + " scrollable=" + scrollable + " val=" + bar.getValue()
                    + " max=" + bar.getMax() + " pos=" + this.getPosition());
        }
        if (scrollable) {
            if (bar.getValue() >= max - 1.0e-6) {
                // 位置已是 1 时直接 setValue(max) 不会触发失效，absoluteOffset 仍停留在旧内容高度，
                // 先微调再拉回以强制按当前内容高度重算偏移
                bar.setValue(max * 0.999);
                bar.setValue(max);
            } else {
                bar.setValue(max);
            }
        } else {
            // 滚动条状态未归一：直接驱动 position 并强制失效刷新偏移
            if (this.getPosition() >= 1.0 - 1.0e-6) {
                this.setPosition(0.999);
            }
            this.setPosition(1.0);
        }
        // 位置变更只更新了绝对偏移，需在同一脉冲内重新布局才能让单元格真正贴底
        super.layoutChildren();
        if (LLMDiagnostics.ENABLED && last != null) {
            double bottom = last.getLayoutY() + last.getLayoutBounds().getHeight();
            LLMDiagnostics.event("FLOW_FIX_DONE bottom=" + bottom
                    + " viewport=" + this.getViewportLength() + " pos=" + this.getPosition()
                    + " val=" + bar.getValue() + " max=" + bar.getMax());
        }
    }
}
