package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import javafx.scene.control.Tooltip;

/**
 * MCP 页面 UI 工具。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public final class LLMMcpUiUtil {

    /**
     * 构造LLMMcpUiUtil实例
     */
    private LLMMcpUiUtil() {
    }

    /**
     * 执行show状态处理
     *
     * @param label 参数
     * @param text 文本
     * @param tooltipText tooltip文本
     */
    public static void showStatus(FXLabel label, String text, String tooltipText) {
        if (label == null) {
            return;
        }
        label.setText(text);
        label.setTooltip(StringUtil.isBlank(tooltipText)
                ? null : new Tooltip(tooltipText));
        label.setManaged(true);
        label.setVisible(true);
    }

    /**
     * 清空状态
     *
     * @param label 参数
     */
    public static void clearStatus(FXLabel label) {
        if (label == null) {
            return;
        }
        label.setText("");
        label.setTooltip(null);
        label.setManaged(false);
        label.setVisible(false);
    }
}
