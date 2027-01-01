package cn.oyzh.easyshell.popups.tendis;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.tendis.ShellTendisKeyFilterHistory;
import cn.oyzh.easyshell.fx.tendis.ShellTendisKeyFilterHistoryPopup;
import cn.oyzh.easyshell.store.tendis.TendisKeyFilterHistoryStore;
import cn.oyzh.fx.plus.gui.text.field.SearchTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.PopupController;
import cn.oyzh.fx.plus.window.PopupAttribute;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import static atlantafx.base.controls.Popover.ArrowLocation.BOTTOM_LEFT;
import static javafx.stage.PopupWindow.AnchorLocation.WINDOW_TOP_LEFT;

/**
 * redis键过滤弹窗
 *
 * @author oyzh
 * @since 2027-01-01
 */
@PopupAttribute(
        value = FXConst.POPUP_PATH + "tendis/shellTendisKeyFilterPopup.fxml",
        arrowLocation = BOTTOM_LEFT,
        anchorLocation = WINDOW_TOP_LEFT
)
/**
 * Tendis Key Filter Popup 控制器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisKeyFilterPopupController extends PopupController {

    /**
     * 过滤模式
     */
    @FXML
    private SearchTextField keyFilter;

    /**
     * 过滤历史储存
     */
    private final TendisKeyFilterHistoryStore historyStore = TendisKeyFilterHistoryStore.INSTANCE;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        String pattern = this.getProp("pattern");
        if (!StringUtil.isBlank(pattern)) {
            this.keyFilter.text(pattern);
        }
        this.keyFilter.requestFocus();
        this.keyFilter.setHistoryPopup(new ShellTendisKeyFilterHistoryPopup());
    }

    /**
     * 应用
     */
    @FXML
    private void apply() {
        String pattern = this.keyFilter.getText();
        if (StringUtil.isNotBlank(pattern) && !"*".equals(pattern)) {
            ShellTendisKeyFilterHistory history = new ShellTendisKeyFilterHistory();
            history.setPattern(pattern);
            this.historyStore.insert(history);
        }
        this.submit(pattern);
        this.closeWindow();
    }

    /**
     * 关闭
     */
    @FXML
    private void close() {
        this.closeWindow();
    }
}
