package cn.oyzh.easyshell.tabs.message;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.fx.rich.RichMsgTextArea;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * shell消息标签页内容组件
 *
 * @author oyzh
 * @since 2025-11-17
 */
public class ShellMessageTabController extends RichTabController {

    /**
     * 事件消息保留上限。
     * <p>
     * 事件消息由全局事件总线写入，即使消息页从未打开也会持续累积；不设上限会让
     * 这些格式化对象（及其持有的文本）常驻到进程退出。只保留最近若干条即可满足
     * “打开消息页能看到近期事件”的需求，更早的历史本就不是这个页面承诺保留的。
     */
    public static final int MAX_EVENT_MESSAGES = 256;

    /**
     * 事件消息
     */
    public static final ObservableList<EventFormatter> EVENT_MESSAGES = FXCollections.observableArrayList();

    /**
     * 追加一条事件消息，超过上限时丢弃最早的记录。
     * <p>
     * 必须经由此方法写入，禁止直接 {@code EVENT_MESSAGES.add(...)}，否则会绕过容量控制。
     * 裁剪时触发的 remove 变更其 addedSubList 为空，不会向消息文本框追加内容。
     *
     * @param formatter 事件消息，为 null 时忽略
     */
    public static void pushEvent(EventFormatter formatter) {
        if (formatter == null) {
            return;
        }
        synchronized (EVENT_MESSAGES) {
            EVENT_MESSAGES.add(formatter);
            int overflow = EVENT_MESSAGES.size() - MAX_EVENT_MESSAGES;
            if (overflow > 0) {
                EVENT_MESSAGES.remove(0, overflow);
            }
        }
    }

    /**
     * 变更监听器
     */
    private ListChangeListener<EventFormatter> changeListener = change -> {
        if (change.next()) {
            this.appendMsg(change.getAddedSubList());
        }
    };

    /**
     * 消息文本框
     */
    @FXML
    private RichMsgTextArea msgArea;

    /**
     * 搜索消息
     */
    @FXML
    private HighlightTextField filter;

    /**
     * 清空消息
     */
    @FXML
    private void clearMsg() {
        this.msgArea.clear();
        EVENT_MESSAGES.clear();
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        if (!EVENT_MESSAGES.isEmpty()) {
            StageManager.showMask(this.getWindow(), () -> {
                synchronized (EVENT_MESSAGES) {
                    this.appendMsg(EVENT_MESSAGES);
                    EVENT_MESSAGES.addListener(this.changeListener);
                }
            });
        } else {
            EVENT_MESSAGES.addListener(this.changeListener);
        }

        //        this.searchMsg.addTextChangeListener((observable, oldValue, newValue) -> {
        //            this.msgArea.setHighlight(newValue);
        //        });
        this.msgArea.highlightProperty().bind(this.filter.textProperty());
        this.msgArea.highlightRegexProperty().bind(this.filter.regexPropery());
        this.msgArea.highlightMacthCaseProperty().bind(this.filter.matchCasePropery());
    }

    //    @Override
    //    public void onTabClosed(Event event) {
    //        super.onTabClosed(event);
    //        synchronized (EVENT_MESSAGES) {
    //            EVENT_MESSAGES.removeListener(this.changeListener);
    //        }
    //    }

    /**
     * 追加消息
     *
     * @param formatters 消息列表
     */
    private void appendMsg(List<? extends EventFormatter> formatters) {
        if (CollectionUtil.isNotEmpty(formatters)) {
            List<String> lines = new ArrayList<>();
            for (EventFormatter formatter : formatters) {
                lines.add(formatter.eventFormat());
            }
            this.msgArea.appendLines(lines);
        }
    }

    @Override
    public void destroy() {
        //        this.changeListener = null;
        //        this.msgArea.destroy();
        EVENT_MESSAGES.removeListener(this.changeListener);
        super.destroy();
    }
}
