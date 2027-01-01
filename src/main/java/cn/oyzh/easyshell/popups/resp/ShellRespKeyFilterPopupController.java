package cn.oyzh.easyshell.popups.resp;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.resp.ShellRespKeyFilterHistory;
import cn.oyzh.easyshell.fx.resp.ShellRespKeyFilterHistoryPopup;
import cn.oyzh.easyshell.store.resp.RespKeyFilterHistoryStore;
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
        value = FXConst.POPUP_PATH + "resp/shellRespKeyFilterPopup.fxml",
        arrowLocation = BOTTOM_LEFT,
        anchorLocation = WINDOW_TOP_LEFT
)
/**
 * Resp Key Filter Popup 控制器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespKeyFilterPopupController extends PopupController {

    /**
     * 过滤模式
     */
    @FXML
    private SearchTextField keyFilter;

    /**
     * 过滤历史储存
     */
    private final RespKeyFilterHistoryStore historyStore = RespKeyFilterHistoryStore.INSTANCE;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        String pattern = this.getProp("pattern");
        if (!StringUtil.isBlank(pattern)) {
            this.keyFilter.text(pattern);
        }
        this.keyFilter.requestFocus();
        this.keyFilter.setHistoryPopup(new ShellRespKeyFilterHistoryPopup());
    }

    /**
     * 应用
     */
    @FXML
    private void apply() {
        String pattern = this.keyFilter.getText();
        if (StringUtil.isNotBlank(pattern) && !"*".equals(pattern)) {
            ShellRespKeyFilterHistory history = new ShellRespKeyFilterHistory();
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
